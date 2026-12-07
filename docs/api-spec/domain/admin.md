# Admin API

관리자 임명 · 회원 관리 · 주문 관리 · 매출 대시보드 API입니다. 상품 관리 API는 [Product](product.md)에 있습니다. 공통 응답 · 인증 · 공통
에러는 [README](../README.md)를 참고하세요.

- 필요한 권한: 관리자 임명 · 해제 (`/api/admin/admins`)는 최고 관리자 (`SUPER`), 나머지는 관리자 (`ADMIN`)
- 관리자 등급 (`AdminLevel`): `SUPER` (최고 관리자), `MANAGER` (일반 관리자)

## API

| Method   | URI                                  | 설명                                      |
|----------|--------------------------------------|-------------------------------------------|
| `POST`   | `/api/admin/admins`                  | [관리자 임명](#관리자-임명)               |
| `DELETE` | `/api/admin/admins/{userId}`         | [관리자 해제](#관리자-해제)               |
| `GET`    | `/api/admin/users`                   | [회원 목록 조회](#회원-목록-조회)         |
| `DELETE` | `/api/admin/users/{userId}`          | [회원 삭제](#회원-삭제)                   |
| `GET`    | `/api/admin/orders`                  | [주문 목록 조회](#주문-목록-조회)         |
| `GET`    | `/api/admin/orders/{orderId}`        | [주문 상세 조회](#주문-상세-조회)         |
| `PATCH`  | `/api/admin/orders/{orderId}/status` | [주문 상태 변경](#주문-상태-변경)         |
| `GET`    | `/api/admin/dashboards`              | [매출 대시보드 조회](#매출-대시보드-조회) |

## 관리자 임명

<table>
<tr>
<td width="1000">

### `POST` /api/admin/admins

회원을 관리자로 임명합니다. 이전에 해제된 관리자는 새 등급으로 다시 임명됩니다.

토큰의 권한은 로그인 시점의 값이라, 요청 시 DB에서 호출한 회원이 현재도 최고 관리자인지 한 번 더 확인합니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                                 |
|-----------------|:----:|--------------------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` (최고 관리자) |
| `Content-Type`  |  ✅  | `application/json`                   |

#### Path Variable

없음

#### Query Parameter

없음

#### Request Body

| 파라미터     | 타입      | 필수 | 설명                                |
|--------------|-----------|:----:|-------------------------------------|
| `userId`     | `integer` |  ✅  | 임명할 회원 ID                      |
| `adminLevel` | `string`  |  ✅  | 관리자 등급<br>• `SUPER`, `MANAGER` |

#### 요청 예시

```bash
curl -X POST http://localhost:8080/api/admin/admins \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"userId": 5, "adminLevel": "MANAGER"}'
```

### Response

#### 성공 (201 Created)

| 필드          | 타입      | 설명        |
|---------------|-----------|-------------|
| `adminId`     | `integer` | 관리자 ID   |
| `userId`      | `integer` | 회원 ID     |
| `adminLevel`  | `string`  | 관리자 등급 |
| `appointedAt` | `string`  | 임명 시각   |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 201,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "adminId": 2,
    "userId": 5,
    "adminLevel": "MANAGER",
    "appointedAt": "2026-12-04T01:00:00Z"
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드        | 설명                                       |
|-----------|------------------|--------------------------------------------|
| `400`     | `INVALID_INPUT`  | `userId` · `adminLevel` 누락, 등급 값 오류 |
| `403`     | `ACCESS_DENIED`  | 최고 관리자가 아닌 경우                    |
| `404`     | `USER_NOT_FOUND` | 없거나 탈퇴한 회원                         |
| `409`     | `ALREADY_ADMIN`  | 이미 관리자인 회원                         |

</td>
</tr>
</table>

---

## 관리자 해제

<table>
<tr>
<td width="1000">

### `DELETE` /api/admin/admins/{userId}

관리자를 해제합니다. 자기 자신은 해제할 수 없습니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                                 |
|-----------------|:----:|--------------------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` (최고 관리자) |

#### Path Variable

| 파라미터 | 타입      | 설명                    |
|----------|-----------|-------------------------|
| `userId` | `integer` | 해제할 관리자의 회원 ID |

#### Query Parameter

없음

#### Request Body

없음

#### 요청 예시

```bash
curl -X DELETE http://localhost:8080/api/admin/admins/5 \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (204 No Content)

본문 없음

#### 실패

| HTTP 상태 | 에러 코드            | 설명                               |
|-----------|----------------------|------------------------------------|
| `403`     | `ACCESS_DENIED`      | 최고 관리자가 아닌 경우            |
| `404`     | `ADMIN_NOT_FOUND`    | 관리자가 아니거나 이미 해제된 회원 |
| `409`     | `CANNOT_REVOKE_SELF` | 자기 자신을 해제하려는 경우        |

</td>
</tr>
</table>

---

## 회원 목록 조회

<table>
<tr>
<td width="1000">

### `GET` /api/admin/users

탈퇴하지 않은 회원 목록을 최근 가입순으로 조회합니다. 관리자 등급과 회원별 주문 수 · 결제 금액이 함께 내려갑니다. 모든 파라미터는 선택입니다.

주문 수 · 결제 금액은 주문완료 ~ 배송완료 주문만 집계합니다. (결제대기 · 취소 · 만료 · 환불완료 제외)

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

없음

#### Query Parameter

| 파라미터  | 타입      | 필수 | 설명                                    |
|-----------|-----------|:----:|-----------------------------------------|
| `keyword` | `string`  |      | 이름 또는 이메일 검색어. 없으면 전체    |
| `page`    | `integer` |      | 페이지 번호. 1 이상, 기본 `1`           |
| `size`    | `integer` |      | 페이지 크기. 1 이상 100 이하, 기본 `20` |

#### Request Body

없음

#### 요청 예시

```bash
curl "http://localhost:8080/api/admin/users?keyword=hong&page=1&size=20" \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

`data`는 [페이지 응답](../README.md#페이지-응답-pageresponse)이며, `content[]`의 필드는 아래와 같습니다.

| 필드              | 타입      | 설명                                                   |
|-------------------|-----------|--------------------------------------------------------|
| `userId`          | `integer` | 회원 ID                                                |
| `name`            | `string`  | 이름                                                   |
| `email`           | `string`  | 이메일                                                 |
| `phone`           | `string`  | 전화번호                                               |
| `adminLevel`      | `string`  | 관리자 등급 (`SUPER`, `MANAGER`). 일반 회원이면 `null` |
| `orderCount`      | `integer` | 결제된 주문 수 (주문이 없으면 `0`)                     |
| `totalPaidAmount` | `integer` | 결제 금액 합계 (주문이 없으면 `0`)                     |
| `createdAt`       | `string`  | 가입 시각                                              |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "content": [
      {
        "userId": 1,
        "name": "홍길동",
        "email": "hong@example.com",
        "phone": "01012345678",
        "adminLevel": null,
        "orderCount": 2,
        "totalPaidAmount": 75000,
        "createdAt": "2026-12-04T00:00:00Z"
      }
    ],
    "currentPage": 1,
    "pageSize": 20,
    "totalPages": 1,
    "totalElements": 1
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드       | 설명                         |
|-----------|-----------------|------------------------------|
| `400`     | `INVALID_INPUT` | `page` < 1, `size` 범위 초과 |

</td>
</tr>
</table>

---

## 회원 삭제

<table>
<tr>
<td width="1000">

### `DELETE` /api/admin/users/{userId}

회원을 삭제 (소프트 삭제)합니다. 장바구니를 먼저 비운 뒤 삭제합니다.

삭제할 수 없는 경우
• 관리자로 임명된 회원 (먼저 관리자에서 해제해야 함)
• 진행 중인 주문 (결제대기 ~ 배송중)이 있는 회원

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

| 파라미터 | 타입      | 설명    |
|----------|-----------|---------|
| `userId` | `integer` | 회원 ID |

#### Query Parameter

없음

#### Request Body

없음

#### 요청 예시

```bash
curl -X DELETE http://localhost:8080/api/admin/users/1 \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (204 No Content)

본문 없음

#### 실패

| HTTP 상태 | 에러 코드                  | 설명                       |
|-----------|----------------------------|----------------------------|
| `404`     | `USER_NOT_FOUND`           | 없거나 이미 탈퇴한 회원    |
| `409`     | `CANNOT_DELETE_ADMIN_USER` | 관리자로 임명된 회원       |
| `409`     | `ORDER_IN_PROGRESS`        | 진행 중인 주문이 있는 회원 |

</td>
</tr>
</table>

---

## 주문 목록 조회

<table>
<tr>
<td width="1000">

### `GET` /api/admin/orders

전체 회원의 주문 목록을 최근 주문순으로 조회합니다. 모든 파라미터는 선택입니다.

각 주문에는 관리자가 바꿀 수 있는 다음 상태 (`nextStatus`)가 함께 내려갑니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

없음

#### Query Parameter

| 파라미터  | 타입      | 필수 | 설명                                                                                                                                                  |
|-----------|-----------|:----:|-------------------------------------------------------------------------------------------------------------------------------------------------------|
| `keyword` | `string`  |      | 주문번호 또는 회원 이메일 검색어. 없으면 전체                                                                                                         |
| `status`  | `string`  |      | 주문 상태 필터 (`PENDING_PAYMENT`, `ORDERED`, `PREPARING`, `READY_TO_SHIP`, `SHIPPING`, `DELIVERED`, `REFUND_REQUESTED`, `REFUNDED`, `EXPIRED`, `CANCELLED`). 없으면 전체 |
| `page`    | `integer` |      | 페이지 번호. 1 이상, 기본 `1`                                                                                                                         |
| `size`    | `integer` |      | 페이지 크기. 1 이상 100 이하, 기본 `20`                                                                                                               |

#### Request Body

없음

#### 요청 예시

```bash
curl "http://localhost:8080/api/admin/orders?status=ORDERED&keyword=hong&page=1&size=20" \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

`data`는 [페이지 응답](../README.md#페이지-응답-pageresponse)이며, `content[]`의 필드는 아래와 같습니다.

| 필드          | 타입      | 설명                                          |
|---------------|-----------|-----------------------------------------------|
| `orderId`     | `integer` | 주문 ID                                       |
| `orderNumber` | `string`  | 주문번호                                      |
| `userEmail`   | `string`  | 주문한 회원의 이메일                          |
| `totalAmount` | `integer` | 총 주문 금액                                  |
| `status`      | `string`  | 주문 상태                                     |
| `nextStatus`  | `string`  | 바꿀 수 있는 다음 상태. 바꿀 수 없으면 `null` |
| `createdAt`   | `string`  | 주문 생성 시각                                |

> `nextStatus`는 `ORDERED` → `PREPARING` → `READY_TO_SHIP` → `SHIPPING` → `DELIVERED` 순서입니다. 그 외 상태는 `null`입니다.

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "content": [
      {
        "orderId": 1,
        "orderNumber": "20261204010000-482193650174",
        "userEmail": "hong@example.com",
        "totalAmount": 45000,
        "status": "ORDERED",
        "nextStatus": "PREPARING",
        "createdAt": "2026-12-04T01:00:00Z"
      }
    ],
    "currentPage": 1,
    "pageSize": 20,
    "totalPages": 1,
    "totalElements": 1
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드       | 설명                                           |
|-----------|-----------------|------------------------------------------------|
| `400`     | `INVALID_INPUT` | `page` < 1, `size` 범위 초과, `status` 값 오류 |

</td>
</tr>
</table>

---

## 주문 상세 조회

<table>
<tr>
<td width="1000">

### `GET` /api/admin/orders/{orderId}

주문 한 건의 주문 · 주문 상품 · 고객 · 결제 · 환불 정보를 한 번에 조회합니다. 탈퇴하거나 삭제된 회원의 주문도 조회할 수 있습니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

| 파라미터  | 타입      | 설명    |
|-----------|-----------|---------|
| `orderId` | `integer` | 주문 ID |

#### Query Parameter

없음

#### Request Body

없음

#### 요청 예시

```bash
curl http://localhost:8080/api/admin/orders/1 \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

| 필드       | 타입     | 설명                            |
|------------|----------|---------------------------------|
| `order`    | `object` | 주문 + 주문 상품                |
| `customer` | `object` | 주문한 고객                     |
| `payment`  | `object` | 결제. 결제 정보가 없으면 `null` |
| `refund`   | `object` | 환불. 환불 전에는 `null`        |

##### `order`

| 필드              | 타입      | 설명                         |
|-------------------|-----------|------------------------------|
| `userId`          | `integer` | 주문한 회원 ID               |
| `orderId`         | `integer` | 주문 ID                      |
| `orderNumber`     | `string`  | 주문번호                     |
| `totalAmount`     | `integer` | 총 주문 금액                 |
| `status`          | `string`  | 주문 상태                    |
| `shippingAddress` | `string`  | 배송지                       |
| `createdAt`       | `string`  | 주문 생성 시각               |
| `items`           | `array`   | 주문 상품 (상품 ID 오름차순) |

##### `order.items[]`

| 필드          | 타입      | 설명                        |
|---------------|-----------|-----------------------------|
| `orderItemId` | `integer` | 주문 상품 ID                |
| `productId`   | `integer` | 상품 ID                     |
| `productName` | `string`  | 주문 당시 상품명            |
| `price`       | `integer` | 주문 당시 단가              |
| `quantity`    | `integer` | 수량                        |
| `subtotal`    | `integer` | 소계 (`price` × `quantity`) |

##### `customer`

| 필드     | 타입      | 설명     |
|----------|-----------|----------|
| `userId` | `integer` | 회원 ID  |
| `name`   | `string`  | 이름     |
| `email`  | `string`  | 이메일   |
| `phone`  | `string`  | 전화번호 |

##### `payment`

| 필드               | 타입      | 설명                                                           |
|--------------------|-----------|----------------------------------------------------------------|
| `paymentId`        | `integer` | 결제 ID                                                        |
| `portonePaymentId` | `string`  | PortOne 결제 ID                                                |
| `status`           | `string`  | 결제 상태 (`READY`, `PAID`, `FAILED`, `CANCELLED`, `REFUNDED`) |
| `amount`           | `integer` | 결제 금액                                                      |
| `approvedAt`       | `string`  | 결제 승인 시각. 승인 전에는 `null`                             |

##### `refund`

| 필드         | 타입      | 설명      |
|--------------|-----------|-----------|
| `refundId`   | `integer` | 환불 ID   |
| `amount`     | `integer` | 환불 금액 |
| `reason`     | `string`  | 환불 사유 |
| `refundedAt` | `string`  | 환불 시각 |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "order": {
      "userId": 7,
      "orderId": 1,
      "orderNumber": "20261204010000-482193650174",
      "totalAmount": 45000,
      "status": "ORDERED",
      "shippingAddress": "서울시 강남구 테헤란로 1",
      "createdAt": "2026-12-04T01:00:00Z",
      "items": [
        {
          "orderItemId": 1,
          "productId": 3,
          "productName": "무선 마우스",
          "price": 15000,
          "quantity": 1,
          "subtotal": 15000
        },
        {
          "orderItemId": 2,
          "productId": 5,
          "productName": "기계식 키보드",
          "price": 30000,
          "quantity": 1,
          "subtotal": 30000
        }
      ]
    },
    "customer": {
      "userId": 7,
      "name": "홍길동",
      "email": "hong@example.com",
      "phone": "010-1234-5678"
    },
    "payment": {
      "paymentId": 1,
      "portonePaymentId": "20261204010000-482193650174",
      "status": "PAID",
      "amount": 45000,
      "approvedAt": "2026-12-04T01:01:30Z"
    },
    "refund": null
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드         | 설명                    |
|-----------|-------------------|-------------------------|
| `404`     | `ORDER_NOT_FOUND` | 없는 주문               |
| `404`     | `USER_NOT_FOUND`  | 주문한 회원이 없는 경우 |

</td>
</tr>
</table>

---

## 주문 상태 변경

<table>
<tr>
<td width="1000">

### `PATCH` /api/admin/orders/{orderId}/status

주문 상태를 다음 단계로 한 단계씩 변경합니다. 요청 본문 없이 호출하며, 다음 상태는 서버가 정합니다.

`ORDERED` → `PREPARING` → `READY_TO_SHIP` → `SHIPPING` → `DELIVERED`

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

| 파라미터  | 타입      | 설명    |
|-----------|-----------|---------|
| `orderId` | `integer` | 주문 ID |

#### Query Parameter

없음

#### Request Body

없음

#### 요청 예시

```bash
curl -X PATCH http://localhost:8080/api/admin/orders/1/status \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

| 필드      | 타입      | 설명             |
|-----------|-----------|------------------|
| `orderId` | `integer` | 주문 ID          |
| `status`  | `string`  | 변경된 주문 상태 |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "orderId": 1,
    "status": "PREPARING"
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드                    | 설명                                                                                       |
|-----------|------------------------------|--------------------------------------------------------------------------------------------|
| `404`     | `ORDER_NOT_FOUND`            | 없는 주문                                                                                  |
| `409`     | `ORDER_STATUS_NOT_UPDATABLE` | 다음 단계가 없는 상태 (`PENDING_PAYMENT`, `DELIVERED`, `REFUND_REQUESTED`, `REFUNDED`, `EXPIRED`, `CANCELLED`) |
| `409`     | `ORDER_STATUS_CHANGED`       | 조회 후 변경 전에 다른 처리 (예: 고객 환불)로 주문 상태가 바뀐 경우                        |

</td>
</tr>
</table>

---

## 매출 대시보드 조회

<table>
<tr>
<td width="1000">

### `GET` /api/admin/dashboards

기간별 매출 합계와 일별 매출을 조회합니다. 시작일 · 종료일을 모두 포함합니다.

• 매출 = 결제 금액 − 환불 금액
• 결제는 결제일, 환불은 환불일 기준으로 집계합니다. (결제 후 환불된 주문은 결제한 날에 +, 환불한 날에 −)
• `daily`에는 조회 기간의 모든 날짜가 포함되며, 주문이 없는 날은 `0`입니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

없음

#### Query Parameter

| 파라미터 | 타입     | 필수 | 설명                                                                     |
|----------|----------|:----:|--------------------------------------------------------------------------|
| `from`   | `string` |  ✅  | 조회 시작일 (포함). `yyyy-MM-dd`                                         |
| `to`     | `string` |  ✅  | 조회 종료일 (포함). `yyyy-MM-dd`<br>• 시작일 이후, 시작일로부터 1년 이내 |

#### Request Body

없음

#### 요청 예시

```bash
curl "http://localhost:8080/api/admin/dashboards?from=2026-11-01&to=2026-11-30" \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

| 필드           | 타입      | 설명                      |
|----------------|-----------|---------------------------|
| `from`         | `string`  | 조회 시작일               |
| `to`           | `string`  | 조회 종료일               |
| `salesAmount`  | `integer` | 기간 매출 (결제 − 환불)   |
| `paidAmount`   | `integer` | 기간 내 결제 금액 합계    |
| `refundAmount` | `integer` | 기간 내 환불 금액 합계    |
| `orderCount`   | `integer` | 기간 내 결제된 주문 수    |
| `refundCount`  | `integer` | 기간 내 환불된 주문 수    |
| `daily`        | `array`   | 일별 매출 (날짜 오름차순) |

##### `daily[]`

| 필드          | 타입      | 설명                    |
|---------------|-----------|-------------------------|
| `date`        | `string`  | 날짜 (`yyyy-MM-dd`)     |
| `salesAmount` | `integer` | 당일 매출 (결제 − 환불) |
| `orderCount`  | `integer` | 당일 결제된 주문 수     |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "from": "2026-11-01",
    "to": "2026-11-03",
    "salesAmount": 45000,
    "paidAmount": 75000,
    "refundAmount": 30000,
    "orderCount": 2,
    "refundCount": 1,
    "daily": [
      {
        "date": "2026-11-01",
        "salesAmount": 75000,
        "orderCount": 2
      },
      {
        "date": "2026-11-02",
        "salesAmount": -30000,
        "orderCount": 0
      },
      {
        "date": "2026-11-03",
        "salesAmount": 0,
        "orderCount": 0
      }
    ]
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드                  | 설명                                                      |
|-----------|----------------------------|-----------------------------------------------------------|
| `400`     | `INVALID_INPUT`            | `from` · `to` 누락, 날짜 형식 오류                        |
| `400`     | `DASHBOARD_PERIOD_INVALID` | 시작일이 종료일보다 늦거나, 조회 기간이 1년을 초과한 경우 |

</td>
</tr>
</table>

---
