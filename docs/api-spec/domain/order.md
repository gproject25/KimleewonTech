# Order API

고객 주문 API입니다. 공통 응답 · 인증 · 공통 에러는 [README](../README.md)를 참고하세요.

- 모든 API는 일반 회원 (`USER`) 토큰이 필요합니다. (관리자 토큰은 `403`)
- 다른 회원의 주문에 접근하면 존재 여부를 숨기기 위해 `404 ORDER_NOT_FOUND`를 반환합니다.

## API

| Method  | URI                                                 | 설명                              |
|---------|-----------------------------------------------------|-----------------------------------|
| `POST`  | `/api/customer/orders`                              | [주문 생성](#주문-생성)           |
| `GET`   | `/api/customer/orders/{orderId}`                    | [주문 상세 조회](#주문-상세-조회) |
| `GET`   | `/api/customer/orders`                              | [주문 목록 조회](#주문-목록-조회) |
| `PATCH` | `/api/customer/orders/{orderId}/shipping-addresses` | [배송지 변경](#배송지-변경)       |
| `POST`  | `/api/customer/orders/{orderId}/cancel`             | [주문 취소](#주문-취소)           |

## 주문 생성

<table>
<tr>
<td width="1000">

### `POST` /api/customer/orders

장바구니 항목으로 주문을 생성합니다. 주문은 `PENDING_PAYMENT` 상태로 만들어지며, 응답의 `portonePaymentId`로 결제창을 연 뒤 결제 완료 확인 API
(`POST /api/customer/payments/confirm`)를 호출합니다.

처리 중 아래 작업이 한 트랜잭션으로 일어나며, 하나라도 실패하면 전체 롤백됩니다.
• 주문한 장바구니 항목 삭제
• 상품 재고 차감 (재고가 0이 되면 품절 처리)
• 주문 · 주문 상품 저장 (상품명 · 단가는 주문 당시 값으로 저장)

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |
| `Content-Type`  |  ✅  | `application/json`     |

#### Path Variable

없음

#### Query Parameter

없음

#### Request Body

| 파라미터          | 타입             | 필수 | 설명                                                                                  |
|-------------------|------------------|:----:|---------------------------------------------------------------------------------------|
| `cartItemIds`     | `array<integer>` |  ✅  | 주문할 장바구니 항목 ID<br>• 1개 이상 100개 이하<br>• `null` 요소 불가<br>• 중복 불가 |
| `shippingAddress` | `string`         |  ✅  | 배송지<br>• `null`, 빈 문자열, 공백만 있는 값 불가<br>• 최대 255자                    |

#### 요청 예시

```bash
curl -X POST http://localhost:8080/api/customer/orders \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"cartItemIds": [1, 2], "shippingAddress": "서울시 강남구 테헤란로 1"}'
```

### Response

#### 성공 (201 Created)

| 필드               | 타입      | 설명                                         |
|--------------------|-----------|----------------------------------------------|
| `orderId`          | `integer` | 주문 ID                                      |
| `orderNumber`      | `string`  | 주문번호 (예: `20261204010000-482193650174`) |
| `totalAmount`      | `integer` | 총 주문 금액                                 |
| `status`           | `string`  | 주문 상태. 항상 `PENDING_PAYMENT`            |
| `portonePaymentId` | `string`  | PortOne 결제창에 넘길 결제 ID                |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 201,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "orderId": 1,
    "orderNumber": "20261204010000-482193650174",
    "totalAmount": 45000,
    "status": "PENDING_PAYMENT",
    "portonePaymentId": "payment-..."
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드              | 설명                                                                                        |
|-----------|------------------------|---------------------------------------------------------------------------------------------|
| `400`     | `INVALID_INPUT`        | 입력값 검증 실패 (항목 없음 · 100개 초과 · 중복 · 배송지 누락/255자 초과)                   |
| `400`     | `ORDER_AMOUNT_INVALID` | 총 결제 금액이 0원 이하                                                                     |
| `404`     | `CART_ITEM_NOT_FOUND`  | 없는 항목이거나 다른 회원의 장바구니 항목이 섞인 경우, 같은 주문이 동시에 두 번 들어온 경우 |
| `404`     | `PRODUCT_NOT_FOUND`    | 없거나 삭제된 상품                                                                          |
| `404`     | `USER_NOT_FOUND`       | 탈퇴한 회원                                                                                 |
| `409`     | `OUT_OF_STOCK`         | 재고가 부족하거나 판매 중이 아닌 상품                                                       |

</td>
</tr>
</table>

---

## 주문 상세 조회

<table>
<tr>
<td width="1000">

### `GET` /api/customer/orders/{orderId}

내 주문 한 건의 상세 정보를 조회합니다. `refundable` · `cancellable` · `addressEditable`로 화면의 버튼 노출 여부를 판단할 수 있습니다.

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
curl http://localhost:8080/api/customer/orders/1 \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

| 필드              | 타입      | 설명                                                              |
|-------------------|-----------|-------------------------------------------------------------------|
| `orderId`         | `integer` | 주문 ID                                                           |
| `orderNumber`     | `string`  | 주문번호                                                          |
| `status`          | `string`  | 주문 상태                                                         |
| `totalAmount`     | `integer` | 총 주문 금액                                                      |
| `shippingAddress` | `string`  | 배송지                                                            |
| `orderItems`      | `array`   | 주문 상품 목록 (상품 ID 오름차순)                                 |
| `refundable`      | `boolean` | 환불 가능 여부 (`ORDERED`, `PREPARING`)                           |
| `cancellable`     | `boolean` | 취소 가능 여부 (`PENDING_PAYMENT`)                                |
| `addressEditable` | `boolean` | 배송지 변경 가능 여부 (`PENDING_PAYMENT`, `ORDERED`, `PREPARING`) |
| `createdAt`       | `string`  | 주문 생성 시각                                                    |
| `paidAt`          | `string`  | 결제 시각. 결제 전에는 `null`                                     |
| `refundedAt`      | `string`  | 환불 시각. 환불 전에는 `null`                                     |
| `cancelledAt`     | `string`  | 취소 시각. 취소 전에는 `null`                                     |

##### `orderItems[]`

| 필드          | 타입      | 설명                                                          |
|---------------|-----------|---------------------------------------------------------------|
| `productId`   | `integer` | 상품 ID                                                       |
| `productName` | `string`  | 주문 당시 상품명                                              |
| `quantity`    | `integer` | 수량                                                          |
| `unitPrice`   | `integer` | 주문 당시 단가                                                |
| `imageUrl`    | `string`  | 상품의 현재 이미지 URL (주문 당시 이미지 아님). 없으면 `null` |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "orderId": 1,
    "orderNumber": "20261204010000-482193650174",
    "status": "ORDERED",
    "totalAmount": 45000,
    "shippingAddress": "서울시 강남구 테헤란로 1",
    "orderItems": [
      {
        "productId": 3,
        "productName": "무선 마우스",
        "quantity": 1,
        "unitPrice": 15000,
        "imageUrl": "https://cdn.example.com/products/mouse.png"
      },
      {
        "productId": 5,
        "productName": "기계식 키보드",
        "quantity": 1,
        "unitPrice": 30000,
        "imageUrl": "https://cdn.example.com/products/keyboard.png"
      }
    ],
    "refundable": true,
    "cancellable": false,
    "addressEditable": true,
    "createdAt": "2026-12-04T01:00:00Z",
    "paidAt": "2026-12-04T01:01:30Z",
    "refundedAt": null,
    "cancelledAt": null
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드         | 설명                    |
|-----------|-------------------|-------------------------|
| `404`     | `ORDER_NOT_FOUND` | 없거나 다른 회원의 주문 |

</td>
</tr>
</table>

---

## 주문 목록 조회

<table>
<tr>
<td width="1000">

### `GET` /api/customer/orders

내 주문 목록을 페이지 단위로 조회합니다. 모든 파라미터는 선택이며, 보내지 않으면 기본값이 적용됩니다.

상품명은 주문 당시 값으로 검색하므로, 판매 중단 · 삭제된 상품의 주문도 조회됩니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

없음

#### Query Parameter

| 파라미터    | 타입      | 필수 | 설명                                                                                                                                                                     |
|-------------|-----------|:----:|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `keyword`   | `string`  |      | 상품명 검색어. 최대 50자. 없으면 전체                                                                                                                                    |
| `status`    | `string`  |      | 주문 상태 필터. 없으면 전체                                                                                                                                              |
| `period`    | `string`  |      | 조회 기간. `ONE_MONTH`, `THREE_MONTHS`(기본), `SIX_MONTHS`, `ONE_YEAR`, `TWO_YEARS`, `THREE_YEARS`, `FOUR_YEARS`, `FIVE_YEARS`. `startDate` · `endDate`와 함께 사용 불가 |
| `startDate` | `string`  |      | 직접 지정 기간의 시작일 (포함). `yyyy-MM-dd`. `endDate`와 함께 보내야 하며 5년 이내여야 함                                                                               |
| `endDate`   | `string`  |      | 직접 지정 기간의 종료일 (포함). `yyyy-MM-dd`. `startDate`보다 빠를 수 없음                                                                                               |
| `sort`      | `string`  |      | `LATEST`(기본, 최신순), `OLDEST`(오래된 순)                                                                                                                              |
| `page`      | `integer` |      | 페이지 번호. 1 이상, 기본 `1`                                                                                                                                            |
| `size`      | `integer` |      | 페이지 크기. 1 이상 10 이하, 기본 `10`                                                                                                                                   |

> 기간을 아무것도 보내지 않으면 최근 3개월을 조회합니다.

#### Request Body

없음

#### 요청 예시

```bash
curl "http://localhost:8080/api/customer/orders?keyword=키보드&status=DELIVERED&period=ONE_YEAR&sort=OLDEST&page=1&size=10" \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

`data`는 [페이지 응답](../README.md#페이지-응답-pageresponse)이며, `content[]`의 필드는 아래와 같습니다.

| 필드          | 타입      | 설명                                                                        |
|---------------|-----------|-----------------------------------------------------------------------------|
| `orderId`     | `integer` | 주문 ID                                                                     |
| `orderNumber` | `string`  | 주문번호                                                                    |
| `status`      | `string`  | 주문 상태                                                                   |
| `totalAmount` | `integer` | 총 주문 금액                                                                |
| `orderItems`  | `array`   | 주문 상품 전체 (상품 ID 오름차순). 필드는 상세 조회의 `orderItems[]`와 동일 |
| `createdAt`   | `string`  | 주문 생성 시각                                                              |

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
        "status": "DELIVERED",
        "totalAmount": 30000,
        "orderItems": [
          {
            "productId": 5,
            "productName": "기계식 키보드",
            "quantity": 1,
            "unitPrice": 30000,
            "imageUrl": "https://cdn.example.com/products/keyboard.png"
          }
        ],
        "createdAt": "2026-12-04T01:00:00Z"
      }
    ],
    "currentPage": 1,
    "pageSize": 10,
    "totalPages": 1,
    "totalElements": 1
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드              | 설명                                                                                                                                   |
|-----------|------------------------|----------------------------------------------------------------------------------------------------------------------------------------|
| `400`     | `INVALID_INPUT`        | 입력값 검증 실패 (`keyword` 50자 초과, `page` < 1, `size` 범위 초과, enum · 날짜 형식 오류)                                            |
| `400`     | `ORDER_PERIOD_INVALID` | `period`와 `startDate`/`endDate`를 같이 보낸 경우, 둘 중 하나만 보낸 경우, 시작일이 종료일보다 늦은 경우, 시작일이 5년보다 이전인 경우 |

</td>
</tr>
</table>

---

## 배송지 변경

<table>
<tr>
<td width="1000">

### `PATCH` /api/customer/orders/{orderId}/shipping-addresses

내 주문의 배송지를 변경합니다. 배송 준비가 시작되기 전 (`PENDING_PAYMENT`, `ORDERED`, `PREPARING`)에만 변경할 수 있습니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |
| `Content-Type`  |  ✅  | `application/json`     |

#### Path Variable

| 파라미터  | 타입      | 설명    |
|-----------|-----------|---------|
| `orderId` | `integer` | 주문 ID |

#### Query Parameter

없음

#### Request Body

| 파라미터          | 타입     | 필수 | 설명                                                                  |
|-------------------|----------|:----:|-----------------------------------------------------------------------|
| `shippingAddress` | `string` |  ✅  | 새 배송지<br>• `null`, 빈 문자열, 공백만 있는 값 불가<br>• 최대 255자 |

#### 요청 예시

```bash
curl -X PATCH http://localhost:8080/api/customer/orders/1/shipping-addresses \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"shippingAddress": "서울시 서초구 서초대로 1"}'
```

### Response

#### 성공 (200 OK)

| 필드              | 타입      | 설명          |
|-------------------|-----------|---------------|
| `orderId`         | `integer` | 주문 ID       |
| `shippingAddress` | `string`  | 변경된 배송지 |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "orderId": 1,
    "shippingAddress": "서울시 서초구 서초대로 1"
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드                    | 설명                                                                 |
|-----------|------------------------------|----------------------------------------------------------------------|
| `400`     | `INVALID_INPUT`              | 배송지가 비어 있거나 255자를 초과한 경우                             |
| `404`     | `ORDER_NOT_FOUND`            | 없거나 다른 회원의 주문                                              |
| `409`     | `ORDER_ADDRESS_NOT_EDITABLE` | 배송 준비가 시작된 주문 (`READY_TO_SHIP` 이후) 또는 이미 종료된 주문 |

</td>
</tr>
</table>

---

## 주문 취소

<table>
<tr>
<td width="1000">

### `POST` /api/customer/orders/{orderId}/cancel

결제 전 (`PENDING_PAYMENT`) 주문을 취소합니다. 주문한 상품의 재고가 복구되고 결제 정보도 취소 처리됩니다.

> 이미 결제된 주문은 이 API가 아니라 환불 API (`POST /api/customer/payments/refunds`)를 사용합니다.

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
curl -X POST http://localhost:8080/api/customer/orders/1/cancel \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

| 필드          | 타입      | 설명                   |
|---------------|-----------|------------------------|
| `orderId`     | `integer` | 주문 ID                |
| `status`      | `string`  | 주문 상태. `CANCELLED` |
| `cancelledAt` | `string`  | 취소 시각              |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "orderId": 1,
    "status": "CANCELLED",
    "cancelledAt": "2026-12-04T01:05:00Z"
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드               | 설명                                                           |
|-----------|-------------------------|----------------------------------------------------------------|
| `404`     | `ORDER_NOT_FOUND`       | 없거나 다른 회원의 주문                                        |
| `409`     | `ORDER_NOT_CANCELLABLE` | 결제대기가 아닌 주문 (이미 결제됨 · 취소됨 · 결제기한 만료 등) |

</td>
</tr>
</table>
