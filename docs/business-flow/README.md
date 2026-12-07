# 비즈니스 플로우

API별 비즈니스 로직의 분기와 조건 (검증, 에러, 상태 변화)을 정리한 문서입니다. 현재 구현 기준입니다.

- 요청·응답 필드는 [API 명세](../api-spec/README.md)를 참고하세요.
- 결제 · 주문 흐름은 호출 순서 중심으로 [주문 · 결제 시퀀스](../sequence/README.md)에 따로 정리되어 있습니다.

## 목차

1. [도메인별 문서](#도메인별-문서)
2. [공통 요청 처리 흐름](#공통-요청-처리-흐름)
3. [인증 · 권한](#인증--권한)
4. [공통 응답](#공통-응답)
5. [주문 상태 전이](#주문-상태-전이)

---

## 도메인별 문서

| 도메인  | 내용                                                | 문서                                                                         |
|---------|-----------------------------------------------------|------------------------------------------------------------------------------|
| user    | 회원가입 · 로그인 · 내 정보 · 회원 탈퇴             | [User](domain/user.md)                                                       |
| product | 고객 상품 조회 · 관리자 상품 관리                   | [Product](domain/product.md)                                                 |
| cart    | 장바구니                                            | [Cart](domain/cart.md)                                                       |
| order   | 주문 생성 · 조회 · 배송지 변경 · 취소 · 만료        | [Order](domain/order.md) · [주문 시퀀스](../sequence/README.md)         |
| payment | 결제 확인 · 환불 · 웹훅                             | [Payment](domain/payment.md) · [결제 시퀀스](../sequence/README.md) |
| admin   | 관리자 · 회원 · 주문 · 매출 관리 · SUPER 생성       | [Admin](domain/admin.md)                                                     |
| common  | 인증 · 권한 · 예외 처리 · 감사 필드 · 이미지 저장소 | [Common](domain/common.md)                                                   |

---

## 공통 요청 처리 흐름

모든 API 요청은 아래 순서로 처리됩니다.

```mermaid
flowchart TD
    REQ[요청] --> HDR{Authorization 헤더에<br/>Bearer 토큰이 있는가}
    HDR -- 없음 --> AUTHZ
    HDR -- 있음 --> VALID{서명 · 만료가 유효한가}
VALID -- 유효 --> CTX[토큰의 회원 정보를<br/>SecurityContext에 저장]
VALID -- 무효 --> MARK[요청에 INVALID_TOKEN 표시만 하고 계속 진행]
CTX --> AUTHZ
MARK --> AUTHZ

AUTHZ{URL별 권한 검사<br/>SecurityFilterChain}
AUTHZ -- 인증 안 됨 --> E401[401<br/>토큰이 무효였으면 INVALID_TOKEN<br/>아니면 USER_UNAUTHORIZED]
AUTHZ -- 인증됐지만 권한 부족 --> E403[403 ACCESS_DENIED]
AUTHZ -- 통과 --> CTRL[Controller<br/>Bean Validation]

CTRL -- 입력값 오류 --> E400[400 INVALID_INPUT<br/>validationErrors 포함]
CTRL --> SVC[Service · Facade<br/>비즈니스 로직]
SVC -- BusinessException --> ERR[GlobalExceptionHandler<br/>ErrorCode → 에러 응답]
SVC -- DB 무결성 위반 --> E409[409 DATA_INTEGRITY_VIOLATION]
SVC -- 성공 --> OK[ApiResponse code=SUCCESS]
```

- 토큰이 무효여도 필터에서 바로 응답하지 않습니다. 표시만 해 두고, 인증이 필요한 URL에서 막힐 때 401로 응답합니다. 그래서 공개 API (`permitAll`)는 만료된 토큰을 보내도 정상 처리됩니다.
- 세션을 쓰지 않습니다 (STATELESS). 요청마다 토큰을 검증합니다.

---

## 인증 · 권한

| 역할 / 권한     | 설명                                   |
|-----------------|----------------------------------------|
| `ROLE_USER`     | 고객                                   |
| `ROLE_ADMIN`    | 관리자 (`MANAGER`, `SUPER` 모두)       |
| `ADMIN_MANAGER` | 일반 관리자 (`ROLE_ADMIN`과 함께 부여) |
| `ADMIN_SUPER`   | 슈퍼 관리자 (`ROLE_ADMIN`과 함께 부여) |

| URL                                                          | 접근                        |
|--------------------------------------------------------------|-----------------------------|
| 화면(Thymeleaf), 정적 파일, `/error`, `GET /actuator/health` | 누구나                      |
| `POST /api/auth/signup`, `POST /api/auth/login`              | 누구나                      |
| `GET /api/customer/products/**`                              | 누구나                      |
| `POST /api/payment/webhooks`                                 | 누구나 (서명 검증으로 보호) |
| `/api/customer/carts/**`, `/orders/**`, `/payments/**`       | `ROLE_USER`만               |
| `/api/admin/admins/**`                                       | `ADMIN_SUPER`만             |
| `/api/admin/**` (위 제외)                                    | `ROLE_ADMIN`                |
| 그 외 (`/api/users/me` 등)                                   | 로그인한 모든 회원          |

- 고객 API (`/api/customer/carts·orders·payments`)는 `ROLE_USER`만 열려 있어서 **관리자 토큰으로는 호출할 수 없습니다.**
- 관리자 임명 · 해제 (`/api/admin/admins/**`)는 슈퍼 관리자만 가능합니다.

---

## 공통 응답

모든 API는 `ApiResponse` 형식으로 응답합니다. (본문 없는 응답 제외, 웹훅은 본문 없이 200)

| 구분 | 필드                                                                                     |
|------|------------------------------------------------------------------------------------------|
| 성공 | `code`(항상 `SUCCESS`), `status`, `timestamp`, `data`                                    |
| 실패 | `code`(에러 코드), `message`, `status`, `timestamp`, 입력값 오류일 때 `validationErrors` |

에러 코드 전체는 [API 명세](../api-spec/README.md#에러-코드-전체)를 참고하세요.

---

## 주문 상태 전이

주문 상태는 아래 규칙으로만 바뀝니다. 주문, 결제, 관리자 문서가 모두 이 그림을 기준으로 합니다.

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT: 주문 생성
    PENDING_PAYMENT --> ORDERED: 결제 확인 · 웹훅
    PENDING_PAYMENT --> CANCELLED: 고객 주문 취소
    PENDING_PAYMENT --> EXPIRED: 30분 경과 (스케줄러)
    ORDERED --> PREPARING: 관리자 상태 변경
    PREPARING --> READY_TO_SHIP: 관리자 상태 변경
    READY_TO_SHIP --> SHIPPING: 관리자 상태 변경
    SHIPPING --> DELIVERED: 관리자 상태 변경
    ORDERED --> REFUND_REQUESTED: 환불 요청 (환불 선점)
    PREPARING --> REFUND_REQUESTED: 환불 요청 (환불 선점)
    REFUND_REQUESTED --> REFUNDED: PortOne 취소 성공
    REFUND_REQUESTED --> ORDERED: PortOne 취소 실패 (원래 상태로)
    REFUND_REQUESTED --> PREPARING: PortOne 취소 실패 (원래 상태로)
    CANCELLED --> [*]
    EXPIRED --> [*]
    DELIVERED --> [*]
    REFUNDED --> [*]
```

| 상태              | 의미          |
|-------------------|---------------|
| `PENDING_PAYMENT` | 결제대기      |
| `ORDERED`         | 주문완료      |
| `PREPARING`       | 상품준비중    |
| `READY_TO_SHIP`   | 배송준비중    |
| `SHIPPING`        | 배송중        |
| `DELIVERED`       | 배송완료      |
| `REFUND_REQUESTED`| 환불처리중 (PortOne 취소 진행 중) |
| `REFUNDED`        | 환불완료      |
| `CANCELLED`       | 주문취소      |
| `EXPIRED`         | 결제기한 만료 |

### 상태별 가능한 동작

| 상태                                 | 주문 취소 | 환불 | 배송지 변경 |   관리자 다음 단계    |
|--------------------------------------|:---------:|:----:|:-----------:|:---------------------:|
| `PENDING_PAYMENT`                    |     O     |  X   |      O      |           X           |
| `ORDERED`                            |     X     |  O   |      O      |   O (→ `PREPARING`)   |
| `PREPARING`                          |     X     |  O   |      O      | O (→ `READY_TO_SHIP`) |
| `READY_TO_SHIP`                      |     X     |  X   |      X      |   O (→ `SHIPPING`)    |
| `SHIPPING`                           |     X     |  X   |      X      |   O (→ `DELIVERED`)   |
| `DELIVERED`                          |     X     |  X   |      X      |           X           |
| `REFUND_REQUESTED`                   |     X     |  X   |      X      |           X           |
| `REFUNDED` · `CANCELLED` · `EXPIRED` |     X     |  X   |      X      |           X           |

- 주문 상세 응답의 `cancellable`, `refundable`, `addressEditable`은 이 표와 같은 규칙입니다. (`Order.isCancellable()`, `isRefundable()`,
  `isAddressEditable()`)
- 관리자 상태 변경은 **한 단계씩만** 가능합니다. 건너뛰거나 되돌릴 수 없습니다. (`OrderStatus.findNextStatus()`)

### 상태가 바뀔 때 함께 일어나는 일

| 전이                                 | 함께 처리되는 것                                                                       |
|--------------------------------------|----------------------------------------------------------------------------------------|
| 주문 생성 → `PENDING_PAYMENT`        | 재고 차감, 결제 `READY` 생성, 장바구니 항목 삭제                                       |
| `PENDING_PAYMENT` → `ORDERED`        | 결제 `READY` → `PAID`, 결제 시각(`paidAt`) 기록                                        |
| `PENDING_PAYMENT` → `CANCELLED`      | 재고 복구, 결제 `READY` → `CANCELLED`, 취소 시각 기록                                  |
| `PENDING_PAYMENT` → `EXPIRED`        | 재고 복구, 결제 `READY` → `CANCELLED`, 취소 시각 기록                                  |
| `ORDERED` · `PREPARING` → `REFUND_REQUESTED` | 환불 선점 (조건부 UPDATE). 이후 PortOne 결제 취소 요청 |
| `REFUND_REQUESTED` → `REFUNDED`      | 재고 복구, 결제 `PAID` → `REFUNDED`, 환불 이력 저장, 환불 시각 기록 |
| `REFUND_REQUESTED` → 원래 상태       | PortOne 취소 실패 시 되돌림 (조건부 UPDATE)                                            |

- 결제 확인 · 웹훅 · 만료 스케줄러 · 고객 취소 · 배송지 변경은 **조건부 UPDATE**(현재 상태가 기대한 상태일 때만 변경)로 처리합니다. 서로 동시에 와도 먼저 바꾼 쪽만 성공하고, 재고가 두 번
  복구되지 않습니다.
- 환불 선점과 관리자 상태 변경도 **조건부 UPDATE**(`OrderRepository.updateStatusIfCurrent`)로 처리합니다. 둘이 동시에 오면 먼저 바꾼 쪽만 성공하고,
  늦은 환불은 409 `NOT_REFUNDABLE`(PortOne 호출 전), 늦은 관리자 변경은 409 `ORDER_STATUS_CHANGED`로 응답합니다.
- 만료 스케줄러는 이전 실행이 끝난 뒤 1분마다 실행하며, 생성 후 30분이 지난 `PENDING_PAYMENT` 주문을 처리합니다. 주문마다 따로 트랜잭션을 잡아 한 건이 실패해도 나머지에 영향을 주지 않습니다.
