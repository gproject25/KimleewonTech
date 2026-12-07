# Payment 비즈니스 플로우

고객 결제 확인 · 환불 · PortOne 웹훅 API의 비즈니스 로직 흐름입니다. 현재 구현 기준입니다.

- 인증 · 권한 · 입력값 검증(`400 INVALID_INPUT`)은 [공통 요청 처리 흐름](../README.md#공통-요청-처리-흐름)을 따르며, 아래 그림은 Controller 검증을 통과한 뒤부터 그립니다.
- 서버 · 프론트 · PortOne 사이의 호출 순서는 [결제 시퀀스](../../sequence/README.md)를 참고하세요. 이 문서는 서버 안의 분기와 에러에 집중합니다.
- 요청 · 응답 필드는 [Payment API 명세](../../api-spec/domain/payment.md)를 참고하세요.

## 목차

1. [결제 상태](#결제-상태)
2. [결제 완료 확인](#결제-완료-확인)
3. [환불](#환불)
4. [웹훅 수신](#웹훅-수신)

---

## 결제 상태

```mermaid
stateDiagram-v2
    [*] --> READY: 주문 생성
    READY --> PAID: 결제 확인 · 웹훅
    READY --> CANCELLED: 주문 취소 · 30분 만료
    PAID --> REFUNDED: 환불
    CANCELLED --> [*]
    REFUNDED --> [*]
```

- 결제 상태는 기대한 이전 상태일 때만 바뀝니다. 아니면 `409 PAYMENT_STATUS_NOT_UPDATABLE`입니다.
- `FAILED` 상태와 `failPayment()`는 있지만 현재 호출하는 곳이 없습니다.

---

## 결제 완료 확인

`POST /api/customer/payments/confirm` · `ROLE_USER` · `PaymentFacade`

```mermaid
flowchart TD
    A[요청] --> B{"portonePaymentId로<br/>결제가 있는가"}
    B -- 없음 --> E1[404 PAYMENT_NOT_FOUND]
    B -- 있음 --> C{"내 주문인가"}
    C -- "없음 · 남의 주문" --> E2[404 ORDER_NOT_FOUND]
    C -- 예 --> D{"결제의 주문 = 요청한 주문 ?"}
    D -- 아니오 --> E1
    D -- 예 --> F["PortOne 결제 조회<br/>(트랜잭션 밖)"]
    F -- "PortOne에 없음" --> E1
    F -- "통신 실패" --> E3[502 PAYMENT_GATEWAY_ERROR]
    F -- 성공 --> G{"PortOne 상태 = PAID ?"}
    G -- 아니오 --> E4[400 PAYMENT_NOT_PAID]
    G -- 예 --> H{"PortOne 금액 = DB 결제 금액 ?"}
    H -- 아니오 --> E5[400 AMOUNT_MISMATCH]
    H -- 예 --> I["[트랜잭션] 조건부 UPDATE<br/>주문 PENDING_PAYMENT → ORDERED<br/>paidAt = PortOne 결제 시각"]
    I --> J{"바뀐 행 수 = 0 ?"}
    J -- "예: 웹훅이 먼저 처리" --> OK
    J -- 아니오 --> K["결제 READY → PAID<br/>결제수단 · 승인 시각 저장"]
    K --> OK[200 주문 · 결제 정보 반환]
```

- 금액은 프론트 값이 아니라 **PortOne에서 다시 조회한 값**으로 검증합니다.
- 결제 확인과 웹훅이 같은 결제를 동시에 처리해도 주문 상태를 먼저 바꾼 쪽만 결제를 `PAID`로 바꿉니다. 늦은 쪽도 성공 응답을 받습니다.
- 주문이 이미 만료 · 취소된 뒤 결제가 들어오면 UPDATE가 0건이라 주문 · 결제 상태는 바뀌지 않고 성공 응답이 나갑니다.

---

## 환불

`POST /api/customer/payments/refunds` · `ROLE_USER` · `PaymentFacade`

```mermaid
flowchart TD
    A[요청] --> B{"내 주문인가"}
    B -- "없음 · 남의 주문" --> E1[404 ORDER_NOT_FOUND]
    B -- 예 --> C{"주문의 결제가 있는가"}
    C -- 없음 --> E2[404 PAYMENT_NOT_FOUND]
    C -- 있음 --> D{"주문이 ORDERED · PREPARING이고<br/>결제가 PAID인가"}
    D -- 아니오 --> E3[409 NOT_REFUNDABLE]
    D -- 예 --> R{"환불 선점 (조건부 UPDATE)<br/>조회한 상태 → REFUND_REQUESTED"}
    R -- "0건: 그사이 상태가 바뀜" --> E3R["409 NOT_REFUNDABLE<br/>PortOne 호출 안 함"]
    R -- 1건 --> F["PortOne 결제 취소 요청<br/>(트랜잭션 밖)"]
    F -- 실패 --> E4["주문 REFUND_REQUESTED → 원래 상태<br/>502 PAYMENT_CANCEL_FAILED"]
    F -- 성공 --> G["[트랜잭션 시작]<br/>주문 다시 조회"]
    G --> H{"주문이 REFUND_REQUESTED인가"}
    H -- 아니오 --> E3B["409 NOT_REFUNDABLE<br/>트랜잭션 롤백"]
    H -- 예 --> I["주문 → REFUNDED<br/>refundedAt 기록"]
    I --> J["주문 항목별 재고 복구 (상품 ID 순)"]
    J --> K["결제 PAID → REFUNDED"]
    K --> L["환불 이력(refunds) 저장"]
    L --> OK[200 환불 정보 반환]
```

- PortOne 호출을 트랜잭션 밖에서 해서, 외부 통신을 기다리는 동안 DB 트랜잭션을 열어 두지 않습니다.
- PortOne 호출 전에 주문을 `REFUND_REQUESTED`로 선점해서, 환불이 진행되는 동안 관리자가 상태를 바꿀 수 없습니다. (관리자 쪽은 409 `ORDER_STATUS_CHANGED`)
- PortOne 취소가 성공한 뒤 DB 트랜잭션이 실패하면 **PortOne은 취소됐지만 주문은 `REFUND_REQUESTED`로 남습니다.** 현재 이 경우를 자동으로 맞추는 처리는 없습니다.
- ([상태가 바뀔 때 함께 일어나는 일](../README.md#상태가-바뀔-때-함께-일어나는-일))

---

## 웹훅 수신

`POST /api/payment/webhooks` · 누구나 (서명으로 검증) · `WebhookService` → `PaymentFacade`

```mermaid
flowchart TD
    A[요청] --> B{"서명이 유효한가<br/>webhook-id · timestamp · signature"}
    B -- 아니오 --> R1["경고 로그<br/>200 본문 없음"]
    B -- 예 --> C{"같은 webhook-id를<br/>이미 저장했는가"}
    C -- 예 --> R2["중복 로그<br/>200 본문 없음"]
    C -- 아니오 --> D{"이벤트 종류가<br/>Transaction.Paid · Transaction.Cancelled인가"}
    D -- 아니오 --> R3["IGNORED로 저장<br/>200 본문 없음"]
    D -- 예 --> F{"portonePaymentId로<br/>결제가 있는가"}
    F -- 없음 --> R3
    F -- 있음 --> G["PortOne 결제 다시 조회"]
    G -- 실패 --> X1[502 PAYMENT_GATEWAY_ERROR]
    G --> H{이벤트 종류}

    H -- Transaction.Paid --> P1{"PortOne 상태 = PAID ?"}
    P1 -- 아니오 --> X2[400 PAYMENT_NOT_PAID]
    P1 -- 예 --> P2{"금액이 일치하는가"}
    P2 -- 아니오 --> X3[400 AMOUNT_MISMATCH]
    P2 -- 예 --> P3["주문완료 + 결제완료<br/>(결제 완료 확인과 같은 트랜잭션 로직)"]
    P3 --> P4{"DB 결제가 PAID인가"}
    P4 -- 아니오 --> X2
    P4 -- 예 --> P5["PROCESSED로 저장"]
    P5 --> OK[200 본문 없음]

    H -- Transaction.Cancelled --> C1{"PortOne 상태 = CANCELLED ?"}
    C1 -- 아니오 --> OK
    C1 -- 예 --> C2["PROCESSED로 저장<br/>(주문 · 결제 상태는 바꾸지 않음)"]
    C2 --> OK
```

- 서명 실패 · 중복 · 처리 대상 아님은 **에러가 아니라 200**으로 응답합니다. PortOne이 같은 웹훅을 계속 재전송하지 않게 하기 위해서입니다.
- 검증 실패(`PAYMENT_NOT_PAID`, `AMOUNT_MISMATCH`)나 PortOne 통신 실패는 에러로 응답합니다. 이 경우 이벤트가 저장되지 않아 PortOne의 재전송 때 다시 처리됩니다.
- 결제 완료 확인 API와 웹훅 중 늦게 온 쪽은 주문 UPDATE가 0건이 되어 결제를 다시 바꾸지 않습니다. 웹훅은 그 뒤 DB 결제가 `PAID`인지 확인하고 `PROCESSED`로 저장합니다.
- 주문이 이미 만료 · 취소된 뒤 `Transaction.Paid`가 오면 주문 UPDATE가 0건이라 결제가 `PAID`가 되지 않고 (취소 · 만료 때 이미 `CANCELLED`), `400 PAYMENT_NOT_PAID`로 응답합니다. 이벤트가 저장되지 않아 PortOne 재전송 때마다 같은 결과가 납니다.
- `Transaction.Cancelled`는 기록만 남깁니다. 환불 처리는 [환불](#환불) API가 담당합니다.
