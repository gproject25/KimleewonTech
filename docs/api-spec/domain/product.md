# Product API

고객 상품 조회 API와 관리자 상품 관리 API입니다. 공통 응답 · 인증 · 공통 에러는 [README](../README.md)를 참고하세요.

- 필요한 권한: 고객 상품 조회 (`/api/customer/products`)는 없음, 관리자 상품 관리 (`/api/admin/products`)는 관리자 (`ADMIN`)
- 삭제된 상품은 모든 조회에서 제외됩니다. (소프트 삭제)

## 상품 상태 · 이미지

- 상품 상태 (`ProductStatus`): `ON_SALE` (판매중), `SOLDOUT` (품절), `DISCONTINUED` (판매중단)
- 재고가 0이 되면 판매중단이 아닌 상품은 자동으로 `SOLDOUT`이 되고, 재고가 다시 생기면 자동으로 `ON_SALE`이 됩니다.
- 이미지는 JPEG · PNG · WebP만 올릴 수 있고 10MB 이하여야 합니다. 응답의 `imageUrl`은 이미지 접근 URL이며, 이미지가 없으면 `null`입니다.

## API

| Method   | URI                                        | 설명                                            |
|----------|--------------------------------------------|-------------------------------------------------|
| `GET`    | `/api/customer/products`                   | [고객 상품 목록 조회](#고객-상품-목록-조회)     |
| `GET`    | `/api/customer/products/{productId}`       | [고객 상품 상세 조회](#고객-상품-상세-조회)     |
| `POST`   | `/api/admin/products`                      | [상품 등록](#상품-등록)                         |
| `GET`    | `/api/admin/products`                      | [관리자 상품 목록 조회](#관리자-상품-목록-조회) |
| `PATCH`  | `/api/admin/products/{productId}`          | [상품 정보 수정](#상품-정보-수정)               |
| `PATCH`  | `/api/admin/products/{productId}/stocks`   | [상품 재고 변경](#상품-재고-변경)               |
| `PATCH`  | `/api/admin/products/{productId}/statuses` | [상품 상태 변경](#상품-상태-변경)               |
| `DELETE` | `/api/admin/products/{productId}`          | [상품 삭제](#상품-삭제)                         |

## 고객 상품 목록 조회

<table>
<tr>
<td width="1000">

### `GET` /api/customer/products

판매중 (`ON_SALE`) · 품절 (`SOLDOUT`) 상품 목록을 조회합니다. 판매중단 · 삭제된 상품은 나오지 않습니다. 모든 파라미터는 선택입니다.

### Request

#### Request Header

없음

#### Path Variable

없음

#### Query Parameter

| 파라미터  | 타입      | 필수 | 설명                                                                        |
|-----------|-----------|:----:|-----------------------------------------------------------------------------|
| `keyword` | `string`  |      | 상품명 검색어. 없으면 전체                                                  |
| `sort`    | `string`  |      | `LATEST`(기본, 최신순), `PRICE_ASC`(낮은 가격순), `PRICE_DESC`(높은 가격순) |
| `page`    | `integer` |      | 페이지 번호. 1 이상, 기본 `1`                                               |
| `size`    | `integer` |      | 페이지 크기. 1 이상 100 이하, 기본 `20`                                     |

#### Request Body

없음

#### 요청 예시

```bash
curl "http://localhost:8080/api/customer/products?keyword=마우스&sort=PRICE_ASC&page=1&size=20"
```

### Response

#### 성공 (200 OK)

`data`는 [페이지 응답](../README.md#페이지-응답-pageresponse)이며, `content[]`의 필드는 아래와 같습니다.

| 필드        | 타입      | 설명                      |
|-------------|-----------|---------------------------|
| `productId` | `integer` | 상품 ID                   |
| `name`      | `string`  | 상품명                    |
| `price`     | `integer` | 가격                      |
| `imageUrl`  | `string`  | 이미지 URL. 없으면 `null` |
| `soldOut`   | `boolean` | 품절 여부                 |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "content": [
      {
        "productId": 3,
        "name": "무선 마우스",
        "price": 15000,
        "imageUrl": "https://cdn.example.com/products/abc.png",
        "soldOut": false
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

| HTTP 상태 | 에러 코드       | 설명                                              |
|-----------|-----------------|---------------------------------------------------|
| `400`     | `INVALID_INPUT` | `sort` 허용 값 아님, `page` < 1, `size` 범위 초과 |

</td>
</tr>
</table>

---

## 고객 상품 상세 조회

<table>
<tr>
<td width="1000">

### `GET` /api/customer/products/{productId}

상품 한 건의 상세 정보를 조회합니다. 품절 상품은 조회되지만, 판매중단 · 삭제된 상품은 `404`입니다.

### Request

#### Request Header

없음

#### Path Variable

| 파라미터    | 타입      | 설명    |
|-------------|-----------|---------|
| `productId` | `integer` | 상품 ID |

#### Query Parameter

없음

#### Request Body

없음

#### 요청 예시

```bash
curl http://localhost:8080/api/customer/products/3
```

### Response

#### 성공 (200 OK)

| 필드          | 타입      | 설명                         |
|---------------|-----------|------------------------------|
| `productId`   | `integer` | 상품 ID                      |
| `name`        | `string`  | 상품명                       |
| `price`       | `integer` | 가격                         |
| `stock`       | `integer` | 재고 수량                    |
| `description` | `string`  | 상품 설명. 없으면 `null`     |
| `imageUrl`    | `string`  | 이미지 URL. 없으면 `null`    |
| `soldOut`     | `boolean` | 품절 여부 (상태가 `SOLDOUT`) |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "productId": 3,
    "name": "무선 마우스",
    "price": 15000,
    "stock": 12,
    "description": "저소음 무선 마우스",
    "imageUrl": "https://cdn.example.com/products/abc.png",
    "soldOut": false
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드           | 설명                              |
|-----------|---------------------|-----------------------------------|
| `404`     | `PRODUCT_NOT_FOUND` | 없거나 삭제된 상품, 판매중단 상품 |

</td>
</tr>
</table>

---

## 상품 등록

<table>
<tr>
<td width="1000">

### `POST` /api/admin/products

상품을 등록합니다. 이미지는 선택이며, 이미지가 있으면 업로드한 뒤 상품을 저장합니다. 등록한 관리자가 상품의 등록자로 기록됩니다.

`status`를 보내지 않으면 `ON_SALE`로 등록되고, 재고가 0이면 (판매중단이 아닌 경우) `SOLDOUT`으로 등록됩니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |
| `Content-Type`  |  ✅  | `multipart/form-data`  |

#### Path Variable

없음

#### Query Parameter

없음

#### Request Body (`multipart/form-data`)

| 파라미터      | 타입      | 필수 | 설명                                                               |
|---------------|-----------|:----:|--------------------------------------------------------------------|
| `name`        | `string`  |  ✅  | 상품명<br>• `null`, 빈 문자열, 공백만 있는 값 불가<br>• 최대 100자 |
| `price`       | `integer` |  ✅  | 가격<br>• 0 이상                                                   |
| `stock`       | `integer` |  ✅  | 재고 수량<br>• 0 이상                                              |
| `status`      | `string`  |      | 상품 상태<br>• `ON_SALE`(기본), `SOLDOUT`, `DISCONTINUED`          |
| `description` | `string`  |      | 상품 설명                                                          |
| `imageFile`   | `file`    |      | 상품 이미지<br>• JPEG, PNG, WebP<br>• 10MB 이하                    |

#### 요청 예시

```bash
curl -X POST http://localhost:8080/api/admin/products \
  -H "Authorization: Bearer {accessToken}" \
  -F "name=무선 마우스" \
  -F "price=15000" \
  -F "stock=12" \
  -F "description=저소음 무선 마우스" \
  -F "imageFile=@./mouse.png"
```

### Response

#### 성공 (201 Created)

| 필드        | 타입      | 설명             |
|-------------|-----------|------------------|
| `productId` | `integer` | 상품 ID          |
| `name`      | `string`  | 상품명           |
| `price`     | `integer` | 가격             |
| `stock`     | `integer` | 재고 수량        |
| `status`    | `string`  | 상품 상태        |
| `adminId`   | `integer` | 등록한 관리자 ID |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 201,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "productId": 3,
    "name": "무선 마우스",
    "price": 15000,
    "stock": 12,
    "status": "ON_SALE",
    "adminId": 1
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드             | 설명                                                         |
|-----------|-----------------------|--------------------------------------------------------------|
| `400`     | `INVALID_INPUT`       | 입력값 검증 실패 (필수값 누락 · 길이 · 0 미만 · 이미지 형식) |
| `404`     | `ADMIN_NOT_FOUND`     | 관리자가 아니거나 이미 해제된 회원 (오래된 토큰)             |
| `413`     | `IMAGE_TOO_LARGE`     | 이미지가 10MB를 초과한 경우                                  |
| `502`     | `IMAGE_UPLOAD_FAILED` | 이미지 업로드에 실패한 경우                                  |

</td>
</tr>
</table>

---

## 관리자 상품 목록 조회

<table>
<tr>
<td width="1000">

### `GET` /api/admin/products

삭제되지 않은 모든 상태의 상품을 조회합니다. 모든 파라미터는 선택입니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

없음

#### Query Parameter

| 파라미터   | 타입      | 필수 | 설명                                                                             |
|------------|-----------|:----:|----------------------------------------------------------------------------------|
| `keyword`  | `string`  |      | 상품명 검색어. 없으면 전체                                                       |
| `stockLte` | `integer` |      | 재고가 이 값 이하인 상품만 조회. 0 이상                                          |
| `status`   | `string`  |      | 상품 상태 필터 (`ON_SALE`, `SOLDOUT`, `DISCONTINUED`). 없으면 전체               |
| `sort`     | `string`  |      | `LATEST`(기본, 최신 등록순), `STOCK_ASC`(재고 적은 순), `PRICE_ASC`(낮은 가격순) |
| `page`     | `integer` |      | 페이지 번호. 1 이상, 기본 `1`                                                    |
| `size`     | `integer` |      | 페이지 크기. 1 이상 100 이하, 기본 `20`                                          |

#### Request Body

없음

#### 요청 예시

```bash
curl "http://localhost:8080/api/admin/products?stockLte=5&status=ON_SALE&sort=STOCK_ASC" \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

`data`는 [페이지 응답](../README.md#페이지-응답-pageresponse)이며, `content[]`의 필드는 아래와 같습니다.

| 필드        | 타입      | 설명                              |
|-------------|-----------|-----------------------------------|
| `productId` | `integer` | 상품 ID                           |
| `name`      | `string`  | 상품명                            |
| `price`     | `integer` | 가격                              |
| `stock`     | `integer` | 재고 수량                         |
| `status`    | `string`  | 상품 상태                         |
| `adminId`   | `integer` | 등록한 관리자 ID. 없으면 `null`   |
| `adminName` | `string`  | 등록한 관리자 이름. 없으면 `null` |
| `createdAt` | `string`  | 등록 시각                         |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "content": [
      {
        "productId": 3,
        "name": "무선 마우스",
        "price": 15000,
        "stock": 3,
        "status": "ON_SALE",
        "adminId": 1,
        "adminName": "관리자",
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

| HTTP 상태 | 에러 코드       | 설명                                                                                |
|-----------|-----------------|-------------------------------------------------------------------------------------|
| `400`     | `INVALID_INPUT` | `stockLte` < 0, `sort` 허용 값 아님, `page` < 1, `size` 범위 초과, `status` 값 오류 |

</td>
</tr>
</table>

---

## 상품 정보 수정

<table>
<tr>
<td width="1000">

### `PATCH` /api/admin/products/{productId}

상품의 이름 · 가격 · 설명 · 이미지를 수정합니다. 보낸 값만 변경되고, 보내지 않은 값은 유지됩니다. 새 이미지를 보내면 기존 이미지는 교체되고 삭제됩니다.

> 재고는 이 API로 수정할 수 없습니다. `stock`을 보내면 `STOCK_NOT_ALLOWED`입니다. 재고 변경 API를 사용하세요.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |
| `Content-Type`  |  ✅  | `multipart/form-data`  |

#### Path Variable

| 파라미터    | 타입      | 설명    |
|-------------|-----------|---------|
| `productId` | `integer` | 상품 ID |

#### Query Parameter

없음

#### Request Body (`multipart/form-data`)

| 파라미터      | 타입      | 필수 | 설명                                                                            |
|---------------|-----------|:----:|---------------------------------------------------------------------------------|
| `name`        | `string`  |      | 상품명<br>• 공백만 있는 값 불가<br>• 1~100자                                    |
| `price`       | `integer` |      | 가격<br>• 0 이상                                                                |
| `description` | `string`  |      | 상품 설명                                                                       |
| `imageFile`   | `file`    |      | 새 상품 이미지<br>• JPEG, PNG, WebP<br>• 10MB 이하<br>• 없으면 기존 이미지 유지 |

#### 요청 예시

```bash
curl -X PATCH http://localhost:8080/api/admin/products/3 \
  -H "Authorization: Bearer {accessToken}" \
  -F "name=무선 마우스 V2" \
  -F "price=17000"
```

### Response

#### 성공 (200 OK)

| 필드        | 타입      | 설명          |
|-------------|-----------|---------------|
| `productId` | `integer` | 상품 ID       |
| `name`      | `string`  | 변경된 상품명 |
| `price`     | `integer` | 변경된 가격   |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "productId": 3,
    "name": "무선 마우스 V2",
    "price": 17000
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드             | 설명                                                            |
|-----------|-----------------------|-----------------------------------------------------------------|
| `400`     | `INVALID_INPUT`       | 입력값 검증 실패 (이름 공백 · 길이 · 가격 0 미만 · 이미지 형식) |
| `400`     | `STOCK_NOT_ALLOWED`   | `stock`을 함께 보낸 경우                                        |
| `404`     | `PRODUCT_NOT_FOUND`   | 없거나 삭제된 상품                                              |
| `413`     | `IMAGE_TOO_LARGE`     | 이미지가 10MB를 초과한 경우                                     |
| `502`     | `IMAGE_UPLOAD_FAILED` | 이미지 업로드에 실패한 경우                                     |

</td>
</tr>
</table>

---

## 상품 재고 변경

<table>
<tr>
<td width="1000">

### `PATCH` /api/admin/products/{productId}/stocks

상품 재고를 요청한 값으로 바꿉니다. 판매중단이 아닌 상품은 재고에 따라 상태가 자동으로 바뀝니다. (재고 0 → `SOLDOUT`, 재고 1 이상 → `ON_SALE`) 판매중단 상품은 상태가 유지됩니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |
| `Content-Type`  |  ✅  | `application/json`     |

#### Path Variable

| 파라미터    | 타입      | 설명    |
|-------------|-----------|---------|
| `productId` | `integer` | 상품 ID |

#### Query Parameter

없음

#### Request Body

| 파라미터 | 타입      | 필수 | 설명                         |
|----------|-----------|:----:|------------------------------|
| `stock`  | `integer` |  ✅  | 변경할 재고 수량<br>• 0 이상 |

#### 요청 예시

```bash
curl -X PATCH http://localhost:8080/api/admin/products/3/stocks \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"stock": 20}'
```

### Response

#### 성공 (200 OK)

| 필드        | 타입      | 설명                         |
|-------------|-----------|------------------------------|
| `productId` | `integer` | 상품 ID                      |
| `stock`     | `integer` | 변경된 재고 수량             |
| `soldOut`   | `boolean` | 품절 여부 (상태가 `SOLDOUT`) |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "productId": 3,
    "stock": 20,
    "soldOut": false
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드           | 설명                     |
|-----------|---------------------|--------------------------|
| `400`     | `INVALID_INPUT`     | `stock` 누락 또는 0 미만 |
| `404`     | `PRODUCT_NOT_FOUND` | 없거나 삭제된 상품       |

</td>
</tr>
</table>

---

## 상품 상태 변경

<table>
<tr>
<td width="1000">

### `PATCH` /api/admin/products/{productId}/statuses

상품 판매 상태를 변경합니다.

• `ON_SALE`로 바꿔도 재고가 0이면 `SOLDOUT`이 됩니다.
• `DISCONTINUED`로 바꾸면 모든 회원의 장바구니에서 해당 상품이 제거됩니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |
| `Content-Type`  |  ✅  | `application/json`     |

#### Path Variable

| 파라미터    | 타입      | 설명    |
|-------------|-----------|---------|
| `productId` | `integer` | 상품 ID |

#### Query Parameter

없음

#### Request Body

| 파라미터 | 타입     | 필수 | 설명                                                  |
|----------|----------|:----:|-------------------------------------------------------|
| `status` | `string` |  ✅  | 변경할 상태<br>• `ON_SALE`, `SOLDOUT`, `DISCONTINUED` |

#### 요청 예시

```bash
curl -X PATCH http://localhost:8080/api/admin/products/3/statuses \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"status": "DISCONTINUED"}'
```

### Response

#### 성공 (200 OK)

| 필드        | 타입      | 설명                         |
|-------------|-----------|------------------------------|
| `productId` | `integer` | 상품 ID                      |
| `status`    | `string`  | 변경된 상품 상태             |
| `stock`     | `integer` | 현재 재고 수량               |
| `soldOut`   | `boolean` | 품절 여부 (상태가 `SOLDOUT`) |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "productId": 3,
    "status": "DISCONTINUED",
    "stock": 20,
    "soldOut": false
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드           | 설명                              |
|-----------|---------------------|-----------------------------------|
| `400`     | `INVALID_INPUT`     | `status` 누락 또는 허용 값이 아님 |
| `404`     | `PRODUCT_NOT_FOUND` | 없거나 삭제된 상품                |

</td>
</tr>
</table>

---

## 상품 삭제

<table>
<tr>
<td width="1000">

### `DELETE` /api/admin/products/{productId}

상품을 삭제합니다. 소프트 삭제라 데이터는 남지만 조회되지 않으며, 모든 회원의 장바구니에서 해당 상품이 제거됩니다. 이미 들어간 주문은 주문 당시 상품명 · 단가 기준으로 그대로 조회됩니다.

### Request

#### Request Header

| 헤더            | 필수 | 설명                   |
|-----------------|:----:|------------------------|
| `Authorization` |  ✅  | `Bearer {accessToken}` |

#### Path Variable

| 파라미터    | 타입      | 설명    |
|-------------|-----------|---------|
| `productId` | `integer` | 상품 ID |

#### Query Parameter

없음

#### Request Body

없음

#### 요청 예시

```bash
curl -X DELETE http://localhost:8080/api/admin/products/3 \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (204 No Content)

본문 없음

#### 실패

| HTTP 상태 | 에러 코드           | 설명                    |
|-----------|---------------------|-------------------------|
| `404`     | `PRODUCT_NOT_FOUND` | 없거나 이미 삭제된 상품 |

</td>
</tr>
</table>

---
