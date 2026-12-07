# API 명세

## 목차

1. [문서](#문서)
2. [API 전체 요약](#api-전체-요약)
3. [공통 응답](#공통-응답)
    - [성공](#성공)
    - [실패](#실패)
    - [페이지 응답](#페이지-응답-pageresponse)
4. [인증](#인증)
5. [공통 에러](#공통-에러)
6. [에러 코드 전체](#에러-코드-전체)

---

## 문서

| 문서                         | 설명                                  |
|------------------------------|---------------------------------------|
| [공통](#공통-응답)           | 공통 응답 형식 · 인증 · 에러          |
| [User](domain/user.md)       | 회원가입 · 로그인 · 내 정보 API       |
| [Product](domain/product.md) | 고객 상품 조회 · 관리자 상품 관리 API |
| [Cart](domain/cart.md)       | 고객 장바구니 API                     |
| [Order](domain/order.md)     | 고객 주문 API                         |
| [Payment](domain/payment.md) | 고객 결제 · 환불 · 웹훅 API                 |
| [Admin](domain/admin.md)     | 관리자 · 회원 · 주문 · 매출 관리 API  |

## API 전체 요약

| Method   | URI                                                 | 설명                                                             |
|----------|-----------------------------------------------------|------------------------------------------------------------------|
| `POST`   | `/api/auth/signup`                                  | [회원가입](domain/user.md#회원가입)                              |
| `POST`   | `/api/auth/login`                                   | [로그인](domain/user.md#로그인)                                  |
| `GET`    | `/api/users/me`                                     | [내 정보 조회](domain/user.md#내-정보-조회)                      |
| `PATCH`  | `/api/users/me`                                     | [내 정보 변경](domain/user.md#내-정보-변경)                      |
| `DELETE` | `/api/users/me`                                     | [회원 탈퇴](domain/user.md#회원-탈퇴)                            |
| `GET`    | `/api/customer/products`                            | [고객 상품 목록 조회](domain/product.md#고객-상품-목록-조회)     |
| `GET`    | `/api/customer/products/{productId}`                | [고객 상품 상세 조회](domain/product.md#고객-상품-상세-조회)     |
| `GET`    | `/api/customer/carts/me`                            | [내 장바구니 조회](domain/cart.md#내-장바구니-조회)              |
| `POST`   | `/api/customer/carts/me/items`                      | [장바구니 담기](domain/cart.md#장바구니-담기)                    |
| `PATCH`  | `/api/customer/carts/me/items/{cartItemId}`         | [장바구니 수량 변경](domain/cart.md#장바구니-수량-변경)          |
| `DELETE` | `/api/customer/carts/me/items/{cartItemId}`         | [장바구니 항목 삭제](domain/cart.md#장바구니-항목-삭제)          |
| `POST`   | `/api/customer/orders`                              | [주문 생성](domain/order.md#주문-생성)                           |
| `GET`    | `/api/customer/orders/{orderId}`                    | [주문 상세 조회](domain/order.md#주문-상세-조회)                 |
| `GET`    | `/api/customer/orders`                              | [주문 목록 조회](domain/order.md#주문-목록-조회)                 |
| `PATCH`  | `/api/customer/orders/{orderId}/shipping-addresses` | [배송지 변경](domain/order.md#배송지-변경)                       |
| `POST`   | `/api/customer/orders/{orderId}/cancel`             | [주문 취소](domain/order.md#주문-취소)                           |
| `POST`   | `/api/customer/payments/confirm`                    | [결제 완료 확인](domain/payment.md#결제-완료-확인)               |
| `POST`   | `/api/customer/payments/refunds`                    | [환불](domain/payment.md#환불)                                   |
| `POST`   | `/api/payment/webhooks`                             | [웹훅 수신](domain/payment.md#웹훅-수신)                         |
| `POST`   | `/api/admin/products`                               | [상품 등록](domain/product.md#상품-등록)                         |
| `GET`    | `/api/admin/products`                               | [관리자 상품 목록 조회](domain/product.md#관리자-상품-목록-조회) |
| `PATCH`  | `/api/admin/products/{productId}`                   | [상품 정보 수정](domain/product.md#상품-정보-수정)               |
| `PATCH`  | `/api/admin/products/{productId}/stocks`            | [상품 재고 변경](domain/product.md#상품-재고-변경)               |
| `PATCH`  | `/api/admin/products/{productId}/statuses`          | [상품 상태 변경](domain/product.md#상품-상태-변경)               |
| `DELETE` | `/api/admin/products/{productId}`                   | [상품 삭제](domain/product.md#상품-삭제)                         |
| `POST`   | `/api/admin/admins`                                 | [관리자 임명](domain/admin.md#관리자-임명)                       |
| `DELETE` | `/api/admin/admins/{userId}`                        | [관리자 해제](domain/admin.md#관리자-해제)                       |
| `GET`    | `/api/admin/users`                                  | [회원 목록 조회](domain/admin.md#회원-목록-조회)                 |
| `DELETE` | `/api/admin/users/{userId}`                         | [회원 삭제](domain/admin.md#회원-삭제)                           |
| `GET`    | `/api/admin/orders`                                 | [주문 목록 조회](domain/admin.md#주문-목록-조회)                 |
| `GET`    | `/api/admin/orders/{orderId}`                       | [주문 상세 조회](domain/admin.md#주문-상세-조회)                 |
| `PATCH`  | `/api/admin/orders/{orderId}/status`                | [주문 상태 변경](domain/admin.md#주문-상태-변경)                 |
| `GET`    | `/api/admin/dashboards`                             | [매출 대시보드 조회](domain/admin.md#매출-대시보드-조회)         |

---

## 공통 응답

모든 API는 `ApiResponse` 형식으로 응답합니다. (본문이 없는 `204 No Content` 제외)

응답의 모든 시각 (`timestamp`, `createdAt`, `paidAt` 등)은 UTC 기준이며 끝에 `Z`가 붙습니다. (예: `2026-12-04T01:00:00Z` = 한국 시간 10:00) 날짜만 받는 값 (`from`, `to`, `date`)은 한국 날짜 기준입니다.

### 성공

| 필드        | 타입      | 설명                                                                     |
|-------------|-----------|--------------------------------------------------------------------------|
| `code`      | `string`  | 항상 `SUCCESS`                                                           |
| `status`    | `integer` | HTTP 상태 코드                                                           |
| `timestamp` | `string`  | 응답 시각 (UTC, `yyyy-MM-ddTHH:mm:ssZ`)                                  |
| `data`      | `object`  | 실제 응답 데이터. 각 API 명세의 Response 필드는 이 `data` 안의 값입니다. |

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {}
}
```

### 실패

| 필드               | 타입      | 설명                                                                   |
|--------------------|-----------|------------------------------------------------------------------------|
| `code`             | `string`  | 에러 코드 이름 (예: `ORDER_NOT_FOUND`)                                 |
| `message`          | `string`  | 에러 메시지                                                            |
| `status`           | `integer` | HTTP 상태 코드                                                         |
| `timestamp`        | `string`  | 응답 시각                                                              |
| `validationErrors` | `array`   | 입력값 검증 실패(`INVALID_INPUT`)일 때만 포함. `{field, message}` 목록 |

```json
{
  "code": "INVALID_INPUT",
  "message": "입력값이 올바르지 않습니다.",
  "status": 400,
  "timestamp": "2026-12-04T01:00:00Z",
  "validationErrors": [
    {
      "field": "shippingAddress",
      "message": "배송지를 입력해주세요."
    }
  ]
}
```

### 페이지 응답 (`PageResponse`)

목록 API의 `data`는 아래 형식입니다. 페이지 번호는 **1부터** 시작합니다.

| 필드            | 타입      | 설명             |
|-----------------|-----------|------------------|
| `content`       | `array`   | 현재 페이지 목록 |
| `currentPage`   | `integer` | 현재 페이지      |
| `pageSize`      | `integer` | 페이지 크기      |
| `totalPages`    | `integer` | 전체 페이지 수   |
| `totalElements` | `integer` | 전체 개수        |

---

## 인증

로그인 (`POST /api/auth/login`)으로 받은 토큰을 헤더에 담아 보냅니다.

```
Authorization: Bearer {accessToken}
```

| URL                                      | 필요한 권한                             |
|------------------------------------------|-----------------------------------------|
| `/api/auth/signup`, `/api/auth/login`    | 없음                                    |
| `GET /api/customer/products/**`          | 없음                                    |
| `/api/customer/carts·orders·payments/**` | 일반 회원 (`USER`). 관리자 토큰은 `403` |
| `/api/admin/admins/**`                   | 최고 관리자 (`SUPER`)                   |
| `/api/admin/**`                          | 관리자 (`ADMIN`)                        |
| `POST /api/payment/webhooks`             | 없음 (PortOne 서명으로 검증)            |
| 그 외 (`/api/users/me` 등)               | 로그인한 모든 회원                      |

### 인증 · 권한 에러 (모든 인증 필요 API 공통)

| HTTP 상태 | 에러 코드           | 설명                            |
|-----------|---------------------|---------------------------------|
| `401`     | `USER_UNAUTHORIZED` | 토큰이 없는 경우                |
| `401`     | `INVALID_TOKEN`     | 토큰이 만료되었거나 위조된 경우 |
| `403`     | `ACCESS_DENIED`     | 권한이 부족한 경우              |

---

## 공통 에러

모든 API에서 발생할 수 있습니다. 각 API 명세에는 공통 에러를 반복하지 않고, 해당 API 고유의 에러만 적습니다.

| HTTP 상태 | 에러 코드                  | 설명                                                                                             |
|-----------|----------------------------|--------------------------------------------------------------------------------------------------|
| `400`     | `INVALID_INPUT`            | 입력값 검증 실패. `validationErrors`에 필드별 메시지를 담습니다.                                 |
| `400`     | `REQUEST_FORMAT_INVALID`   | JSON 문법 오류, 경로 변수 · 파라미터 타입 불일치, 필수 파라미터 누락, 지원하지 않는 Content-Type |
| `404`     | `REQUEST_URL_INVALID`      | 존재하지 않는 URL                                                                                |
| `405`     | `METHOD_NOT_ALLOWED`       | 지원하지 않는 HTTP 메서드                                                                        |
| `409`     | `DATA_INTEGRITY_VIOLATION` | DB 무결성 위반                                                                                   |
| `500`     | `INTERNAL_ERROR`           | 서버 내부 오류                                                                                   |

> enum · 숫자 · 날짜 타입이 맞지 않는 요청 본문/쿼리 값은 `INVALID_INPUT`의 `validationErrors`로 내려가며, 허용 값 목록이나 형식 (`yyyy-MM-dd`)을 안내합니다.

---

## 에러 코드 전체

| 도메인   | 에러 코드                      | HTTP  | 메시지                                                                                             |
|----------|--------------------------------|-------|----------------------------------------------------------------------------------------------------|
| 공통     | `REQUEST_FORMAT_INVALID`       | `400` | 잘못된 요청 형식입니다.                                                                            |
| 공통     | `INVALID_INPUT`                | `400` | 입력값이 올바르지 않습니다.                                                                        |
| 공통     | `INTERNAL_ERROR`               | `500` | 서버 내부 오류가 발생했습니다.                                                                     |
| 공통     | `REQUEST_URL_INVALID`          | `404` | URL 경로가 잘못되었습니다.                                                                         |
| 공통     | `METHOD_NOT_ALLOWED`           | `405` | 지원하지 않는 HTTP 메서드입니다.                                                                   |
| 공통     | `DATA_INTEGRITY_VIOLATION`     | `409` | 데이터 무결성 위반이 발생했습니다.                                                                 |
| 인증     | `USER_UNAUTHORIZED`            | `401` | 인증이 필요합니다.                                                                                 |
| 인증     | `INVALID_TOKEN`                | `401` | 유효하지 않은 토큰입니다.                                                                          |
| 인증     | `ACCESS_DENIED`                | `403` | 접근 권한이 없습니다.                                                                              |
| 인증     | `INVALID_CREDENTIALS`          | `401` | 이메일 또는 비밀번호가 올바르지 않습니다.                                                          |
| 회원     | `DUPLICATE_EMAIL`              | `409` | 이미 가입한 이메일입니다.                                                                          |
| 회원     | `USER_NOT_FOUND`               | `404` | 회원을 찾을 수 없습니다.                                                                           |
| 회원     | `INVALID_PASSWORD`             | `400` | 비밀번호가 일치하지 않습니다.                                                                      |
| 상품     | `PRODUCT_NOT_FOUND`            | `404` | 상품을 찾을 수 없습니다.                                                                           |
| 상품     | `OUT_OF_STOCK`                 | `409` | 재고가 부족하거나 주문할 수 없는 상품입니다.                                                       |
| 상품     | `INVALID_PRODUCT_PRICE`        | `400` | 상품 가격은 0원 이상이어야 합니다.                                                                 |
| 상품     | `INVALID_PRODUCT_STOCK`        | `400` | 재고는 0개 이상이어야 합니다.                                                                      |
| 상품     | `STOCK_NOT_ALLOWED`            | `400` | 재고는 재고 변경 API를 통해 수정해야 합니다.                                                       |
| 장바구니 | `CART_ITEM_NOT_FOUND`          | `404` | 장바구니 항목을 찾을 수 없습니다.                                                                  |
| 주문     | `ORDER_AMOUNT_INVALID`         | `400` | 결제 금액이 0원인 주문은 생성할 수 없습니다.                                                       |
| 주문     | `ORDER_NOT_FOUND`              | `404` | 주문을 찾을 수 없습니다.                                                                           |
| 주문     | `ORDER_PERIOD_INVALID`         | `400` | 조회 기간이 올바르지 않습니다.                                                                     |
| 주문     | `ORDER_ADDRESS_NOT_EDITABLE`   | `409` | 배송 준비가 시작된 주문은 배송지를 변경할 수 없습니다.                                             |
| 주문     | `ORDER_NOT_CANCELLABLE`        | `409` | 결제대기 상태의 주문만 취소할 수 있습니다.                                                         |
| 주문     | `ORDER_STATUS_NOT_UPDATABLE`   | `409` | 다음 단계로 변경할 수 없는 주문 상태입니다.                                                        |
| 주문     | `ORDER_STATUS_CHANGED`         | `409` | 다른 처리로 주문 상태가 바뀌었습니다. 새로고침 후 다시 확인해 주세요.                              |
| 결제     | `PAYMENT_NOT_FOUND`            | `404` | 결제 정보를 찾을 수 없습니다.                                                                      |
| 결제     | `PAYMENT_NOT_PAID`             | `400` | 결제가 완료되지 않았습니다.                                                                        |
| 결제     | `AMOUNT_MISMATCH`              | `400` | 결제 금액이 일치하지 않습니다.                                                                     |
| 결제     | `NOT_REFUNDABLE`               | `409` | 환불할 수 없는 주문입니다.                                                                         |
| 결제     | `PAYMENT_CANCEL_FAILED`        | `502` | 결제 취소에 실패했습니다. 잠시 후 다시 시도해 주세요.                                              |
| 결제     | `PAYMENT_STATUS_NOT_UPDATABLE` | `409` | 변경할 수 없는 결제 상태입니다.                                                                    |
| 결제     | `PAYMENT_GATEWAY_ERROR`        | `502` | 결제 서버와 통신에 실패했습니다. 잠시 후 다시 시도해 주세요.                                       |
| 관리자   | `ALREADY_ADMIN`                | `409` | 이미 관리자인 회원입니다.                                                                          |
| 관리자   | `ADMIN_NOT_FOUND`              | `404` | 관리자가 아니거나 이미 해제된 회원입니다.                                                          |
| 관리자   | `CANNOT_REVOKE_SELF`           | `409` | 자기 자신은 관리자에서 해제할 수 없습니다.                                                         |
| 관리자   | `CANNOT_DELETE_ADMIN_USER`     | `409` | 관리자로 임명된 회원은 삭제할 수 없습니다. 먼저 관리자에서 해제해 주세요.                          |
| 관리자   | `ORDER_IN_PROGRESS`            | `409` | 진행 중인 주문이 있는 회원입니다.                                                                  |
| 관리자   | `DASHBOARD_PERIOD_INVALID`     | `400` | 조회 기간이 올바르지 않습니다. (시작일은 종료일보다 늦을 수 없고, 최대 1년까지 조회할 수 있습니다) |
| 이미지   | `IMAGE_UPLOAD_FAILED`          | `502` | 이미지 업로드에 실패했습니다. 잠시 후 다시 시도해 주세요.                                          |
| 이미지   | `IMAGE_TOO_LARGE`              | `413` | 이미지는 10MB 이하만 업로드할 수 있습니다.                                                         |
