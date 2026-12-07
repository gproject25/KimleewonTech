# Payment API

고객 결제 API와 PortOne 웹훅 수신 API입니다. 공통 응답 · 인증 · 공통 에러는 [README](../README.md)를 참고하세요.

- 필요한 권한: 결제 완료 확인 · 환불은 일반 회원 (`USER`, 관리자 토큰은 `403`), 웹훅 수신은 없음 (PortOne 서명으로 검증)
- 결제는 PortOne을 사용합니다. 주문 생성 응답의 `portonePaymentId`로 결제창을 연 뒤, 결제가 끝나면 결제 완료 확인 API를 호출합니다.
- 다른 회원의 주문은 존재 여부를 숨기기 위해 `404 ORDER_NOT_FOUND`를 반환합니다.

## API

| Method | URI                              | 설명                              |
|--------|----------------------------------|-----------------------------------|
| `POST` | `/api/customer/payments/confirm` | [결제 완료 확인](#결제-완료-확인) |
| `POST` | `/api/customer/payments/refunds` | [환불](#환불)                     |
| `POST` | `/api/payment/webhooks`          | [웹훅 수신](#웹훅-수신)           |

## 결제 완료 확인

<table>
<tr>
<td width="1000">

### `POST` /api/customer/payments/confirm

PortOne 결제가 끝난 뒤 서버에서 결제 상태를 다시 검증하고 주문을 `ORDERED`(주문완료)로 바꿉니다.

검증 순서
• 결제번호가 주문 생성 때 만들어진 결제인지, 그 결제가 요청한 주문의 것인지
• PortOne에서 조회한 결제 상태가 `PAID`인지
• PortOne 결제 금액이 서버에 저장된 금액과 같은지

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

| 파라미터           | 타입      | 필수 | 설명                                                                               |
|--------------------|-----------|:----:|------------------------------------------------------------------------------------|
| `orderId`          | `integer` |  ✅  | 주문 ID                                                                            |
| `portonePaymentId` | `string`  |  ✅  | 결제번호 (주문 생성 응답의 `portonePaymentId`)<br>• 빈 문자열, 공백만 있는 값 불가 |

#### 요청 예시

```bash
curl -X POST http://localhost:8080/api/customer/payments/confirm \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"orderId": 1, "portonePaymentId": "payment-..."}'
```

### Response

#### 성공 (200 OK)

| 필드          | 타입      | 설명                          |
|---------------|-----------|-------------------------------|
| `orderId`     | `integer` | 주문 ID                       |
| `orderNumber` | `string`  | 주문번호                      |
| `status`      | `string`  | 주문 상태. 항상 `ORDERED`     |
| `amount`      | `integer` | 결제 금액                     |
| `method`      | `string`  | 결제 수단 (PortOne 기준)      |
| `approvedAt`  | `string`  | 결제 승인 시각 (PortOne 기준) |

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
    "amount": 45000,
    "method": "CARD",
    "approvedAt": "2026-12-04T01:01:30Z"
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드               | 설명                                                                              |
|-----------|-------------------------|-----------------------------------------------------------------------------------|
| `400`     | `INVALID_INPUT`         | `orderId` 누락, `portonePaymentId` 누락                                           |
| `400`     | `PAYMENT_NOT_PAID`      | PortOne 기준으로 결제가 완료되지 않은 경우                                        |
| `400`     | `AMOUNT_MISMATCH`       | PortOne 결제 금액이 서버에 저장된 금액과 다른 경우                                |
| `404`     | `ORDER_NOT_FOUND`       | 없거나 다른 회원의 주문                                                           |
| `404`     | `PAYMENT_NOT_FOUND`     | 결제번호가 없거나 요청한 주문의 결제가 아닌 경우, PortOne에 결제 내역이 없는 경우 |
| `502`     | `PAYMENT_GATEWAY_ERROR` | PortOne 서버와 통신에 실패한 경우                                                 |

</td>
</tr>
</table>

---

## 환불

<table>
<tr>
<td width="1000">

### `POST` /api/customer/payments/refunds

결제 완료된 주문을 환불합니다. 주문을 `REFUND_REQUESTED`(환불처리중)로 선점한 뒤 PortOne 결제를 취소하고, 성공하면 주문을 `REFUNDED`로 바꾸고 재고를 복구합니다.

환불은 배송 준비 전 (`ORDERED`, `PREPARING`)이고 결제가 완료된 주문만 가능합니다.

> 결제 전 (`PENDING_PAYMENT`) 주문은 환불이 아니라 주문 취소 API (`POST /api/customer/orders/{orderId}/cancel`)를 사용합니다.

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

| 파라미터  | 타입      | 필수 | 설명                                                                  |
|-----------|-----------|:----:|-----------------------------------------------------------------------|
| `orderId` | `integer` |  ✅  | 환불할 주문 ID                                                        |
| `reason`  | `string`  |  ✅  | 환불 사유<br>• `null`, 빈 문자열, 공백만 있는 값 불가<br>• 최대 255자 |

#### 요청 예시

```bash
curl -X POST http://localhost:8080/api/customer/payments/refunds \
  -H "Authorization: Bearer {accessToken}" \
  -H "Content-Type: application/json" \
  -d '{"orderId": 1, "reason": "단순 변심"}'
```

### Response

#### 성공 (200 OK)

| 필드           | 타입      | 설명                  |
|----------------|-----------|-----------------------|
| `orderId`      | `integer` | 주문 ID               |
| `status`       | `string`  | 주문 상태. `REFUNDED` |
| `refundAmount` | `integer` | 환불 금액             |
| `refundedAt`   | `string`  | 환불 시각             |

##### 응답 예시

```json
{
  "code": "SUCCESS",
  "status": 200,
  "timestamp": "2026-12-04T01:00:00Z",
  "data": {
    "orderId": 1,
    "status": "REFUNDED",
    "refundAmount": 45000,
    "refundedAt": "2026-12-04T02:00:00Z"
  }
}
```

#### 실패

| HTTP 상태 | 에러 코드               | 설명                                                                 |
|-----------|-------------------------|----------------------------------------------------------------------|
| `400`     | `INVALID_INPUT`         | `orderId` 누락, 환불 사유 누락 또는 255자 초과                       |
| `404`     | `ORDER_NOT_FOUND`       | 없거나 다른 회원의 주문                                              |
| `404`     | `PAYMENT_NOT_FOUND`     | 주문의 결제 정보가 없는 경우                                         |
| `409`     | `NOT_REFUNDABLE`        | 환불할 수 없는 주문 (`ORDERED` · `PREPARING`이 아니거나 결제 미완료, 또는 그사이 관리자 상태 변경 · 같은 환불 요청이 먼저 처리됨) |
| `502`     | `PAYMENT_CANCEL_FAILED` | PortOne 결제 취소에 실패한 경우. 주문은 원래 상태로 되돌리고 재고는 변경되지 않음 |

</td>
</tr>
</table>

---

## 웹훅 수신

<table>
<tr>
<td width="1000">

### `POST` /api/payment/webhooks

PortOne이 결제 상태 변경을 서버로 알려 주는 웹훅을 받습니다. 사용자가 아니라 **PortOne 서버가 호출**하는 API이며, 로그인 토큰이 필요 없고 서명으로만 검증합니다.

처리 순서
• 서명을 검증하고, 이미 처리한 웹훅(`webhook-id` 중복)이면 무시합니다.
• 이벤트 종류가 `Transaction.Paid` · `Transaction.Cancelled`가 아니거나, 서버에 없는 결제이면 `IGNORED`로 저장하고 무시합니다.
• `Transaction.Paid`: PortOne에서 결제를 다시 조회해 상태(`PAID`)와 금액을 검증한 뒤, 주문을 `ORDERED`, 결제를 `PAID`로 바꿉니다. 결제 완료 확인 API와 같은 처리를 공유하며, 먼저 처리된 쪽이 있으면 중복 반영하지 않습니다.
• `Transaction.Cancelled`: PortOne에서 취소 상태를 확인하면 이벤트만 `PROCESSED`로 기록합니다. 주문 · 결제 상태는 바꾸지 않습니다.

> 서명 검증 실패 · 중복 웹훅 · 처리 대상이 아닌 웹훅도 `200 OK`로 응답합니다. (재전송을 막기 위함이며, 서버 로그에만 남습니다)

### Request

#### Request Header

| 헤더                | 필수 | 설명                                                |
|---------------------|:----:|-----------------------------------------------------|
| `webhook-id`        |  ✅  | 웹훅 고유 ID (중복 처리 방지 기준). PortOne이 보냄  |
| `webhook-timestamp` |  ✅  | 웹훅 발송 시각. 서명 검증에 사용                    |
| `webhook-signature` |  ✅  | 웹훅 서명. 서버가 웹훅 시크릿으로 검증              |
| `Content-Type`      |  ✅  | `application/json`                                  |

#### Path Variable

없음

#### Query Parameter

없음

#### Request Body

PortOne이 보내는 JSON 원문입니다. 서명 검증에 원문을 그대로 쓰므로 가공하지 않습니다. 서버가 사용하는 필드는 아래와 같습니다.

| 필드             | 타입     | 설명                                                              |
|------------------|----------|-------------------------------------------------------------------|
| `type`           | `string` | 이벤트 종류. `Transaction.Paid`(결제 완료), `Transaction.Cancelled`(결제 취소) |
| `data.paymentId` | `string` | 결제번호 (주문 생성 응답의 `portonePaymentId`)                    |

#### 요청 예시

```bash
curl -X POST http://localhost:8080/api/payment/webhooks \
  -H "Content-Type: application/json" \
  -H "webhook-id: msg_..." \
  -H "webhook-timestamp: 1733300000" \
  -H "webhook-signature: v1,..." \
  -d '{"type": "Transaction.Paid", "data": {"paymentId": "payment-..."}}'
```

### Response

#### 성공 (200 OK)

본문 없음

##### 웹훅 이벤트 처리 상태 (`WebhookEventStatus`)

서버가 웹훅을 DB에 기록할 때 쓰는 상태이며 응답에는 나오지 않습니다.

| 값          | 설명                                       |
|-------------|--------------------------------------------|
| `PROCESSED` | 처리 완료                                  |
| `IGNORED`   | 처리 대상이 아닌 이벤트 · 서버에 없는 결제 |
| `FAILED`    | 처리 실패                                  |

#### 실패

| HTTP 상태 | 에러 코드               | 설명                                                              |
|-----------|-------------------------|-------------------------------------------------------------------|
| `400`     | `PAYMENT_NOT_PAID`      | `Transaction.Paid`인데 PortOne 재조회 결과가 결제 완료 상태가 아닌 경우 |
| `400`     | `AMOUNT_MISMATCH`       | PortOne 결제 금액이 서버에 저장된 금액과 다른 경우                |
| `502`     | `PAYMENT_GATEWAY_ERROR` | PortOne 서버와 통신에 실패한 경우                                 |

</td>
</tr>
</table>

---
