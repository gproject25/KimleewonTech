# Order 비즈니스 플로우

고객 주문 API와 결제대기 만료 스케줄러의 비즈니스 로직 흐름입니다. 현재 구현 기준입니다.

- 인증 · 권한 · 입력값 검증(`400 INVALID_INPUT`)은 [공통 요청 처리 흐름](../README.md#공통-요청-처리-흐름)을 따르며, 아래 그림은 Controller 검증을 통과한 뒤부터 그립니다.
- 모든 고객 주문 API는 `ROLE_USER`만 호출할 수 있습니다.
- 주문 상태와 상태별 가능한 동작은 [주문 상태 전이](../README.md#주문-상태-전이)를 기준으로 합니다.
- 요청 · 응답 필드는 [Order API 명세](../../api-spec/domain/order.md)를 참고하세요.
- 취소 · 만료 · 결제 확인 사이의 호출 순서는 [주문 시퀀스](../../sequence/README.md)를 참고하세요.

## 목차

1. [주문 생성](#주문-생성)
2. [주문 상세 조회](#주문-상세-조회)
3. [주문 목록 조회](#주문-목록-조회)
4. [배송지 변경](#배송지-변경)
5. [주문 취소](#주문-취소)
6. [결제대기 만료 (스케줄러)](#결제대기-만료-스케줄러)

---

## 주문 생성

`POST /api/customer/orders` · 한 트랜잭션

```mermaid
flowchart TD
    A[요청] --> B{"탈퇴하지 않은 회원인가"}
    B -- 아니오 --> E1[404 USER_NOT_FOUND]
    B -- 예 --> C["요청한 장바구니 항목 조회<br/>(내 장바구니에 있는 것만)"]
    C --> D{"조회 건수 = 요청 건수 ?"}
    D -- "아니오: 없음 · 남의 항목" --> E2[404 CART_ITEM_NOT_FOUND]
    D -- 예 --> F[장바구니 항목 일괄 삭제]
    F --> G{"삭제 건수 = 요청 건수 ?"}
    G -- "아니오: 같은 주문 중복 요청" --> E2
    G -- 예 --> H["상품 ID 순으로 재고 차감<br/>조건부 UPDATE: ON_SALE + 재고 충분"]
    H -- "0건 · 상품 없음/삭제" --> E3[404 PRODUCT_NOT_FOUND]
    H -- "0건 · 재고 부족 또는 판매 중 아님" --> E4[409 OUT_OF_STOCK]
    H -- 성공 --> I["재고 0이 된 상품 SOLDOUT 처리"]
    I --> J["상품명 · 가격 스냅샷 조회"]
    J --> K{"총 금액 > 0 ?"}
    K -- 아니오 --> E5[400 ORDER_AMOUNT_INVALID]
    K -- 예 --> L["Order 저장<br/>PENDING_PAYMENT, 주문번호 생성"]
    L --> M[OrderItem 저장]
    M --> N["Payment 생성<br/>READY, portonePaymentId 발급"]
    N --> OK["201 주문 ID · 주문번호 · 총액 · 상태<br/>+ portonePaymentId"]
```

- 어느 단계에서 실패해도 **전체 롤백**됩니다. (장바구니 삭제, 재고 차감 포함)
- 같은 장바구니로 주문이 동시에 두 번 들어오면, 늦은 요청은 삭제 건수가 맞지 않아 실패합니다. (중복 주문 방지)
- 재고는 상품 ID 순으로 차감합니다. 여러 주문이 같은 상품들을 동시에 차감할 때 순서를 맞춰, 서로를 기다리며 멈추는 상황(데드락)을 막습니다.
- PortOne은 0원 결제를 받지 않으므로 생성 단계에서 막습니다.
- 응답의 `portonePaymentId`로 프론트가 PortOne 결제창을 엽니다. 이후 흐름은 [결제 완료 확인](payment.md#결제-완료-확인)입니다.

---

## 주문 상세 조회

`GET /api/customer/orders/{orderId}`

```mermaid
flowchart TD
    A[요청] --> B{"내 주문인가"}
    B -- "없음 · 남의 주문" --> E1[404 ORDER_NOT_FOUND]
    B -- 예 --> C["주문 상품 조회<br/>(상품 ID 순)"]
    C --> D["주문 상태로 버튼 여부 계산<br/>cancellable · refundable · addressEditable"]
    D --> OK[200 주문 상세 반환]
```

---

## 주문 목록 조회

`GET /api/customer/orders`

```mermaid
flowchart TD
    A[요청] --> B{"startDate · endDate를<br/>하나라도 보냈는가"}
    B -- "아니오" --> C["period로 기간 계산<br/>(없으면 최근 3개월)"]
    B -- 예 --> D{"직접 지정 기간이 올바른가"}
    D -- "period도 같이 보냄<br/>한쪽만 보냄<br/>시작일 > 종료일<br/>시작일이 5년 전보다 앞" --> E1[400 ORDER_PERIOD_INVALID]
    D -- 예 --> F["KST 날짜 → UTC 시각 변환<br/>(종료일 포함)"]
    C --> G
    F --> G["내 주문을 검색어 · 상태 · 기간으로<br/>정렬 · 페이징 조회<br/>(기본: 최신순, 1페이지, 10개)"]
    G --> H["이번 페이지 주문들의 상품을<br/>한 번에 조회 (N+1 방지)"]
    H --> OK[200 주문 요약 목록 + 페이지 정보]
```

- 상품명은 주문 당시 스냅샷이라 판매 중단 · 삭제된 상품의 주문도 그대로 보입니다.

---

## 배송지 변경

`PATCH /api/customer/orders/{orderId}/shipping-addresses`

```mermaid
flowchart TD
    A[요청] --> B["조건부 UPDATE<br/>내 주문 + 상태가 PENDING_PAYMENT · ORDERED · PREPARING"]
    B --> C{"바뀐 행 수 = 0 ?"}
    C -- 아니오 --> D[변경된 주문 다시 조회]
    D --> OK[200 변경된 배송지 반환]
    C -- 예 --> F{"내 주문인가"}
    F -- "없음 · 남의 주문" --> E1[404 ORDER_NOT_FOUND]
    F -- "예: 변경 불가 상태" --> E2[409 ORDER_ADDRESS_NOT_EDITABLE]
```

- UPDATE 한 번으로 바꿔서, 관리자 상태 변경과 겹쳐도 변경 가능한 상태일 때만 반영됩니다.

---

## 주문 취소

`POST /api/customer/orders/{orderId}/cancel` · 한 트랜잭션

```mermaid
flowchart TD
    A[요청] --> B["조건부 UPDATE → CANCELLED<br/>내 주문 + 상태가 PENDING_PAYMENT"]
    B --> C{"바뀐 행 수 = 0 ?"}
    C -- 예 --> F{"내 주문인가"}
    F -- "없음 · 남의 주문" --> E1[404 ORDER_NOT_FOUND]
    F -- "예: 결제대기 아님" --> E2[409 ORDER_NOT_CANCELLABLE]
    C -- 아니오 --> D["주문 항목별 재고 복구 (상품 ID 순)<br/>복구된 SOLDOUT 상품은 ON_SALE"]
    D --> G["결제 READY → CANCELLED<br/>(READY일 때만)"]
    G --> H[변경된 주문 다시 조회]
    H --> OK[200 취소된 주문 반환]
```

- 결제가 끝난 주문은 취소가 아니라 [환불](payment.md#환불)입니다.
- 만료 스케줄러 · 결제 확인과 동시에 들어와도 먼저 상태를 바꾼 쪽만 성공하므로 재고가 두 번 복구되지 않습니다.

---

## 결제대기 만료 (스케줄러)

API가 아니라 `OrderExpirationScheduler`가 실행합니다. 이전 실행이 끝나고 1분 뒤 다시 실행합니다. (`fixedDelay`)

```mermaid
flowchart TD
    S[스케줄러 실행] --> A["생성 후 30분이 지난<br/>PENDING_PAYMENT 주문 ID 조회"]
    A --> L{남은 주문이 있는가}
    L -- 없음 --> END[종료]
    L -- 있음 --> B["주문 1건씩 별도 트랜잭션<br/>조건부 UPDATE → EXPIRED"]
    B --> C{"바뀐 행 수 = 0 ?"}
    C -- "예: 그사이 결제 · 취소됨" --> L
    C -- 아니오 --> D["주문 항목별 재고 복구 (상품 ID 순)"]
    D --> G["결제 READY → CANCELLED"]
    G --> L
    D -- 실패 --> X["이 주문만 롤백<br/>에러 로그 남기고 다음 주문 계속"]
    X --> L
```
