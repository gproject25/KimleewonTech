# 주문 · 결제 시퀀스

주문 생성부터 결제 확인 · 웹훅 · 취소 · 만료 · 환불까지, 주문과 결제의 호출 순서를 한 문서에 정리했습니다. 현재 구현 기준입니다.

- 결제 성공 여부는 **브라우저가 알려 준 값이 아니라, 서버가 PortOne에 직접 조회한 결과**로만 결정합니다. 결제수단은 카드만 지원합니다.
- 결제대기 (`PENDING_PAYMENT`) 주문은 **결제 완료 · 고객 취소 · 기한 만료** 세 갈래 중 하나로 끝납니다.
- 분기 · 에러 코드는 [Order](../business-flow/domain/order.md) · [Payment](../business-flow/domain/payment.md) 비즈니스 플로우, 상태 규칙은 [주문 상태 전이](../business-flow/README.md#주문-상태-전이)를 참고하세요.

## 목차

1. [API](#api)
2. [한 줄 흐름](#한-줄-흐름)
3. [결제 성공 전체 흐름](#결제-성공-전체-흐름)
4. [1. 주문 생성 + portonePaymentId 발급](#1-주문-생성--portonepaymentid-발급)
5. [2. 결제 확인](#2-결제-확인)
6. [3. 웹훅](#3-웹훅)
7. [4. 고객 주문 취소](#4-고객-주문-취소)
8. [5. 결제대기 만료 (스케줄러)](#5-결제대기-만료-스케줄러)
9. [6. 동시에 들어올 때](#6-동시에-들어올-때)
10. [7. 환불](#7-환불)

---

## API

| Method | URL                                     | 설명                                                              |
|--------|-----------------------------------------|-------------------------------------------------------------------|
| `POST` | `/api/customer/orders`                  | 주문 생성 (주문 `PENDING_PAYMENT`, 결제 `READY` + portonePaymentId) |
| `POST` | `/api/customer/payments/confirm`        | 결제 완료 확인                                                    |
| `POST` | `/api/payment/webhooks`                 | PortOne 웹훅 수신 (permitAll)                                     |
| `POST` | `/api/customer/orders/{orderId}/cancel` | 결제대기 주문 취소                                                |
| -      | `OrderExpirationScheduler`              | 1분마다 30분 지난 결제대기 주문 만료                              |
| `POST` | `/api/customer/payments/refunds`        | 환불                                                              |

결제 상태: `READY`, `PAID`, `FAILED`, `CANCELLED`, `REFUNDED`

---

## 한 줄 흐름

1. **주문 생성**: 장바구니 삭제 → 재고 차감 → 주문 `PENDING_PAYMENT` + 결제 `READY` (portonePaymentId 발급)
2. **결제창**: PortOne SDK로 카드 결제. 이 시점에 고객 계좌에서 돈이 나감
3. 결제대기 주문은 아래 셋 중 **먼저 도착한 하나만** 반영됩니다. (모두 `status = PENDING_PAYMENT` 조건부 UPDATE)
   - **결제 확인 · 웹훅**: 요청값 검증 → PortOne 조회 (`PAID`, 금액 일치) → `ORDERED`, 결제 `PAID`
   - **고객 취소**: `CANCELLED`, 재고 복구, 결제 `CANCELLED`
   - **기한 만료**: `EXPIRED`, 재고 복구, 결제 `CANCELLED`
4. **환불**: 결제 완료 후의 취소. PortOne 취소 성공 시 `REFUNDED`, 재고 복구, 결제 `REFUNDED`

---

## 결제 성공 전체 흐름

```mermaid
sequenceDiagram
    autonumber
    actor C as 고객
    participant F as 프론트
    participant S as 우리 서버
    participant D as DB
    participant P as PortOne
    C ->> F: 주문하기 클릭
    F ->> S: POST /api/customer/orders
    S ->> D: 재고 차감, 주문(PENDING_PAYMENT), 결제(READY, portonePaymentId) 저장
    S -->> F: orderId, orderNumber, totalAmount, portonePaymentId
    F ->> P: 결제창 열기 (requestPayment)
    C ->> P: 카드 결제
    P -->> F: 결제 결과

    par 순서 · 횟수 무관 (여러 번 올 수 있음)
        F ->> S: POST /payments/confirm {orderId, portonePaymentId}
    and
        P ->> S: 웹훅 POST /api/payment/webhooks
    end

    S ->> D: 결제 · 주문 조회, 요청값 검증
    S ->> P: GET /payments/{portonePaymentId}
    P -->> S: status=PAID, amount
    S ->> S: 금액 일치 확인
    S ->> D: 조건부 UPDATE (주문 완료 + paidAt, 결제 PAID)
    S -->> F: 200 결제 완료
    F -->> C: 주문 완료 화면
```

---

## 1. 주문 생성 + portonePaymentId 발급

```mermaid
sequenceDiagram
    autonumber
    participant F as 프론트
    participant OC as OrderController
    participant OS as OrderService
    participant PS as PaymentService
    participant DB as MySQL
    participant P as PortOne
    F ->> OC: POST /api/customer/orders {cartItemIds, shippingAddress}
    OC ->> OS: createOrder
    OS ->> DB: 회원 확인, 장바구니 항목 삭제
    OS ->> DB: 재고 차감 (상품 ID 순), 재고 0이면 품절 처리
    OS ->> OS: 총 금액 계산 (0원 이하면 ORDER_AMOUNT_INVALID)
    OS ->> DB: 주문 저장 (PENDING_PAYMENT), 주문 항목 저장 (상품명 · 단가 스냅샷)
    OS ->> PS: createPayment
    PS ->> DB: 결제 저장 (READY, portonePaymentId = "payment-" + UUID)
    PS -->> OS: portonePaymentId
    OS -->> OC: orderId, orderNumber, totalAmount, portonePaymentId
    OC -->> F: 201 {orderId, orderNumber, totalAmount, portonePaymentId}
    F ->> P: requestPayment {storeId, channelKey, paymentId, totalAmount, card}
    Note over F, P: 이 시점에 돈이 나감
    P -->> F: 결제 결과
```

- 장바구니 항목을 먼저 삭제해서, 같은 요청이 두 번 와도 두 번째는 `CART_ITEM_NOT_FOUND`로 실패합니다.
- 재고는 상품 ID 순으로 차감해 데드락을 막습니다.
- 하나라도 실패하면 장바구니 삭제 · 재고 차감 · 주문 · 결제 저장이 모두 롤백됩니다.
- 0원 주문은 PortOne에서 결제할 수 없어서 생성 단계에서 막습니다.
- `portonePaymentId`는 `payment-` + 하이픈 뺀 UUID (32자) = 40자입니다. (KG이니시스 주문번호 40자 제한)

---

## 2. 결제 확인

PortOne 호출은 **트랜잭션 밖**에서 합니다. `PaymentService`와 `OrderService`가 각자 자기 데이터를 조회하고, `PaymentFacade`가 둘을 비교합니다.

```mermaid
sequenceDiagram
    autonumber
    participant F as 프론트
    participant PC as PaymentController
    participant PF as PaymentFacade
    participant PS as PaymentService
    participant OS as OrderService
    participant PG as PaymentGateway (PortOneClient)
    participant P as PortOne
    F ->> PC: POST /api/customer/payments/confirm {orderId, portonePaymentId}
    PC ->> PF: confirmPayment
    PF ->> PS: portonePaymentId로 결제 조회 (없으면 404 PAYMENT_NOT_FOUND)
    PF ->> OS: 내 주문 조회 (orderId, userId) (없으면 404 ORDER_NOT_FOUND)
    PF ->> PF: 결제의 주문 ID와 요청한 주문 ID 비교 (다르면 404 PAYMENT_NOT_FOUND)
    PF ->> PG: getPayment(portonePaymentId)
    PG ->> P: GET /payments/{portonePaymentId}
    P -->> PG: status, amount, method, paidAt
    Note over PG: PortOne 404는 PAYMENT_NOT_FOUND, 그 외 통신 실패는 502 PAYMENT_GATEWAY_ERROR

    alt status가 PAID 아님
        PC -->> F: 400 PAYMENT_NOT_PAID
    else 금액 불일치
        PC -->> F: 400 AMOUNT_MISMATCH
    else PAID + 금액 일치
        Note over PF, OS: 한 트랜잭션
        PF ->> OS: 조건부 UPDATE (결제대기 → 주문완료, paidAt)
        alt 1건 변경
            PF ->> PS: 결제 READY → PAID (결제수단, 결제 시각 저장)
        else 0건 변경 (웹훅이 먼저 처리, 또는 이미 취소 · 만료)
            Note over PF: 결제는 건드리지 않고 종료
        end
        PC -->> F: 200 결제 완료 (0건이어도 같은 응답)
    end
```

- PAID 아님 · 금액 불일치일 때는 400 응답만 보냅니다. 주문, 재고, 결제 상태는 바꾸지 않습니다.
- 검사 순서는 PAID 확인 → 금액 확인입니다.
- 조건부 UPDATE가 0건이어도 200 결제 완료를 응답합니다. 웹훅이 먼저 처리한 경우는 맞는 응답이지만, 주문이 이미 취소 · 만료된 경우에도 같은 응답이 나갑니다. ([6. 동시에 들어올 때](#6-동시에-들어올-때)의 주의 참고)

---

## 3. 웹훅

```mermaid
sequenceDiagram
    autonumber
    participant P as PortOne
    participant WC as WebhookController
    participant PF as PaymentFacade
    participant WS as WebhookService
    participant WV as WebhookVerifier
    participant WE as webhook_events
    P ->> WC: POST /api/payment/webhooks (webhook-id, webhook-timestamp, webhook-signature)
    WC ->> PF: processWebhook
    PF ->> WS: processWebhook
    WS ->> WV: 서명 검증

    alt 서명 실패
        Note over WS: warn 로그, 처리 종료
    else 서명 통과
        WS ->> WE: webhook-id로 중복 확인
        alt 이미 받은 webhook-id
            Note over WS: info 로그, 처리 종료
        else 새 webhook-id
            alt 이벤트 종류가 Transaction.Paid · Transaction.Cancelled 아님
                WS ->> WE: IGNORED 저장
            else 결제를 못 찾음 (PAYMENT_NOT_FOUND)
                WS ->> WE: IGNORED 저장
            else 처리 대상
                WS ->> P: 결제 재조회
                WS -->> PF: 이벤트 종류, 결제, PortOne 결제 정보
            end
        end
    end

    alt Transaction.Paid
        PF ->> PF: PAID인지, 금액 일치하는지 검증 (아니면 예외 PAYMENT_NOT_PAID · AMOUNT_MISMATCH)
        PF ->> PF: 주문 · 결제 완료 (결제 확인과 같은 트랜잭션)
        PF ->> PF: 결제를 다시 조회해 PAID인지 확인 (아니면 예외 PAYMENT_NOT_PAID)
        PF ->> WE: PROCESSED 저장
    else Transaction.Cancelled
        alt PortOne 상태가 취소
            PF ->> WE: PROCESSED 저장 (주문 · 결제 상태는 바꾸지 않음)
        else 취소 아님
            Note over PF: 저장하지 않고 종료
        end
    end

    alt 예외 없이 끝남
        WC -->> P: 200 (본문 없음)
    else 예외 발생 (검증 실패 · PortOne 조회 실패 등)
        WC -->> P: 400 · 502 등 에러 응답 (webhook_events 저장 안 함)
        Note over P: PortOne이 웹훅을 다시 보냄
    end
```

- 서명 실패, 중복, 처리 대상 아님은 모두 예외 없이 끝나서 **200**을 응답합니다. (서명 실패에서 공격자에게 힌트를 주지 않기 위해)
- `Transaction.Paid` 처리 중 검증 실패 (`PAYMENT_NOT_PAID` · `AMOUNT_MISMATCH`)나 PortOne 조회 실패 (502 `PAYMENT_GATEWAY_ERROR`)가 나면 예외가 그대로 올라가 에러 응답이 나갑니다. 이때 `webhook_events`에 기록하지 않으므로, PortOne이 재전송하면 처음부터 다시 처리합니다.
- 웹훅 본문만 믿지 않고, 항상 PortOne을 다시 조회해 상태와 금액을 확인합니다.
- 결제 확인과 웹훅이 동시에 와도 조건부 UPDATE로 먼저 바꾼 쪽만 성공합니다.

---

## 4. 고객 주문 취소

```mermaid
sequenceDiagram
    autonumber
    participant F as 프론트
    participant OC as OrderController
    participant OS as OrderService
    participant PR as ProductService
    participant PS as PaymentService
    participant DB as MySQL
    F ->> OC: POST /api/customer/orders/{orderId}/cancel
    OC ->> OS: cancelOrder
    Note over OS, DB: 한 트랜잭션
    OS ->> DB: 조건부 UPDATE (내 주문 AND PENDING_PAYMENT → CANCELLED, cancelledAt)

    alt 0건 변경
        OS ->> DB: 내 주문 조회
        alt 없거나 남의 주문
            OC -->> F: 404 ORDER_NOT_FOUND
        else 결제대기가 아님
            OC -->> F: 409 ORDER_NOT_CANCELLABLE
        end
    else 1건 변경
        OS ->> DB: 주문 항목 조회 (상품 ID 순)
        loop 주문 항목마다
            OS ->> PR: restoreStock(productId, quantity)
        end
        OS ->> PS: cancelPayment(orderId)
        PS ->> DB: 결제가 READY일 때만 CANCELLED
        OS ->> DB: 주문 다시 조회
        OC -->> F: 200 {주문 상태 CANCELLED}
    end
```

- PortOne은 호출하지 않습니다. 결제대기 주문은 아직 돈이 나가지 않은 상태라 DB만 바꿉니다.
- 결제 완료 후의 취소는 [환불](#7-환불)입니다.

---

## 5. 결제대기 만료 (스케줄러)

```mermaid
sequenceDiagram
    autonumber
    participant SC as OrderExpirationScheduler
    participant OR as OrderRepository
    participant OS as OrderService
    participant PR as ProductService
    participant PS as PaymentService
    participant DB as MySQL
    loop 이전 실행이 끝나고 1분 뒤 (fixedDelay)
        SC ->> OR: findExpiredPendingOrderIds(now - 30분)
        OR ->> DB: PENDING_PAYMENT AND createdAt < 기준 시각
        OR -->> SC: 주문 ID 목록

        loop 주문 ID마다 (각각 별도 트랜잭션)
            SC ->> OS: cancelPendingOrder(orderId)
            OS ->> DB: 조건부 UPDATE (PENDING_PAYMENT → EXPIRED, cancelledAt)
            alt 0건 변경 (그사이 결제 · 취소됨)
                Note over OS: 아무것도 하지 않음
            else 1건 변경
                OS ->> DB: 주문 항목 조회 (상품 ID 순)
                loop 주문 항목마다
                    OS ->> PR: restoreStock(productId, quantity)
                end
                OS ->> PS: cancelPayment(orderId)
                PS ->> DB: 결제가 READY일 때만 CANCELLED
            end
            Note over SC: 예외가 나면 error 로그만 남기고 다음 주문 계속
        end
    end
```

- 목록 조회와 UPDATE 사이에 결제가 끝나도, 조건부 UPDATE가 0건이 되어 결제된 주문은 만료되지 않습니다.
- 한 건이 실패해도 그 주문만 롤백되고, 다음 실행에서 다시 대상이 됩니다.

---

## 6. 동시에 들어올 때

결제 확인 · 웹훅 · 고객 취소 · 스케줄러 만료는 모두 `WHERE status = PENDING_PAYMENT` 조건부 UPDATE라서 **먼저 커밋한 하나만 1건**이 되고 나머지는 0건입니다. 그래서 재고가 두 번 복구되거나, 결제된 주문이 취소되지 않습니다.

```mermaid
sequenceDiagram
    autonumber
    participant A as 고객 취소 / 스케줄러
    participant B as 결제 확인 / 웹훅
    participant DB as MySQL
    par
        A ->> DB: UPDATE ... SET CANCELLED/EXPIRED WHERE status = PENDING_PAYMENT
    and
        B ->> DB: UPDATE ... SET ORDERED WHERE status = PENDING_PAYMENT
    end
    Note over DB: 먼저 온 쪽이 상태를 바꾸면 뒤에 온 쪽은 조건에 맞지 않음
    alt A가 먼저
        DB -->> A: 1건 → 재고 복구, 결제 CANCELLED
        DB -->> B: 0건 → 결제는 그대로 두고 종료
    else B가 먼저
        DB -->> B: 1건 → 결제 PAID
        DB -->> A: 0건 → 취소는 409, 만료는 건너뜀
    end
```

> **주의**: 주문이 먼저 취소 · 만료된 뒤에 고객이 열려 있던 결제창에서 카드 결제를 끝내면, PortOne에는 결제가 남고 DB는 주문 `CANCELLED`/`EXPIRED`, 결제 `CANCELLED`로 남습니다. 이 경우 자동 환불은 아직 없습니다.
>
> - **결제 확인**: 조건부 UPDATE는 0건이지만 **200 결제 완료**를 응답합니다. 고객은 결제 완료 화면을 봅니다.
> - **웹훅**: 다시 조회한 결제가 `CANCELLED`라서 400 `PAYMENT_NOT_PAID`로 응답하고, PortOne이 재전송할 때마다 같은 실패가 반복됩니다.

---

## 7. 환불

원칙: **조회 → 환불처리중으로 선점 → PortOne 취소 → 성공했을 때만 다시 조회하고 DB 변경.** PortOne 응답을 기다리는 동안 DB 트랜잭션을 열어 두지 않습니다.

```mermaid
sequenceDiagram
    autonumber
    participant F as 프론트
    participant PC as PaymentController
    participant PF as PaymentFacade
    participant OS as OrderService
    participant PS as PaymentService
    participant PG as PaymentGateway
    participant P as PortOne
    F ->> PC: POST /api/customer/payments/refunds {orderId, reason}
    PC ->> PF: refund
    PF ->> OS: 내 주문 조회 (없으면 404)
    PF ->> PS: orderId로 결제 조회 (없으면 404)

    alt 환불 불가 (주문이 주문완료 · 상품준비중이 아님, 또는 결제가 PAID 아님)
        PC -->> F: 409 NOT_REFUNDABLE
    else 환불 가능
        PF ->> OS: 환불 선점: 조회한 상태 → REFUND_REQUESTED (조건부 UPDATE)
        alt 0건 (그사이 관리자 상태 변경 · 중복 환불)
            PC -->> F: 409 NOT_REFUNDABLE (PortOne 호출 안 함)
        end
        PF ->> PG: cancelPayment(portonePaymentId, reason)
        PG ->> P: POST /payments/{portonePaymentId}/cancel
        alt 취소 실패
            PF ->> OS: REFUND_REQUESTED → 원래 상태로 되돌림
            PC -->> F: 502 PAYMENT_CANCEL_FAILED (재고 그대로)
        else 취소 성공
            Note over PF, PS: 한 트랜잭션 (하나라도 실패하면 전부 취소)
            PF ->> OS: 주문 다시 조회, REFUNDED + refundedAt, 재고 복구
            PF ->> PS: 결제 PAID → REFUNDED
            PF ->> PS: refunds 저장
            PC -->> F: 200 환불 완료
        end
    end
```
