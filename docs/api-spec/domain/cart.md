# Cart API

고객 장바구니 API입니다. 공통 응답 · 인증 · 공통 에러는 [README](../README.md)를 참고하세요.

- 필요한 권한: 일반 회원 (`USER`). 관리자 토큰은 `403`
- 장바구니는 토큰으로 구분하는 로그인 회원 본인의 것만 다룹니다. (`/me`)
- 다른 회원의 장바구니 항목에 접근하면 존재 여부를 숨기기 위해 `404 CART_ITEM_NOT_FOUND`를 반환합니다.

## API

| Method   | URI                                         | 설명                                      |
|----------|---------------------------------------------|-------------------------------------------|
| `GET`    | `/api/customer/carts/me`                    | [내 장바구니 조회](#내-장바구니-조회)     |
| `POST`   | `/api/customer/carts/me/items`              | [장바구니 담기](#장바구니-담기)           |
| `PATCH`  | `/api/customer/carts/me/items/{cartItemId}` | [장바구니 수량 변경](#장바구니-수량-변경) |
| `DELETE` | `/api/customer/carts/me/items/{cartItemId}` | [장바구니 항목 삭제](#장바구니-항목-삭제) |

## 내 장바구니 조회

<table>
<tr>
<td width="1000">

### `GET` /api/customer/carts/me

내 장바구니의 항목 목록과 합계 금액을 조회합니다. 가격은 현재 판매가이며, 한 번도 담은 적이 없으면 `cartId`가 `null`인 빈 장바구니를 반환합니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

없음

#### Query Parameter

없음

#### Request Body

없음

#### 요청 예시

```bash
curl http://localhost:8080/api/customer/carts/me \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

| 필드          | 타입      | 설명                                         |
|---------------|-----------|----------------------------------------------|
| `cartId`      | `integer` | 장바구니 ID. 장바구니가 아직 없으면 `null`   |
| `cartItems`   | `array`   | 장바구니 항목 목록. 없으면 빈 배열           |
| `totalAmount` | `integer` | 전체 합계 (모든 `subtotal`의 합). 없으면 `0` |

##### `cartItems[]`

| 필드          | 타입      | 설명                                                       |
|---------------|-----------|------------------------------------------------------------|
| `cartItemId`  | `integer` | 장바구니 항목 ID                                           |
| `productId`   | `integer` | 상품 ID                                                    |
| `productName` | `string`  | 상품명                                                     |
| `price`       | `integer` | 현재 판매가                                                |
| `quantity`    | `integer` | 담은 수량                                                  |
| `subtotal`    | `integer` | `price` × `quantity`                                       |
| `soldOut`     | `boolean` | 품절 여부. 상품 상태가 `SOLDOUT`이거나 재고가 0이면 `true` |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "cartId": 1,
    "cartItems": [
      {
        "cartItemId": 10,
        "productId": 3,
        "productName": "무선 마우스",
        "price": 15000,
        "quantity": 2,
        "subtotal": 30000,
        "soldOut": false
      }
    ],
    "totalAmount": 30000
  }
}
```

#### 실패

이 API 고유의 에러는 없습니다. (공통 에러만 발생)

</td>
</tr>
</table>

---

## 장바구니 담기

<table>
<tr>
<td width="1000">

### `POST` /api/customer/carts/me/items

상품을 장바구니에 담습니다. 이미 담긴 상품이면 새 항목을 만들지 않고 수량을 합산합니다. 장바구니가 없으면 이때 새로 만듭니다.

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

| 파라미터    | 타입      | 필수 | 설명                  |
|-------------|-----------|:----:|-----------------------|
| `productId` | `integer` |  ✅  | 담을 상품 ID          |
| `quantity`  | `integer` |  ✅  | 담을 수량<br>• 1 이상 |

#### 요청 예시

```bash
curl -X POST http://localhost:8080/api/customer/carts/me/items \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"productId": 3, "quantity": 2}'
```

### Response

#### 성공 (201 Created)

| 필드         | 타입      | 설명                                         |
|--------------|-----------|----------------------------------------------|
| `cartItemId` | `integer` | 장바구니 항목 ID                             |
| `productId`  | `integer` | 상품 ID                                      |
| `quantity`   | `integer` | 담긴 뒤 수량. 이미 담긴 상품이면 합산한 수량 |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 201,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "cartItemId": 10,
    "productId": 3,
    "quantity": 2
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드           | 설명                                                                                    |
|-----------|---------------------|-----------------------------------------------------------------------------------------|
| `400`     | `INVALID_INPUT`     | `productId` · `quantity` 누락, `quantity` 1 미만                                        |
| `404`     | `PRODUCT_NOT_FOUND` | 없거나 삭제된 상품, 판매 중단(`DISCONTINUED`) 상품                                      |
| `404`     | `USER_NOT_FOUND`    | 탈퇴한 회원                                                                             |
| `409`     | `OUT_OF_STOCK`      | 품절(`SOLDOUT` 또는 재고 0)이거나, 이미 담긴 수량과 요청 수량의 합이 재고를 초과한 경우 |

</td>
</tr>
</table>

---

## 장바구니 수량 변경

<table>
<tr>
<td width="1000">

### `PATCH` /api/customer/carts/me/items/{cartItemId}

장바구니 항목의 수량을 변경합니다. 기존 수량에 더하는 것이 아니라 요청한 값으로 바꿉니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |
| `Content-Type`  |  ✅  | `application/json`     |

#### Path Variable

| 파라미터     | 타입      | 설명             |
|--------------|-----------|------------------|
| `cartItemId` | `integer` | 장바구니 항목 ID |

#### Query Parameter

없음

#### Request Body

| 파라미터   | 타입      | 필수 | 설명                  |
|------------|-----------|:----:|-----------------------|
| `quantity` | `integer` |  ✅  | 바꿀 수량<br>• 1 이상 |

#### 요청 예시

```bash
curl -X PATCH http://localhost:8080/api/customer/carts/me/items/10 \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"quantity": 3}'
```

### Response

#### 성공 (200 OK)

| 필드         | 타입      | 설명             |
|--------------|-----------|------------------|
| `cartItemId` | `integer` | 장바구니 항목 ID |
| `quantity`   | `integer` | 변경된 수량      |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "cartItemId": 10,
    "quantity": 3
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드             | 설명                                |
|-----------|-----------------------|-------------------------------------|
| `400`     | `INVALID_INPUT`       | `quantity` 누락 또는 1 미만         |
| `404`     | `CART_ITEM_NOT_FOUND` | 없거나 다른 회원의 장바구니 항목    |
| `409`     | `OUT_OF_STOCK`        | 바꿀 수량이 상품 재고보다 많은 경우 |

</td>
</tr>
</table>

---

## 장바구니 항목 삭제

<table>
<tr>
<td width="1000">

### `DELETE` /api/customer/carts/me/items/{cartItemId}

장바구니 항목 1개를 삭제합니다. 실제로 삭제되며 (소프트 삭제 아님), 같은 상품을 다시 담을 수 있습니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

| 파라미터     | 타입      | 설명             |
|--------------|-----------|------------------|
| `cartItemId` | `integer` | 장바구니 항목 ID |

#### Query Parameter

없음

#### Request Body

없음

#### 요청 예시

```bash
curl -X DELETE http://localhost:8080/api/customer/carts/me/items/10 \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (204 No Content)

본문 없음

#### 실패

| HTTP 상태 | 에러 코드             | 설명                             |
|-----------|-----------------------|----------------------------------|
| `404`     | `CART_ITEM_NOT_FOUND` | 없거나 다른 회원의 장바구니 항목 |

</td>
</tr>
</table>

---
