# 테이블 명세

## 목차

1. [엔티티 목록](#엔티티-목록)
2. [ERD](#erd)
3. [공통 컬럼 (BaseEntity)](#공통-컬럼-baseentity)
4. [엔티티별 명세](#엔티티별-명세)
    - [User](#user)
    - [Admin](#admin)
    - [Product](#product)
    - [Cart](#cart)
    - [CartItem](#cartitem)
    - [Order](#order)
    - [OrderItem](#orderitem)
    - [Payment](#payment)
    - [Refund](#refund)
    - [WebhookEvent](#webhookevent)

---

## 엔티티 목록

| 도메인  | 엔티티       | 테이블         | 삭제 | 명세                          |
|---------|--------------|----------------|------|-------------------------------|
| user    | User         | users          | soft | [User](#user)                 |
| admin   | Admin        | admins         | soft | [Admin](#admin)               |
| product | Product      | products       | soft | [Product](#product)           |
| cart    | Cart         | carts          | 없음 | [Cart](#cart)                 |
| cart    | CartItem     | cart_items     | hard | [CartItem](#cartitem)         |
| order   | Order        | orders         | 없음 | [Order](#order)               |
| order   | OrderItem    | order_items    | 없음 | [OrderItem](#orderitem)       |
| payment | Payment      | payments       | 없음 | [Payment](#payment)           |
| payment | Refund       | refunds        | 없음 | [Refund](#refund)             |
| payment | WebhookEvent | webhook_events | 없음 | [WebhookEvent](#webhookevent) |

## ERD

```mermaid
erDiagram
    User ||--o| Admin : "관리자 권한"
    Admin |o--o{ Product : "상품 등록"
    User ||--o| Cart : "장바구니"
    Cart ||--o{ CartItem : "담긴 상품"
    Product ||--o{ CartItem : ""
    User ||--o{ Order : "주문"
    Order ||--|{ OrderItem : "주문 항목"
    Product ||--o{ OrderItem : ""
    Order ||--|| Payment : "결제"
    Order ||--o| Refund : "환불"
    Payment ||..o{ WebhookEvent : "portone_payment_id (FK 없음)"

    User {
        bigint id PK
        string email UK
        string name
    }
    Admin {
        bigint id PK
        bigint user_id FK
        string admin_level
    }
    Product {
        bigint id PK
        bigint admin_id FK
        string name
        bigint price
        int stock
        string status
    }
    Cart {
        bigint id PK
        bigint user_id FK
    }
    CartItem {
        bigint id PK
        bigint cart_id FK
        bigint product_id FK
        int quantity
    }
    Order {
        bigint id PK
        string order_number UK
        bigint user_id FK
        string status
        bigint total_amount
    }
    OrderItem {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        string product_name
        bigint unit_price
        int quantity
    }
    Payment {
        bigint id PK
        bigint order_id FK
        string portone_payment_id UK
        bigint amount
        string status
    }
    Refund {
        bigint id PK
        bigint order_id FK
        bigint amount
        string reason
        datetime refunded_at
    }
    WebhookEvent {
        bigint id PK
        string webhook_id UK
        string event_type
        string portone_payment_id
        string status
    }
```

- 모든 엔티티는 `BaseEntity`의 공통 컬럼을 가진다. (다이어그램에서는 생략)
- `FK` 는 외래 키, `UK` 는 유니크 키. `Cart.user_id`, `Admin.user_id`, `Payment.order_id`, `Refund.order_id`, `CartItem(cart_id, product_id)` 는 UNIQUE 이다.
- `WebhookEvent` 는 FK 없이 `portone_payment_id` 값으로만 `Payment` 와 연결된다. (점선)

## 공통 컬럼 (BaseEntity)

모든 엔티티가 상속한다. 각 엔티티 명세의 필드 표에는 적지 않는다.

| 이름       | 데이터타입    | 필수 | 제약      | 설명                             |
|------------|---------------|------|-----------|----------------------------------|
| created_at | LocalDateTime | Y    | 수정 불가 | 생성 시각 (자동)                 |
| created_by | Long          | N    | 수정 불가 | 생성한 회원 id (자동)            |
| updated_at | LocalDateTime | Y    |           | 수정 시각 (자동)                 |
| updated_by | Long          | N    |           | 수정한 회원 id (자동)            |
| deleted_at | LocalDateTime | N    |           | 삭제 시각. 값이 있으면 삭제된 행 |
| deleted_by | Long          | N    |           | 삭제한 회원 id                   |

- `delete: soft` 인 엔티티 (users, admins, products)는 deleted_at 으로 삭제를 표시하고, 조회할 때 삭제된 행을 제외한다.
- `delete: hard` 는 행을 실제로 삭제한다 (현재 cart_items 뿐).
- `delete: 없음` 은 삭제하는 코드가 없다는 뜻이다 (carts, orders, order_items, payments, refunds, webhook_events). 모두 deleted_at 컬럼은 가지지만 쓰지 않는다. 삭제·보관 정책은
  `결정 필요`

---

## 엔티티별 명세

### User

| domain | table | delete |
|---|---|---|
| user | users | soft |

#### 01. 설명

쇼핑몰 회원. 고객과 관리자 모두 User 로 로그인하며, 관리자 권한은 Admin 엔티티가 따로 가진다.
공통 컬럼 (BaseEntity)은 [공통 컬럼](#공통-컬럼-baseentity) 참조.

#### 02. 필드

| 이름     | 데이터타입  | 필수 | 제약               | 설명                                                        |
|----------|-------------|------|--------------------|-------------------------------------------------------------|
| id       | Long        | Y    | PK, AUTO_INCREMENT | 회원 식별자                                                 |
| name     | String(50)  | Y    |                    | 회원 이름                                                   |
| email    | String(100) | Y    | UNIQUE             | 로그인 이메일                                               |
| password | String(255) | Y    |                    | 암호화된 비밀번호 (EncodedPassword). 응답에 포함하지 않는다 |
| phone    | String(20)  | Y    |                    | 전화번호                                                    |

#### 03. 연관관계

| 이름   | 대상  | 관계   | 설명                                                              |
|--------|-------|--------|-------------------------------------------------------------------|
| admin  | Admin | 1:0..1 | 관리자인 회원만 Admin 행을 가진다. FK 는 admins.user_id           |
| cart   | Cart  | 1:0..1 | 회원당 장바구니 1개. FK 는 carts.user_id                          |
| orders | Order | 1:N    | 회원의 주문. FK 는 orders.user_id (단방향, User 쪽에는 필드 없음) |

#### 04. 규칙

- 탈퇴는 소프트 삭제 (deletedAt, deletedBy 기록). 조회할 때 삭제된 회원은 제외한다.
- 관리자 계정은 탈퇴·삭제할 수 없다 (`CANNOT_DELETE_ADMIN_USER`).
- 엔티티에서 바꿀 수 있는 값은 phone 뿐이다 (`updatePhone`). 이름·이메일·비밀번호 변경은 `결정 필요`
- 탈퇴한 회원의 이메일 재가입 허용 여부는 `결정 필요` (email UNIQUE 라 삭제 행과도 충돌한다)

---

### Admin

| domain | table | delete |
|---|---|---|
| admin | admins | soft |

#### 01. 설명

관리자 권한 정보. User 한 명에 Admin 행이 최대 하나 붙고, 권한 등급 (AdminLevel)과 임명 시각을 가진다.
공통 컬럼 (BaseEntity)은 [공통 컬럼](#공통-컬럼-baseentity) 참조.

#### 02. 필드

| 이름         | 데이터타입    | 필수 | 제약                  | 설명                           |
|--------------|---------------|------|-----------------------|--------------------------------|
| id           | Long          | Y    | PK, AUTO_INCREMENT    | 관리자 식별자                  |
| user_id      | Long          | N    | FK → users.id, UNIQUE | 관리자인 회원                  |
| admin_level  | AdminLevel    | Y    |                       | 관리자 등급                    |
| appointed_at | LocalDateTime | N    |                       | 임명 시각. 재임명하면 갱신된다 |

#### 03. 연관관계

| 이름 | 대상 | 관계       | 설명        |
|------|------|------------|-------------|
| user | User | 1:1 (LAZY) | 관리자 본인 |

#### 04. 규칙

**AdminLevel**

| 값        | 설명        |
|-----------|-------------|
| `SUPER`   | 최고 관리자 |
| `MANAGER` | 일반 관리자 |

- 관리자 해제는 소프트 삭제. user_id 가 UNIQUE 라 같은 회원을 다시 임명할 때는 새로 만들지 않고 기존 행을 복구한다 (`reappoint`: deletedAt 해제, 등급·임명 시각 갱신).
- SUPER 여부는 `isSuper()` 로 확인한다.
- SUPER 와 MANAGER 의 권한 차이는 `결정 필요`
- user_id 는 nullable 이다. 회원 없는 관리자 허용 여부는 `결정 필요`

---

### Product

| domain | table | delete |
|---|---|---|
| product | products | soft |

#### 01. 설명

판매하는 컴퓨터 용품. 가격, 재고, 판매 상태, 이미지 URL 을 가진다.
공통 컬럼 (BaseEntity)은 [공통 컬럼](#공통-컬럼-baseentity) 참조.

#### 02. 필드

| 이름        | 데이터타입    | 필수 | 제약               | 설명                              |
|-------------|---------------|------|--------------------|-----------------------------------|
| id          | Long          | Y    | PK, AUTO_INCREMENT | 상품 식별자                       |
| admin_id    | Long          | N    | FK → admins.id     | 상품을 등록한 관리자              |
| name        | String(100)   | Y    |                    | 상품명                            |
| price       | Long          | Y    | 0 이상             | 판매 가격 (원 단위)               |
| stock       | Integer       | Y    | 0 이상             | 판매 가능한 재고 수량             |
| status      | ProductStatus | Y    |                    | 판매 상태                         |
| description | TEXT          | N    |                    | 상품 설명                         |
| image_url   | String(500)   | N    |                    | 상품 이미지 URL (S3 + CloudFront) |

#### 03. 연관관계

| 이름  | 대상  | 관계       | 설명          |
|-------|-------|------------|---------------|
| admin | Admin | N:1 (LAZY) | 등록한 관리자 |

#### 04. 규칙

**ProductStatus**

| 값             | 설명      |
|----------------|-----------|
| `ON_SALE`      | 판매 중   |
| `SOLDOUT`      | 품절      |
| `DISCONTINUED` | 판매 중단 |

- 생성 시 status 를 안 주면 ON_SALE. 재고가 0 이고 DISCONTINUED 가 아니면 SOLDOUT 으로 만든다.
- 재고 변경 (`updateStock`): DISCONTINUED 는 상태를 유지한다. 그 외에는 재고 0 → SOLDOUT, 재고 있음 → ON_SALE.
- 상태 변경 (`ProductRepository.updateStatus` 조건부 UPDATE): 재고가 0 인데 ON_SALE 로 바꾸면 SOLDOUT 이 된다.
- 주문 생성 시 재고를 차감하고 (재고 0 이 되면 SOLDOUT), 주문 취소·결제 만료·환불 시 복구한다 (복구된 SOLDOUT 상품은 ON_SALE).
- 가격·재고가 0 미만이면 예외 (`INVALID_PRODUCT_PRICE`, `INVALID_PRODUCT_STOCK`).
- 삭제는 소프트 삭제. 상품 삭제·DISCONTINUED 로 상태 변경 시 모든 장바구니에서 그 상품을 뺀다 (`CartService.clearCartByProduct`).
- admin_id 는 nullable 이다. 등록 관리자가 해제 (삭제)된 뒤의 처리는 `결정 필요`

---

### Cart

| domain | table | delete |
|---|---|---|
| cart | carts | 없음 |

#### 01. 설명

회원의 장바구니. 회원 1명당 1개이며 담긴 상품은 CartItem 이 가진다.
공통 컬럼 (BaseEntity)은 [공통 컬럼](#공통-컬럼-baseentity) 참조.

#### 02. 필드

| 이름    | 데이터타입 | 필수 | 제약                  | 설명            |
|---------|------------|------|-----------------------|-----------------|
| id      | Long       | Y    | PK, AUTO_INCREMENT    | 장바구니 식별자 |
| user_id | Long       | N    | FK → users.id, UNIQUE | 장바구니 주인   |

#### 03. 연관관계

| 이름  | 대상     | 관계       | 설명                                                                |
|-------|----------|------------|---------------------------------------------------------------------|
| user  | User     | 1:1 (LAZY) | 회원당 장바구니 1개                                                 |
| items | CartItem | 1:N        | 담긴 상품. FK 는 cart_items.cart_id (단방향, Cart 쪽에는 필드 없음) |

#### 04. 규칙

- 회원당 1개 (user_id UNIQUE).
- 장바구니 행 자체를 삭제하는 코드는 없다 (항목만 삭제). 회원 탈퇴·관리자 회원 삭제 시 항목을 모두 비운다 (`CartService.clearCartByUser`).
- 장바구니는 처음 상품을 담을 때 만든다 (`CartService.findOrCreateCart`). 조회만으로는 만들지 않는다.

---

### CartItem

| domain | table | delete |
|---|---|---|
| cart | cart_items | hard |

#### 01. 설명

장바구니에 담긴 상품 한 줄.
공통 컬럼 (BaseEntity)은 [공통 컬럼](#공통-컬럼-baseentity) 참조.

#### 02. 필드

| 이름       | 데이터타입 | 필수 | 제약                                          | 설명                 |
|------------|------------|------|-----------------------------------------------|----------------------|
| id         | Long       | Y    | PK, AUTO_INCREMENT                            | 장바구니 항목 식별자 |
| cart_id    | Long       | N    | FK → carts.id, UNIQUE(cart_id, product_id)    | 속한 장바구니        |
| product_id | Long       | N    | FK → products.id, UNIQUE(cart_id, product_id) | 담은 상품            |
| quantity   | int        | Y    | 1 이상                                        | 수량                 |

#### 03. 연관관계

| 이름    | 대상    | 관계       | 설명          |
|---------|---------|------------|---------------|
| cart    | Cart    | N:1 (LAZY) | 속한 장바구니 |
| product | Product | N:1 (LAZY) | 담은 상품     |

#### 04. 규칙

- 같은 장바구니에 같은 상품을 두 줄로 담을 수 없다 (`uk_cart_product`). 이미 담긴 상품을 다시 담으면 수량을 더한다 (`addQuantity`).
- 수량 변경은 새 값으로 바꾼다 (`updateQuantity`).
- 삭제는 하드 삭제: 단건, 장바구니 비우기, 상품별 일괄, 선택 항목 일괄 (`deleteAllByIdIn`).
- 수량 1 이상 검증은 엔티티가 아니라 요청 DTO (`CartItemCreateRequest`, `CartItemUpdateRequest`의 `@Min(1)`)에서 한다.

---

### Order

| domain | table | delete |
|---|---|---|
| order | orders | 없음 |

#### 01. 설명

고객의 주문. 주문번호, 상태, 총 금액, 배송지, 결제·환불·취소 시각을 가진다. 주문 항목은 OrderItem, 결제는 Payment 가 가진다.
공통 컬럼 (BaseEntity)은 [공통 컬럼](#공통-컬럼-baseentity) 참조.

#### 02. 필드

| 이름             | 데이터타입    | 필수 | 제약                   | 설명                                         |
|------------------|---------------|------|------------------------|----------------------------------------------|
| id               | Long          | Y    | PK, AUTO_INCREMENT     | 주문 식별자                                  |
| order_number     | String(30)    | Y    | UNIQUE                 | 주문번호. `yyyyMMddHHmmss-난수12자리` (27자) |
| user_id          | Long          | N    | FK → users.id          | 주문한 회원                                  |
| status           | OrderStatus   | Y    | 기본값 PENDING_PAYMENT | 주문 상태                                    |
| total_amount     | Long          | Y    |                        | 총 주문 금액 (원)                            |
| shipping_address | String(255)   | Y    |                        | 배송지                                       |
| paid_at          | LocalDateTime | N    |                        | 결제 확인 시각                               |
| refunded_at      | LocalDateTime | N    |                        | 환불 완료 시각                               |
| cancelled_at     | LocalDateTime | N    |                        | 결제대기 주문이 취소·만료된 시각             |

인덱스: `idx_orders_user_id_created_at`(user_id, created_at), `idx_orders_paid_at`(paid_at), `idx_orders_status_created_at`
(status, created_at, 만료 대상 조회용)

#### 03. 연관관계

| 이름    | 대상      | 관계       | 설명                                                                   |
|---------|-----------|------------|------------------------------------------------------------------------|
| user    | User      | N:1 (LAZY) | 주문한 회원                                                            |
| items   | OrderItem | 1:N        | 주문 항목. FK 는 order_items.order_id (단방향, Order 쪽에는 필드 없음) |
| payment | Payment   | 1:1        | 주문당 결제 1건. FK 는 payments.order_id                               |
| refund  | Refund    | 1:0..1     | 환불된 주문만 환불 이력을 가진다. FK 는 refunds.order_id               |

#### 04. 규칙

**OrderStatus**

| 값                | 설명        |
|-------------------|-------------|
| `PENDING_PAYMENT` | 결제대기    |
| `ORDERED`         | 주문완료    |
| `PREPARING`       | 상품준비중  |
| `READY_TO_SHIP`   | 배송준비중  |
| `SHIPPING`        | 배송중      |
| `DELIVERED`       | 배송완료    |
| `REFUND_REQUESTED`| 환불처리중 (PortOne 취소 진행 중, 관리자 상태 변경 불가) |
| `REFUNDED`        | 환불완료    |
| `EXPIRED`         | 결제기한 만료 |
| `CANCELLED`       | 주문취소    |

- 생성 시 상태는 PENDING_PAYMENT. 주문 생성 때 Payment (READY)도 함께 만든다.
- 고객 취소: PENDING_PAYMENT → CANCELLED (cancelledAt 기록). 그 외 상태에서는 예외 (`ORDER_NOT_CANCELLABLE`).
- 결제 만료: PENDING_PAYMENT → EXPIRED. 스케줄러 (`OrderExpirationScheduler`)가 1분마다 실행하며, 생성 후 30분이 지난 주문이 대상이다.
- 관리자 상태 변경은 한 단계씩만: ORDERED → PREPARING → READY_TO_SHIP → SHIPPING → DELIVERED. 다음 단계가 없으면 예외
  (`ORDER_STATUS_NOT_UPDATABLE`). `OrderRepository.updateStatusIfCurrent` 조건부 UPDATE로 바꾸며, 그사이 상태가 바뀌었으면 예외 (`ORDER_STATUS_CHANGED`).
- 환불 가능 상태: ORDERED, PREPARING (`isRefundable`). 환불 요청 시 먼저 REFUND_REQUESTED로 선점하고, PortOne 취소가 성공하면 REFUNDED + refundedAt 기록, 실패하면 원래 상태로 되돌린다.
- 배송지 변경 가능 상태: PENDING_PAYMENT, ORDERED, PREPARING (`isAddressEditable`). 그 외에는 예외 (`ORDER_ADDRESS_NOT_EDITABLE`).
- 다른 사람의 주문에 접근하면 404 로 응답한다 (존재 여부를 숨김).
- 결제 확인: PENDING_PAYMENT → ORDERED (paidAt 기록). 엔티티 메서드가 아니라 `OrderRepository.completeIfPending` 조건부 UPDATE 로 바꾼다. 고객 취소 (`cancelMyOrderIfPending`)·결제 만료 (`cancelIfPending`)도 같은 방식이라, 동시에 와도 먼저 바꾼 하나만 반영된다.
- 환불 선점: `updateStatusIfCurrent` 조건부 UPDATE로 ORDERED · PREPARING → REFUND_REQUESTED (0건이면 `NOT_REFUNDABLE`).
- 환불 완료: `Order.refund()` 가 REFUND_REQUESTED 인지 검사한 뒤 REFUNDED 로 바꾼다 (아니면 `NOT_REFUNDABLE`).
- 주문 삭제 경로는 없다. 삭제·보관 정책은 `결정 필요`

---

### OrderItem

| domain | table | delete |
|---|---|---|
| order | order_items | 없음 |

#### 01. 설명

주문에 포함된 상품 한 줄. 주문 당시의 상품명과 단가를 복사해 두어, 이후 상품이 바뀌거나 삭제돼도 주문 내역이 유지된다.
공통 컬럼 (BaseEntity)은 [공통 컬럼](#공통-컬럼-baseentity) 참조.

#### 02. 필드

| 이름         | 데이터타입  | 필수 | 제약               | 설명                        |
|--------------|-------------|------|--------------------|-----------------------------|
| id           | Long        | Y    | PK, AUTO_INCREMENT | 주문 항목 식별자            |
| order_id     | Long        | Y    | FK → orders.id     | 속한 주문                   |
| product_id   | Long        | N    | FK → products.id   | 주문한 상품                 |
| product_name | String(100) | Y    |                    | 주문 당시 상품명 (스냅샷)   |
| unit_price   | Long        | Y    |                    | 주문 당시 단가 (스냅샷, 원) |
| quantity     | Integer     | Y    |                    | 수량                        |

#### 03. 연관관계

| 이름    | 대상    | 관계       | 설명        |
|---------|---------|------------|-------------|
| order   | Order   | N:1 (LAZY) | 속한 주문   |
| product | Product | N:1 (LAZY) | 주문한 상품 |

#### 04. 규칙

- order_id 는 NOT NULL 이다. 팀 규칙 (FK NULL 허용)의 예외: 주문 없는 주문 항목은 없다.
- 상품명과 단가는 주문 시점 값으로 고정하고 이후 바꾸지 않는다.
- 주문 항목 합계 (unit_price × quantity)와 orders.total_amount 의 일치 검증 위치는 `결정 필요`

---

### Payment

| domain | table | delete |
|---|---|---|
| payment | payments | 없음 |

#### 01. 설명

주문의 결제 정보. 주문 생성 때 READY 로 만들어지고, PortOne 결제 확인 결과에 따라 상태가 바뀐다.
공통 컬럼 (BaseEntity)은 [공통 컬럼](#공통-컬럼-baseentity) 참조.

#### 02. 필드

| 이름               | 데이터타입    | 필수 | 제약                   | 설명                                                          |
|--------------------|---------------|------|------------------------|---------------------------------------------------------------|
| id                 | Long          | Y    | PK, AUTO_INCREMENT     | 결제 식별자                                                   |
| order_id           | Long          | N    | FK → orders.id, UNIQUE | 결제 대상 주문                                                |
| portone_payment_id | String(64)    | Y    | UNIQUE                 | PortOne 에 넘기는 결제 번호. 서버가 `payment-` + UUID 로 생성 |
| amount             | Long          | Y    |                        | 결제 금액 (원). 주문의 total_amount 를 복사                   |
| status             | PaymentStatus | Y    |                        | 결제 상태                                                     |
| method             | String(30)    | N    |                        | 결제 수단 (CARD 등). 결제 확인 때 PortOne 응답으로 채움       |
| approved_at        | LocalDateTime | N    |                        | 결제 승인 시각                                                |
| cancelled_at       | LocalDateTime | N    |                        | 결제 전 취소 또는 환불 시각                                   |

#### 03. 연관관계

| 이름  | 대상  | 관계       | 설명            |
|-------|-------|------------|-----------------|
| order | Order | 1:1 (LAZY) | 주문당 결제 1건 |

#### 04. 규칙

**PaymentStatus**

| 값          | 설명                         |
|-------------|------------------------------|
| `READY`     | 결제 전                      |
| `PAID`      | 결제 확인 성공               |
| `FAILED`    | 결제 안 됨 또는 금액 불일치 (현재 미사용) |
| `CANCELLED` | 결제 전 취소 · 30분 만료     |
| `REFUNDED`  | 결제 후 환불                 |

- 상태 전이: READY → PAID / CANCELLED, PAID → REFUNDED. 그 외 전이는 예외 (`PAYMENT_STATUS_NOT_UPDATABLE`). 역방향은 `결정 필요`
- READY → FAILED (`markFailed`, `PaymentService.failPayment`)는 코드에 있지만 호출하는 곳이 없다. 결제 확인 검사 실패 시에는 상태를 바꾸지 않는다.
- 금액은 주문 생성 시 주문에서 가져온다 (요청 값을 신뢰하지 않는다).
- CANCELLED, REFUNDED 모두 cancelled_at 에 시각을 기록한다. 둘을 구분하는 컬럼은 status 뿐이다.
- 결제 실패 (FAILED) 후 같은 주문의 재결제는 order_id UNIQUE 때문에 새 행을 만들 수 없다. 재결제 정책은 `결정 필요`

---

### Refund

| domain | table | delete |
|---|---|---|
| payment | refunds | 없음 |

#### 01. 설명

주문의 환불 이력. PortOne 결제 취소가 성공한 뒤에 저장한다.
공통 컬럼 (BaseEntity)은 [공통 컬럼](#공통-컬럼-baseentity) 참조.

#### 02. 필드

| 이름        | 데이터타입    | 필수 | 제약                   | 설명                           |
|-------------|---------------|------|------------------------|--------------------------------|
| id          | Long          | Y    | PK, AUTO_INCREMENT     | 환불 식별자                    |
| order_id    | Long          | N    | FK → orders.id, UNIQUE | 환불한 주문                    |
| amount      | Long          | Y    |                        | 환불 금액 (원). 결제 금액을 복사 |
| reason      | String(255)   | N    |                        | 환불 사유                      |
| refunded_at | LocalDateTime | Y    |                        | 환불 완료 시각 (생성 시 현재 시각) |

#### 03. 연관관계

| 이름  | 대상  | 관계       | 설명        |
|-------|-------|------------|-------------|
| order | Order | 1:1 (LAZY) | 환불한 주문 |

#### 04. 규칙

- 주문당 환불 이력은 1건이다 (order_id UNIQUE).
- 환불 금액은 결제 (Payment) 금액을 그대로 쓴다. 부분 환불은 없다.
- 환불 사유는 환불 API 에서 필수 (`@NotBlank`, 255자 이하)이지만 컬럼은 nullable 이다.
- 환불 처리 순서: 주문 REFUND_REQUESTED 선점 → PortOne 결제 취소 (실패 시 원래 상태로) → (한 트랜잭션) 주문 REFUNDED + 재고 복구, 결제 REFUNDED, 환불 이력 저장.

---

### WebhookEvent

| domain | table | delete |
|---|---|---|
| payment | webhook_events | 없음 |

#### 01. 설명

PortOne 이 보낸 웹훅의 수신 이력. 같은 웹훅이 다시 와도 한 번만 처리하도록 웹훅 ID 를 기록하고, 원문을 함께 보관한다.
공통 컬럼 (BaseEntity)은 [공통 컬럼](#공통-컬럼-baseentity) 참조.

#### 02. 필드

| 이름               | 데이터타입         | 필수 | 제약               | 설명                                      |
|--------------------|--------------------|------|--------------------|-------------------------------------------|
| id                 | Long               | Y    | PK, AUTO_INCREMENT | 웹훅 이벤트 식별자                        |
| webhook_id         | String(100)        | Y    | UNIQUE             | PortOne 웹훅 고유 ID (`webhook-id` 헤더)  |
| event_type         | String(50)         | Y    |                    | 이벤트 종류 (`Transaction.Paid` 등)       |
| portone_payment_id | String(64)         | N    |                    | PortOne 결제 번호. FK 가 아니다           |
| payload            | TEXT               | Y    |                    | 웹훅 요청 본문 원문                       |
| status             | WebhookEventStatus | Y    | String(20)         | 처리 결과                                 |
| received_at        | LocalDateTime      | Y    |                    | 웹훅 수신 시각 (서버 현재 시각)           |

#### 03. 연관관계

없음. `portone_payment_id` 값으로 Payment 와 논리적으로만 연결된다 (FK 없음).

#### 04. 규칙

**WebhookEventStatus**

| 값          | 설명                                       |
|-------------|--------------------------------------------|
| `PROCESSED` | 처리 완료                                  |
| `IGNORED`   | 처리 대상이 아닌 이벤트, 서버에 없는 결제  |
| `FAILED`    | 처리 실패                                  |

- webhook_id 가 UNIQUE 라, 이미 기록된 웹훅이 다시 오면 처리하지 않는다.
- 서명 검증에 실패한 웹훅은 저장하지 않는다.
- `FAILED` 는 enum 에만 있고 저장하는 코드는 아직 없다. 사용 여부는 `결정 필요`
