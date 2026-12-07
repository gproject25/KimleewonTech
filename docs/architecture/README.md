# 도메인별 아키텍처

도메인 (패키지)별로 컨트롤러, 서비스, 저장소의 구성과 다른 도메인과의 의존 관계를 정리한 문서입니다.
전체 시스템 구성과 배포는 [루트 README](../../README.md#아키텍처)를 참고하세요.

## 목차

1. [도메인 한눈에 보기](#도메인-한눈에-보기)
2. [User](#user)
3. [Product](#product)
4. [Cart](#cart)
5. [Order](#order)
6. [Payment](#payment)
7. [Admin](#admin)
8. [Common](#common)

---

## 도메인 한눈에 보기

| 도메인  | 역할                                           | 주요 클래스                                                                      |
|---------|------------------------------------------------|----------------------------------------------------------------------------------|
| user    | 회원가입 · 로그인 · 내 정보 · 회원 탈퇴        | `AuthService`, `UserService`, `UserRemoveFacade`                                 |
| product | 상품 조회 · 관리자 상품 관리 · 재고 차감/복구  | `ProductService`, `AdminProductService`, `ProductImageEventListener`             |
| cart    | 장바구니 담기 · 수량 변경 · 삭제               | `CartService`                                                                    |
| order   | 주문 생성 · 조회 · 취소 · 만료 · 상태 관리     | `OrderService`, `OrderExpirationScheduler`                                       |
| payment | 결제 확인 · 환불 · 웹훅                        | `PaymentFacade`, `PaymentService`, `WebhookService`, `PortOneClient`             |
| admin   | 관리자 임명 · 회원 · 주문 · 매출 관리          | `AdminService`, `AdminUserService`, `AdminOrderService`, `AdminDashboardService` |
| common  | 인증 · 권한 · 예외 · 응답 형식 · 이미지 저장소 | `JwtAuthFilter`, `SecurityConfig`, `GlobalExceptionHandler`                      |

> 주문 · 결제의 시간 순서는 [주문 · 결제 시퀀스](../sequence/README.md)를 참고하세요.

---

## User

![user](../images/user.png)

회원 API는 컨트롤러가 `AuthService` · `UserService` · `UserRemoveFacade`를 호출하고, 주문 · 장바구니 · 관리자 쪽에서는 `UserService`로 회원을 조회 ·
삭제합니다.

| 메서드                       | 호출하는 쪽                                                                          | 설명                                                                |
|------------------------------|--------------------------------------------------------------------------------------|---------------------------------------------------------------------|
| `createUser`                 | `AuthController`, `AdminSeedRunner`                                                  | 이메일 중복 확인 → BCrypt 암호화 → 저장 (시드 관리자 생성에도 사용) |
| `login`                      | `AuthController`                                                                     | 탈퇴하지 않은 회원 조회 · 비밀번호 비교 후 JWT 발급                 |
| `findMyInfo`, `updateMyInfo` | `UserController`                                                                     | 내 정보 조회 · 전화번호 변경                                        |
| `removeMyAccount` (Facade)   | `UserController`                                                                     | 비밀번호 · 관리자 여부 · 진행 중 주문 검사 후 탈퇴                  |
| `findUser`                   | `OrderService`, `CartService`, `AdminService`, `UserRemoveFacade`, `AdminSeedRunner` | 탈퇴하지 않은 회원 조회 (없으면 404)                                |
| `findUsers`                  | `AdminUserService`                                                                   | 관리자 회원 목록 (이름 · 이메일 검색)                               |
| `removeUser`                 | `UserRemoveFacade`, `AdminUserService`                                               | soft delete (삭제한 회원 ID 기록)                                   |
| `findOrderDetailedInfo`      | `AdminOrderService`                                                                  | 관리자 주문 상세의 주문자 정보 (탈퇴 회원도 조회)                   |

- **회원가입 · 로그인**: 가입은 이메일 중복 확인 → BCrypt 암호화 → 저장 순서입니다. 로그인은 탈퇴하지 않은 회원을 조회해 비밀번호를 비교하고, 관리자면 등급을 담아 JWT를 발급합니다. 이메일과
  비밀번호 중 무엇이 틀렸는지 알려 주지 않고 같은 `INVALID_CREDENTIALS`로 응답합니다.
- **회원 탈퇴** (`UserRemoveFacade`): 비밀번호 일치 → 관리자 아님 → 진행 중 주문 없음 순서로 검증하고, 통과하면 장바구니를 비운 뒤 soft delete 합니다. 한 트랜잭션이라 중간에
  실패하면 모두 취소됩니다.
- **의존**: 관리자 등급은 `AdminService`, 진행 중 주문은 `OrderService`, 장바구니는 `CartService`를 거칩니다. 다른 도메인의 Repository를 직접 쓰지 않습니다.

패키지: `user/controller`, `user/service`, `user/facade`, `user/entity`, `user/repository`

---

## Product

![product](../images/product.png)

상품 API는 고객용 `ProductService`와 관리자용 `AdminProductService`로 나뉘고, 주문 · 장바구니 쪽에서는 `ProductService`로 상품을 조회하고 재고를 차감 · 복구합니다.

| 메서드                                         | 호출하는 쪽                 | 설명                                                         |
|------------------------------------------------|-----------------------------|--------------------------------------------------------------|
| `findProducts`, `findCustomerProduct`          | `CustomerProductController` | 고객 상품 목록 · 상세 (삭제 · 판매 중단 상품 제외)           |
| `findProduct`                                  | `CartService`               | 장바구니 담기 시 삭제되지 않은 상품 조회 (없으면 404)        |
| `deductStock`                                  | `OrderService`              | 조건부 UPDATE로 재고 차감 (재고 부족 · 판매 중 아님이면 409) |
| `markSoldOut`                                  | `OrderService`              | 차감 후 재고가 0인 상품을 품절로 변경                        |
| `getOrderInfos`                                | `OrderService`              | 주문 스냅샷용 상품명 · 단가 조회                             |
| `restoreStock`                                 | `OrderService`              | 주문 취소 · 만료 · 환불 시 재고 복구, 품절이었으면 판매 재개 |
| `createProduct`, `updateProduct` (Admin)       | `AdminProductController`    | 상품 등록 · 수정 (이미지 업로드는 트랜잭션 밖)               |
| `updateStatus`, `updateStock` (Admin)          | `AdminProductController`    | 판매 상태 · 재고 변경 (판매 중단이면 장바구니에서 제거)      |
| `findAdminProducts`, `deleteProduct` (Admin)   | `AdminProductController`    | 관리자 상품 목록 (이름 · 재고 · 상태 검색), soft delete      |
| `deleteOldImage` (`ProductImageEventListener`) | 상품 수정 커밋 후 이벤트    | 교체 전 이미지 삭제                                          |

- **재고 차감**: `재고 >= 수량 · 판매 중 · 삭제 안 됨` 조건을 건 UPDATE 한 번으로 확인과 차감을 같이 합니다. 0건이면 상품이 없을 때 `PRODUCT_NOT_FOUND`(404), 그 외는
  `OUT_OF_STOCK`(409)입니다. 주문 쪽에서 상품 ID 순으로 차감해 데드락을 피합니다. 결정 배경은 [ADR-001](../adr/001-stock-deduction-timing.md)을 참고하세요.
- **재고 복구**: soft delete 된 상품도 복구합니다. (상품이 삭제돼도 주문 취소 · 환불이 막히지 않도록) 재고가 생긴 품절 상품은 판매 중으로 되돌립니다.
- **상태 변경**: 판매 중으로 바꿔도 재고가 0이면 품절로 저장합니다. 판매 중단 · 삭제 시 `CartService.clearCartByProduct`로 모든 장바구니에서 뺍니다.
- **이미지**: 등록 · 수정은 업로드를 트랜잭션 밖에서 먼저 하고, DB는 `TransactionTemplate`으로 짧게 저장합니다. DB 저장이 실패하면 방금 올린 이미지를 지우고,
  교체된 기존 이미지는 커밋 후 이벤트 리스너가 지웁니다. (롤백됐는데 기존 이미지만 사라지는 일을 막기 위해)
- **의존**: 등록한 관리자는 `AdminService`, 장바구니 정리는 `CartService`를 거칩니다.

패키지: `product/controller`, `product/service`, `product/listener`, `product/entity`, `product/repository`

---

## Cart

![cart](../images/cart.png)

장바구니 API는 컨트롤러가 `CartService`를 호출하고, 주문 · 회원 · 상품 쪽에서는 `CartService`로 주문한 항목을 지우거나 장바구니를 비웁니다.

| 메서드                                                       | 호출하는 쪽                            | 설명                                                  |
|--------------------------------------------------------------|----------------------------------------|-------------------------------------------------------|
| `findCart`                                                   | `CartController`                       | 내 장바구니 조회 (없으면 만들지 않고 빈 목록)         |
| `createCartItem`, `updateCartItemQuantity`, `removeCartItem` | `CartController`                       | 담기 · 수량 변경 · 항목 삭제 (재고 · 판매 상태 검증)  |
| `removeCartItems`                                            | `OrderService`                         | 주문 생성 시 요청 항목 삭제, 건수가 다르면 404로 롤백 |
| `clearCartByUser`                                            | `UserRemoveFacade`, `AdminUserService` | 회원 탈퇴 · 삭제 시 장바구니 비우기                   |
| `clearCartByProduct`                                         | `AdminProductService`                  | 상품 삭제 · 판매 중단 시 모든 장바구니에서 제거       |

- **담기 검증 순서**: 상품 조회 → 판매 중단은 404 → 품절 · 재고 0은 409 → 장바구니가 없으면 이때만 생성 → 같은 상품은 수량 합산 → 합계가 재고를 넘으면 409입니다. 조회만으로는 장바구니를
  만들지 않습니다.
- **내 항목만**: 남의 항목이나 없는 항목은 모두 404로 응답해 존재 여부를 숨깁니다. 항목은 soft delete 없이 실제로 삭제합니다. (다시 담을 때 `UK(cart_id, product_id)`
  충돌을 피하기 위해)
- **주문용 삭제**: 주문 생성 때 요청한 항목을 삭제하고, 삭제 건수가 맞지 않으면 예외로 롤백합니다. 같은 주문이 동시에 두 번 들어오면 늦은 요청이 실패합니다. (중복 주문 방지)

패키지: `cart/controller`, `cart/service`, `cart/entity`, `cart/repository`

---

## Order

![order](../images/order.png)

주문 생성 · 취소 · 만료는 `OrderService`가 다른 도메인 서비스를 호출해 처리하고, 결제 · 관리자 · 회원 쪽에서 `OrderService`를 호출합니다.

| 메서드                                 | 호출하는 쪽                            | 설명                                                      |
|----------------------------------------|----------------------------------------|-----------------------------------------------------------|
| `createOrder`                          | `OrderController`                      | 장바구니 삭제 · 재고 차감 · 주문 · 결제(`READY`) 생성     |
| `findOrder`, `findOrderList`           | `OrderController`                      | 내 주문 상세 · 목록 (주문 항목은 한 번에 조회해 N+1 방지) |
| `updateShippingAddress`, `cancelOrder` | `OrderController`                      | 조건부 UPDATE로 상태 검사와 변경을 한 번에 처리           |
| `cancelPendingOrder`                   | `OrderExpirationScheduler`             | 30분 지난 결제대기 주문을 만료, 재고 복구                 |
| `findMyOrder`                          | `PaymentFacade`                        | 내 주문 조회 (없거나 남의 주문이면 404)                   |
| `completeOrderIfPending`               | `PaymentFacade`                        | 결제대기일 때만 주문완료 (결제 확인 · 웹훅 공통)          |
| `refundOrder`                          | `PaymentFacade`                        | PortOne 취소 성공 후 주문 환불 · 재고 복구                |
| `findAdminOrders`, `updateOrderStatus` | `AdminOrderService`                    | 관리자 주문 목록, 상태를 한 단계씩 변경                   |
| `findSalesSummary`                     | `AdminDashboardService`                | 기간 매출 집계 (결제 · 환불 기준일 따로)                  |
| `findOrderSummaries`                   | `AdminUserService`                     | 회원별 주문 수 · 결제 금액 (GROUP BY 한 번)               |
| `hasOrderInProgress`                   | `AdminUserService`, `UserRemoveFacade` | 진행 중인 주문이 있으면 회원 삭제 · 탈퇴 불가             |
| `findAdminOrderDetail`                 | `AdminOrderService`                    | 관리자 주문 상세의 주문 · 주문 항목 (남의 주문도 조회)    |

- 주문 항목 (`OrderItem`)은 주문 당시 상품명 · 단가를 스냅샷으로 저장하고, 상품은 `Product` FK로 참조합니다. 상품이 soft delete 되어도 주문은 그대로 보입니다.
- 주문 상태 규칙과 전이는 [비즈니스 플로우](../business-flow/README.md#주문-상태-전이)를 참고하세요.

패키지: `order/controller`, `order/service`, `order/scheduler`, `order/entity`, `order/repository`

---

## Payment

![payment](../images/payment.png)

결제 API는 컨트롤러가 `PaymentFacade`를 호출하고, Facade가 `OrderService` · `PaymentService` · `WebhookService` · `PaymentGateway`
(PortOne)를 묶어 처리합니다.
주문 · 관리자 쪽에서는 `PaymentService`로 결제를 생성 · 취소 · 조회합니다.

| 메서드                                            | 호출하는 쪽                       | 설명                                                                      |
|---------------------------------------------------|-----------------------------------|---------------------------------------------------------------------------|
| `confirmPayment` (Facade)                         | `PaymentController`               | 결제 확인: PortOne 재조회로 PAID · 금액 일치 확인 후 주문완료 + 결제 PAID |
| `refund` (Facade)                                 | `PaymentController`               | 환불: 환불 선점 → PortOne 취소 → 주문 환불 · 재고 복구 · 결제 REFUNDED · 환불 이력 |
| `processWebhook` (Facade)                         | `WebhookController`               | 웹훅: 서명 · 중복 확인 후 결제 확인과 같은 방식으로 처리                  |
| `createPayment`                                   | `OrderService`                    | 주문 생성 시 결제 `READY` 생성, PortOne 결제 ID 반환                      |
| `cancelPayment`                                   | `OrderService`                    | 결제 전 주문 취소 · 만료 시 `READY` → `CANCELLED`                         |
| `findOrderDetailedInfo`, `findRefundDetailedInfo` | `AdminOrderService`               | 관리자 주문 상세의 결제 · 환불 정보 (없으면 `null`)                       |
| `getPayment`, `cancelPayment` (`PaymentGateway`)  | `PaymentFacade`, `WebhookService` | PortOne 단건 조회 · 결제 취소 (통신 실패 시 502)                          |

- **결제 확인과 웹훅은 같은 방식**: 둘 다 PortOne에서 결제를 다시 조회해 PAID와 금액을 확인합니다. 클라이언트 요청과 웹훅 본문은 신호로만 쓰고 결과를 믿지 않습니다.
  확인되면 주문 `completeOrderIfPending`(조건부 UPDATE)과 결제 PAID를 한 트랜잭션으로 바꿉니다. 먼저 온 쪽만 1건이 바뀌고, 늦게 온 쪽은 0건이라 결제를 건드리지 않습니다.
  ([ADR-002](../adr/002-payment-confirmation.md), [ADR-003](../adr/003-idempotent-processing.md))
- **웹훅**: `WebhookService`가 서명 검증 → `webhook_id` 중복 확인 → 이벤트 종류 (`Transaction.Paid`, `Transaction.Cancelled`) → 결제 조회 →
  PortOne 재조회 순서로 처리합니다. 서명 실패 · 중복은 저장하지 않고, 처리 대상이 아닌 이벤트나 모르는 결제는 `IGNORED`로 저장한 뒤 200으로 끝냅니다. 처리가 끝나면 `PROCESSED`로 저장합니다.
- **환불 순서**: 주문을 `REFUND_REQUESTED`로 선점(조건부 UPDATE)한 뒤 PortOne 취소를 하고, 성공하면 주문 환불 · 재고 복구 · 결제 REFUNDED · 환불 이력 저장을 한 트랜잭션으로 처리합니다. PortOne 취소가 실패하면 주문을
  원래 상태로 되돌립니다. ([ADR-005](../adr/005-refund-order.md))
- **PortOne 호출은 트랜잭션 밖**: 외부 API를 기다리는 동안 DB 커넥션을 잡지 않도록, Facade에서 `TransactionTemplate`으로 DB 변경 구간만 트랜잭션으로 묶습니다.
  PortOne 클라이언트에는 연결 · 응답 타임아웃이 설정되어 있습니다.
- **의존**: `OrderService` → `PaymentService`, `PaymentFacade` → `OrderService` 한 방향이라 순환 참조가 없습니다. 다른 도메인의 Repository를 직접
  쓰지 않습니다.

패키지: `payment/controller`, `payment/facade`, `payment/service`, `payment/gateway`, `payment/config`, `payment/entity`,
`payment/repository`

---

## Admin

![admin](../images/admin.png)

관리자 API는 컨트롤러가 용도별 서비스를 호출하고, 회원 · 상품 쪽에서는 `AdminService`를 호출해 관리자 여부와 등급을 확인합니다.

| 메서드                            | 호출하는 쪽                                         | 설명                                                              |
|-----------------------------------|-----------------------------------------------------|-------------------------------------------------------------------|
| `createAdmin`, `removeAdmin`      | `AdminController`                                   | 관리자 임명 · 해제. 슈퍼 관리자만, DB에서 SUPER 재확인            |
| `isAdmin`                         | `UserRemoveFacade`, `AdminUserService`              | 관리자 회원은 탈퇴 · 삭제 불가                                    |
| `findAdminLevel`                  | `AuthService`                                       | 로그인 시 관리자 등급을 조회해 JWT에 담음                         |
| `findAdminLevels`                 | `AdminUserService`                                  | 회원 목록의 관리자 등급 (회원 ID 목록으로 한 번에 조회, N+1 방지) |
| `findAdmin`                       | `AdminProductService`                               | 상품 등록 시 등록한 관리자 조회                                   |
| `findUsers`, `removeUser`         | `AdminUserController`                               | 회원 목록(관리자 등급 · 주문 집계 포함), 회원 삭제                |
| `findOrders`, `updateOrderStatus` | `AdminOrderQueryController`, `AdminOrderController` | 주문 목록 검색, 상태를 한 단계씩 변경                             |
| `getOrderDetail`                  | `AdminOrderController`                              | 주문 · 주문자 · 결제 · 환불 정보를 각 도메인 서비스에서 모아 응답 |
| `findDashboard`                   | `AdminDashboardController`                          | 기간 매출 · 환불 합계와 일별 매출                                 |
| `run` (`AdminSeedRunner`)         | 앱 시작 (`ApplicationRunner`)                       | SUPER 관리자가 없으면 설정값으로 생성                             |

- **권한**: `/api/admin/admins/**`는 `ADMIN_SUPER`만, 그 외 `/api/admin/**`는 `ROLE_ADMIN`입니다. 임명 · 해제는 토큰의 권한 대신 DB에서 SUPER인지
  한 번 더 확인하고, 본인 해제는 막습니다. (로그인 이후 해제되거나 등급이 바뀐 SUPER가 남은 토큰을 쓰지 못하게)
- **서비스 분리**: `AdminUserService`, `AdminOrderService`, `AdminDashboardService`는 주문 · 장바구니를 호출하는 서비스라서, 순환 참조를 피하려고
  `AdminService`와 분리했고 컨트롤러에서만 호출합니다.
- **회원 삭제**: 관리자는 먼저 해제해야 하고, 진행 중인 주문이 있으면 삭제할 수 없습니다. 통과하면 장바구니를 비우고 soft delete 합니다.
- **대시보드**: 시작일이 종료일보다 늦거나 기간이 1년을 넘으면 `DASHBOARD_PERIOD_INVALID`입니다. 주문이 없는 날은 0으로 채웁니다.
- **시드**: `AdminSeedRunner`가 앱 시작 때 SUPER 관리자가 없으면 설정값 (`admin.seed.*`)으로 만듭니다. 이미 있으면 건너뛰어 재시작해도 중복되지 않습니다.

패키지: `admin/controller`, `admin/service`, `admin/config`, `admin/entity`, `admin/repository`

---

## Common

![common](../images/common.png)

도메인이 아니라 모든 도메인이 쓰는 횡단 모듈입니다. 요청이 들어와서 응답이 나가는 흐름을 중심으로 정리했습니다.

- **인증 · 권한**: `JwtAuthFilter`가 Bearer 토큰을 검증해 로그인 회원을 `SecurityContext`에 저장하고, `SecurityConfig`가 URL별 권한을 검사합니다. 세션은 쓰지
  않습니다 (STATELESS). 토큰이 무효여도 필터에서 바로 응답하지 않고 표시만 해 두었다가, 인증이 필요한 URL에서 막힐 때 401로 응답합니다.
- **예외 처리 · 응답 형식**: `BusinessException`은 `ErrorCode`의 HTTP 상태 · 코드 · 메시지로 변환되어 `ApiResponse.error`로 응답합니다. 입력값 오류는 400,
  DB 무결성 위반은 409입니다.
- **감사 필드**: `BaseEntity`의 생성 · 수정 · 삭제 필드를 `AuditorAware`가 로그인 회원 ID로 채웁니다. 로그인하지 않은 요청 (회원가입 등)은 `NULL`입니다.
- **이미지 저장소**: `ImageStorage`는 로컬에서는 업로드 없이 고정 URL을 반환하고, 운영 (`prod`)에서는 S3에 업로드한 뒤 CloudFront URL을 반환합니다.
- **그 밖의 공용 코드**: `SchedulingConfig`(`@EnableScheduling`, 주문 만료 스케줄러가 사용), `EscapeUtil`(LIKE 검색어의 `%`, `_`, `\` 이스케이프)

패키지: `common/config`, `common/filter`, `common/security`, `common/exception`, `common/response`, `common/entity`,
`common/storage`, `common/util`
