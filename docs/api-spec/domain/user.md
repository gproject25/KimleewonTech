# User API

회원가입 · 로그인 · 내 정보 API입니다. 공통 응답 · 인증 · 공통 에러는 [README](../README.md)를 참고하세요.

- 필요한 권한: 회원가입 · 로그인은 없음, 내 정보 API는 로그인한 모든 회원 (`USER` · `ADMIN`)
- 내 정보 API는 토큰으로 구분하는 로그인 회원 본인의 정보만 다룹니다. (`/me`)

## API

| Method   | URI                | 설명                          |
|----------|--------------------|-------------------------------|
| `POST`   | `/api/auth/signup` | [회원가입](#회원가입)         |
| `POST`   | `/api/auth/login`  | [로그인](#로그인)             |
| `GET`    | `/api/users/me`    | [내 정보 조회](#내-정보-조회) |
| `PATCH`  | `/api/users/me`    | [내 정보 변경](#내-정보-변경) |
| `DELETE` | `/api/users/me`    | [회원 탈퇴](#회원-탈퇴)       |

## 회원가입

<table>
<tr>
<td width="1000">

### `POST` /api/auth/signup

새 회원을 등록합니다. 비밀번호는 암호화되어 저장됩니다.

### Request

#### Request Header

| 헤더           | 필수 | 설명               |
|----------------|:----:|--------------------|
| `Content-Type` |  ✅  | `application/json` |

#### Path Variable

없음

#### Query Parameter

없음

#### Request Body

| 파라미터   | 타입     | 필수 | 설명                                                                   |
|------------|----------|:----:|------------------------------------------------------------------------|
| `name`     | `string` |  ✅  | 이름<br>• `null`, 빈 문자열, 공백만 있는 값 불가<br>• 최대 50자        |
| `email`    | `string` |  ✅  | 이메일<br>• 이메일 형식<br>• 최대 100자                                |
| `password` | `string` |  ✅  | 비밀번호<br>• 영문, 숫자, 특수문자를 모두 포함한 8~20자<br>• 공백 불가 |
| `phone`    | `string` |  ✅  | 전화번호<br>• 숫자만 10~11자리 (하이픈 불가)                           |

#### 요청 예시

```bash
curl -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"name": "홍길동", "email": "hong@example.com", "password": "Passw0rd!", "phone": "01012345678"}'
```

### Response

#### 성공 (201 Created)

| 필드     | 타입      | 설명    |
|----------|-----------|---------|
| `userId` | `integer` | 회원 ID |
| `email`  | `string`  | 이메일  |
| `name`   | `string`  | 이름    |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 201,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "userId": 1,
    "email": "hong@example.com",
    "name": "홍길동"
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드         | 설명                                    |
|-----------|-------------------|-----------------------------------------|
| `400`     | `INVALID_INPUT`   | 입력값 검증 실패 (형식 · 길이 · 필수값) |
| `409`     | `DUPLICATE_EMAIL` | 이미 가입한 이메일                      |

</td>
</tr>
</table>

---

## 로그인

<table>
<tr>
<td width="1000">

### `POST` /api/auth/login

이메일과 비밀번호로 로그인하고 액세스 토큰을 발급받습니다. 이후 인증이 필요한 API에는 `Authorization: Bearer {accessToken}` 헤더로 보냅니다.

관리자로 임명된 회원이면 `admin`이 `true`이고 `adminLevel`에 등급이 담깁니다.

### Request

#### Request Header

| 헤더           | 필수 | 설명               |
|----------------|:----:|--------------------|
| `Content-Type` |  ✅  | `application/json` |

#### Path Variable

없음

#### Query Parameter

없음

#### Request Body

| 파라미터   | 타입     | 필수 | 설명                    |
|------------|----------|:----:|-------------------------|
| `email`    | `string` |  ✅  | 이메일<br>• 이메일 형식 |
| `password` | `string` |  ✅  | 비밀번호                |

#### 요청 예시

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "hong@example.com", "password": "Passw0rd!"}'
```

### Response

#### 성공 (200 OK)

| 필드          | 타입      | 설명                                                   |
|---------------|-----------|--------------------------------------------------------|
| `accessToken` | `string`  | 액세스 토큰 (JWT)                                      |
| `tokenType`   | `string`  | 항상 `Bearer`                                          |
| `admin`       | `boolean` | 관리자 여부                                            |
| `adminLevel`  | `string`  | 관리자 등급 (`SUPER`, `MANAGER`). 일반 회원이면 `null` |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "admin": false,
    "adminLevel": null
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드             | 설명                                                                |
|-----------|-----------------------|---------------------------------------------------------------------|
| `400`     | `INVALID_INPUT`       | 이메일 형식 오류, 필수값 누락                                       |
| `401`     | `INVALID_CREDENTIALS` | 이메일이 없거나 탈퇴한 회원이거나 비밀번호가 틀린 경우 (구분 안 함) |

</td>
</tr>
</table>

---

## 내 정보 조회

<table>
<tr>
<td width="1000">

### `GET` /api/users/me

로그인한 회원의 정보를 조회합니다. 비밀번호는 응답에 포함되지 않습니다.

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
curl http://localhost:8080/api/users/me \
  -H "Authorization: Bearer {accessToken}"
```

### Response

#### 성공 (200 OK)

| 필드        | 타입      | 설명      |
|-------------|-----------|-----------|
| `userId`    | `integer` | 회원 ID   |
| `name`      | `string`  | 이름      |
| `email`     | `string`  | 이메일    |
| `phone`     | `string`  | 전화번호  |
| `createdAt` | `string`  | 가입 시각 |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "userId": 1,
    "name": "홍길동",
    "email": "hong@example.com",
    "phone": "01012345678",
    "createdAt": "2026-12-04T00:00:00Z"
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드        | 설명                             |
|-----------|------------------|----------------------------------|
| `404`     | `USER_NOT_FOUND` | 탈퇴한 회원 (토큰만 유효한 경우) |

</td>
</tr>
</table>

---

## 내 정보 변경

<table>
<tr>
<td width="1000">

### `PATCH` /api/users/me

로그인한 회원의 전화번호를 변경합니다. 변경할 수 있는 값은 전화번호뿐입니다.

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

| 파라미터 | 타입     | 필수 | 설명                                         |
|----------|----------|:----:|----------------------------------------------|
| `phone`  | `string` |  ✅  | 전화번호<br>• 숫자만 10~11자리 (하이픈 불가) |

#### 요청 예시

```bash
curl -X PATCH http://localhost:8080/api/users/me \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"phone": "01098765432"}'
```

### Response

#### 성공 (200 OK)

| 필드     | 타입      | 설명            |
|----------|-----------|-----------------|
| `userId` | `integer` | 회원 ID         |
| `name`   | `string`  | 이름            |
| `email`  | `string`  | 이메일          |
| `phone`  | `string`  | 변경된 전화번호 |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "userId": 1,
    "name": "홍길동",
    "email": "hong@example.com",
    "phone": "01098765432"
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드        | 설명                         |
|-----------|------------------|------------------------------|
| `400`     | `INVALID_INPUT`  | 전화번호 누락 또는 형식 오류 |
| `404`     | `USER_NOT_FOUND` | 탈퇴한 회원                  |

</td>
</tr>
</table>

---

## 회원 탈퇴

<table>
<tr>
<td width="1000">

### `DELETE` /api/users/me

로그인한 회원을 탈퇴 처리합니다. 비밀번호를 확인한 뒤 장바구니를 비우고 회원을 소프트 삭제합니다.

탈퇴할 수 없는 경우
• 관리자로 임명된 회원 (먼저 관리자에서 해제해야 함)
• 진행 중인 주문 (결제대기 ~ 배송중)이 있는 회원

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

| 파라미터   | 타입     | 필수 | 설명                        |
|------------|----------|:----:|-----------------------------|
| `password` | `string` |  ✅  | 현재 비밀번호 (본인 확인용) |

#### 요청 예시

```bash
curl -X DELETE http://localhost:8080/api/users/me \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"password": "Passw0rd!"}'
```

### Response

#### 성공 (204 No Content)

본문 없음

#### 실패

| HTTP 상태 | 에러 코드                  | 설명                          |
|-----------|----------------------------|-------------------------------|
| `400`     | `INVALID_INPUT`            | 비밀번호 누락                 |
| `400`     | `INVALID_PASSWORD`         | 비밀번호가 일치하지 않는 경우 |
| `404`     | `USER_NOT_FOUND`           | 이미 탈퇴한 회원              |
| `409`     | `CANNOT_DELETE_ADMIN_USER` | 관리자로 임명된 회원          |
| `409`     | `ORDER_IN_PROGRESS`        | 진행 중인 주문이 있는 회원    |

</td>
</tr>
</table>

---
