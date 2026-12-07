# Admin 비즈니스 플로우

관리자 · 회원 · 주문 · 매출 관리 API의 비즈니스 로직 흐름입니다. 현재 구현 기준입니다. 관리자 상품 관리는 [Product](product.md)에 있습니다.

- 인증 · 권한 · 입력값 검증(`400 INVALID_INPUT`)은 [공통 요청 처리 흐름](../README.md#공통-요청-처리-흐름)을 따르며, 아래 그림은 Controller 검증을 통과한 뒤부터 그립니다.
- `/api/admin/admins/**`는 `ADMIN_SUPER`만, 나머지 `/api/admin/**`는 `ROLE_ADMIN`이 호출할 수 있습니다.
- 요청 · 응답 필드는 [Admin API 명세](../../api-spec/domain/admin.md)를 참고하세요.

## 목차

1. [관리자 임명](#관리자-임명)
2. [관리자 해제](#관리자-해제)
3. [회원 목록 조회](#회원-목록-조회)
4. [회원 삭제](#회원-삭제)
5. [주문 목록 조회](#주문-목록-조회)
6. [주문 상세 조회](#주문-상세-조회)
7. [주문 상태 변경](#주문-상태-변경)
8. [매출 대시보드 조회](#매출-대시보드-조회)
9. [SUPER 관리자 자동 생성 (앱 시작)](#super-관리자-자동-생성-앱-시작)

---

## 관리자 임명

`POST /api/admin/admins` · `ADMIN_SUPER`

```mermaid
flowchart TD
    A[요청] --> B{"DB 기준으로 로그인한 회원이<br/>해제되지 않은 SUPER인가"}
    B -- 아니오 --> E1[403 ACCESS_DENIED]
    B -- 예 --> C{"임명할 회원이<br/>탈퇴하지 않은 회원인가"}
    C -- 아니오 --> E2[404 USER_NOT_FOUND]
    C -- 예 --> D{"admins 행이 있는가<br/>(해제된 것 포함)"}
    D -- 없음 --> F["Admin 새로 저장"]
    D -- 있음 --> G{"해제된 관리자인가"}
    G -- "아니오: 현재 관리자" --> E3[409 ALREADY_ADMIN]
    G -- 예 --> H["재임명<br/>삭제 표시 해제 · 등급 · 임명 시각 갱신"]
    F --> OK[201 관리자 정보 반환]
    H --> OK
```

- 토큰 권한은 로그인 시점 값이라, 해제되거나 등급이 바뀐 SUPER가 남은 토큰으로 임명하지 못하게 DB에서 한 번 더 확인합니다.
- 회원 한 명당 admins 행은 하나라서, 해제했던 회원은 새 행이 아니라 기존 행을 되살립니다.
- 임명된 회원은 다시 로그인해야 관리자 토큰을 받습니다.

---

## 관리자 해제

`DELETE /api/admin/admins/{userId}` · `ADMIN_SUPER`

```mermaid
flowchart TD
    A[요청] --> B{"자기 자신인가"}
    B -- 예 --> E1[409 CANNOT_REVOKE_SELF]
    B -- 아니오 --> C{"DB 기준으로 로그인한 회원이<br/>해제되지 않은 SUPER인가"}
    C -- 아니오 --> E2[403 ACCESS_DENIED]
    C -- 예 --> D{"대상이 해제되지 않은 관리자인가"}
    D -- 아니오 --> E3[404 ADMIN_NOT_FOUND]
    D -- 예 --> F["소프트 삭제<br/>deleted_at, deleted_by 기록"]
    F --> OK[204 본문 없음]
```

- 자기 자신 해제를 막아 SUPER가 0명이 되는 상황을 줄입니다.
- 해제된 관리자의 기존 토큰은 만료 전까지 남아 있습니다.

---

## 회원 목록 조회

`GET /api/admin/users` · `ROLE_ADMIN`

```mermaid
flowchart TD
    A[요청] --> B["탈퇴하지 않은 회원을<br/>이름 · 이메일 검색 + 페이징 조회"]
    B --> C[이번 페이지 회원 ID 목록]
    C --> D["관리자 등급 한 번에 조회"]
    C --> F["주문 수 · 결제 금액 합계 한 번에 집계<br/>ORDERED ~ DELIVERED 주문만"]
    D --> G["회원마다 응답 변환<br/>주문이 없으면 0, 관리자가 아니면 null"]
    F --> G
    G --> OK[200 회원 목록 + 페이지 정보]
```

- 회원마다 따로 조회하지 않고 페이지 단위로 한 번에 조회합니다. (N+1 방지)
- 결제대기 · 취소 · 만료 · 환불 주문은 집계에서 빠집니다.

---

## 회원 삭제

`DELETE /api/admin/users/{userId}` · `ROLE_ADMIN`

```mermaid
flowchart TD
    A[요청] --> B{"관리자인가"}
    B -- 예 --> E1[409 CANNOT_DELETE_ADMIN_USER]
    B -- 아니오 --> C{"진행 중인 주문이 있는가<br/>(결제대기 ~ 배송중)"}
    C -- 있음 --> E2[409 ORDER_IN_PROGRESS]
    C -- 없음 --> D["장바구니 항목 전부 삭제<br/>(장바구니가 없으면 건너뜀)"]
    D --> F{"탈퇴하지 않은 회원인가"}
    F -- 아니오 --> E3["404 USER_NOT_FOUND<br/>장바구니 삭제도 롤백"]
    F -- 예 --> G["소프트 삭제<br/>deleted_at, deleted_by = 관리자 ID"]
    G --> OK[204 본문 없음]
```

- [회원 탈퇴](user.md#회원-탈퇴)와 같은 조건이지만 비밀번호는 확인하지 않습니다.
- 회원 존재 확인이 마지막이라, 없는 회원이어도 앞의 검사를 먼저 거친 뒤 404가 납니다. 한 트랜잭션이라 데이터는 바뀌지 않습니다.

---

## 주문 목록 조회

`GET /api/admin/orders` · `ROLE_ADMIN`

```mermaid
flowchart TD
    A[요청] --> B["검색어 특수문자 이스케이프"]
    B --> C["전체 주문을 주문번호 · 회원 이메일 검색<br/>+ 상태 필터 + 페이징 조회"]
    C --> D["주문마다 다음 단계 상태(nextStatus) 계산<br/>(바꿀 수 없으면 null)"]
    D --> OK[200 주문 목록 + 페이지 정보]
```

---

## 주문 상세 조회

`GET /api/admin/orders/{orderId}` · `ROLE_ADMIN`

```mermaid
flowchart TD
    A[요청] --> B{"주문이 있는가<br/>(회원 상관없이)"}
    B -- 없음 --> E1[404 ORDER_NOT_FOUND]
    B -- 있음 --> C["주문 상품 조회 (상품 ID 순)"]
    C --> D["주문한 회원 조회<br/>(탈퇴 회원 포함)"]
    D --> F["결제 정보 조회 (없으면 null)"]
    F --> G["환불 정보 조회 (없으면 null)"]
    G --> OK[200 주문 · 회원 · 결제 · 환불 정보 반환]
```

---

## 주문 상태 변경

`PATCH /api/admin/orders/{orderId}/status` · `ROLE_ADMIN`

```mermaid
flowchart TD
    A[요청] --> B{"주문이 있는가"}
    B -- 없음 --> E1[404 ORDER_NOT_FOUND]
    B -- 있음 --> C{"현재 상태의 다음 단계가 있는가"}
    C -- "없음: PENDING_PAYMENT · DELIVERED<br/>CANCELLED · EXPIRED<br/>REFUND_REQUESTED · REFUNDED" --> E2[409 ORDER_STATUS_NOT_UPDATABLE]
    C -- 있음 --> D{"조건부 UPDATE<br/>조회한 상태일 때만 한 단계 진행"}
    D -- "0건: 그사이 환불 등으로 상태가 바뀜" --> E3[409 ORDER_STATUS_CHANGED]
    D -- 1건 --> OK[200 변경된 상태 반환]
```

- 요청 본문 없이 다음 단계로만 진행합니다. 건너뛰거나 되돌릴 수 없습니다.
- 조건부 UPDATE(`updateStatusIfCurrent`)라서 같은 주문에 고객 환불이 동시에 들어와도 먼저 바꾼 쪽만 성공합니다.

---

## 매출 대시보드 조회

`GET /api/admin/dashboards?from=&to=` · `ROLE_ADMIN`

```mermaid
flowchart TD
    A[요청] --> B{"from ≤ to 이고<br/>기간이 1년 이내인가"}
    B -- 아니오 --> E1[400 DASHBOARD_PERIOD_INVALID]
    B -- 예 --> C["KST 날짜 → UTC 시각 변환<br/>from 0시 이상 ~ to 다음 날 0시 미만"]
    C --> D["기간 합계<br/>결제: paid_at 기준 · 환불: refunded_at 기준"]
    C --> F["날짜별 결제 · 환불 합계<br/>(주문이 있는 날만)"]
    F --> G["결제 날짜와 환불 날짜를 합쳐<br/>from ~ to 하루씩 채우기 (없는 날 0)"]
    D --> H["매출 = 결제 − 환불"]
    G --> H
    H --> OK[200 기간 합계 + 날짜별 매출]
```

- 결제 후 환불된 주문은 결제한 날에 +, 환불한 날에 − 로 잡힙니다.

---

## SUPER 관리자 자동 생성 (앱 시작)

API가 아니라 앱이 뜰 때 `AdminSeedRunner`(`ApplicationRunner`)가 실행합니다.

```mermaid
flowchart TD
    S[앱 시작] --> A{"admin.seed 설정<br/>(이름 · 이메일 · 비밀번호 · 전화번호)이 있는가"}
    A -- 없음 --> W1["경고 로그<br/>SUPER를 만들지 않음"]
    A -- 있음 --> B{"해제되지 않은 SUPER 관리자가<br/>이미 있는가"}
    B -- 예 --> I1["정보 로그<br/>건너뜀"]
    B -- 아니오 --> C["[트랜잭션 시작]<br/>회원가입 로직으로 회원 생성<br/>(이메일 중복 확인 · BCrypt 암호화)"]
    C -- "이메일 중복" --> W2["트랜잭션 롤백<br/>경고 로그, 앱은 계속 시작"]
    C -- 성공 --> D["SUPER 등급으로 Admin 저장"]
    D -- 실패 --> X["트랜잭션 롤백<br/>앱 시작 실패"]
    D -- 성공 --> OK["커밋<br/>정보 로그"]
```

- 재시작해도 SUPER가 이미 있으면 건너뛰어 중복 생성되지 않습니다.
- 회원 생성과 관리자 저장은 한 트랜잭션입니다. 하나라도 실패하면 둘 다 취소됩니다.
- 이메일 중복 예외는 트랜잭션 밖에서 잡습니다. 안에서 잡으면 롤백 표시 때문에 커밋할 때 앱 시작이 실패합니다.
