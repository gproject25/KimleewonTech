# User 비즈니스 플로우

회원가입 · 로그인 · 내 정보 · 회원 탈퇴 API의 비즈니스 로직 흐름입니다. 현재 구현 기준입니다.

- 인증 · 권한 · 입력값 검증(`400 INVALID_INPUT`)은 [공통 요청 처리 흐름](../README.md#공통-요청-처리-흐름)을 따르며, 아래 그림은 Controller 검증을 통과한 뒤부터 그립니다.
- 요청 · 응답 필드는 [User API 명세](../../api-spec/domain/user.md)를 참고하세요.

## 목차

1. [회원가입](#회원가입)
2. [로그인](#로그인)
3. [내 정보 조회](#내-정보-조회)
4. [내 정보 변경](#내-정보-변경)
5. [회원 탈퇴](#회원-탈퇴)

---

## 회원가입

`POST /api/auth/signup` · 누구나

```mermaid
flowchart TD
    A[요청] --> B{"이메일이 이미 있는가<br/>(탈퇴 회원 포함)"}
    B -- 있음 --> E1[409 DUPLICATE_EMAIL]
    B -- 없음 --> C[비밀번호 BCrypt 암호화]
    C --> D[User 생성 · 저장]
    D --> OK[201 회원 정보 반환]
```

- 중복 검사는 `existsByEmail`이라 **탈퇴한 회원의 이메일로도 다시 가입할 수 없습니다.**
- 동시에 같은 이메일로 가입하면 DB UNIQUE 제약에 걸려 `409 DATA_INTEGRITY_VIOLATION`이 됩니다.

---

## 로그인

`POST /api/auth/login` · 누구나

```mermaid
flowchart TD
    A[요청] --> B{"탈퇴하지 않은 회원 중<br/>이메일이 일치하는가"}
    B -- 없음 --> E1[401 INVALID_CREDENTIALS]
    B -- 있음 --> C{비밀번호가 일치하는가}
    C -- 불일치 --> E1
    C -- 일치 --> D{"관리자인가<br/>(해제되지 않은 admins 행)"}
    D -- 예 --> T1["관리자 토큰 발급<br/>ROLE_ADMIN + ADMIN_등급"]
    D -- 아니오 --> T2["고객 토큰 발급<br/>ROLE_USER"]
    T1 --> OK["200 accessToken, adminLevel"]
    T2 --> OK2["200 accessToken, adminLevel=null"]
```

- 이메일이 없을 때와 비밀번호가 틀릴 때 같은 에러를 내서 가입 여부를 숨깁니다.
- 토큰의 권한은 **로그인 시점** 값입니다. 이후 관리자 임명 · 해제는 다시 로그인해야 토큰에 반영됩니다.

---

## 내 정보 조회

`GET /api/users/me` · 로그인한 모든 회원

```mermaid
flowchart TD
    A[요청] --> B{"토큰의 회원이<br/>탈퇴하지 않은 회원인가"}
    B -- 아니오 --> E1[404 USER_NOT_FOUND]
    B -- 예 --> OK[200 내 정보 반환]
```

---

## 내 정보 변경

`PATCH /api/users/me` · 로그인한 모든 회원

```mermaid
flowchart TD
    A[요청] --> B{"토큰의 회원이<br/>탈퇴하지 않은 회원인가"}
    B -- 아니오 --> E1[404 USER_NOT_FOUND]
    B -- 예 --> C[전화번호 변경]
    C --> OK[200 변경된 정보 반환]
```

- 현재 변경 가능한 값은 전화번호뿐입니다.

---

## 회원 탈퇴

`DELETE /api/users/me` · 로그인한 모든 회원 · `UserRemoveFacade`

```mermaid
flowchart TD
    A[요청] --> B{"토큰의 회원이<br/>탈퇴하지 않은 회원인가"}
    B -- 아니오 --> E1[404 USER_NOT_FOUND]
    B -- 예 --> C{비밀번호가 일치하는가}
    C -- 불일치 --> E2[400 INVALID_PASSWORD]
    C -- 일치 --> D{관리자인가}
    D -- 예 --> E3[409 CANNOT_DELETE_ADMIN_USER]
    D -- 아니오 --> F{"진행 중인 주문이 있는가<br/>(결제대기 ~ 배송중)"}
    F -- 있음 --> E4[409 ORDER_IN_PROGRESS]
    F -- 없음 --> G["장바구니 항목 전부 삭제<br/>(장바구니가 없으면 건너뜀)"]
    G --> H["소프트 삭제<br/>deleted_at, deleted_by 기록"]
    H --> OK[204 본문 없음]
```

- 장바구니 비우기와 소프트 삭제는 한 트랜잭션입니다. 중간에 실패하면 함께 롤백됩니다.
- 관리자는 먼저 [관리자 해제](admin.md#관리자-해제)를 받아야 탈퇴할 수 있습니다.
- 진행 중인 주문 = `PENDING_PAYMENT`, `ORDERED`, `PREPARING`, `READY_TO_SHIP`, `SHIPPING`
- 이미 발급된 토큰은 만료 전까지 남아 있지만, 이후 회원 조회가 필요한 API에서 `404 USER_NOT_FOUND`가 납니다.
