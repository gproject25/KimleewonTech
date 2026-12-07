# Common 비즈니스 플로우

모든 도메인이 함께 쓰는 공용 모듈(인증 · 권한 · 예외 처리 · 감사 필드 · 이미지 저장소)의 처리 흐름입니다. 현재 구현 기준입니다.

- 요청 전체 흐름의 요약은 [공통 요청 처리 흐름](../README.md#공통-요청-처리-흐름)에 있습니다. 이 문서는 각 단계를 자세히 나눠 그립니다.
- 공통 응답 형식과 에러 코드 전체는 [API 명세](../../api-spec/README.md)를 참고하세요.

## 목차

1. [JWT 인증 필터](#jwt-인증-필터)
2. [URL 권한 검사](#url-권한-검사)
3. [예외 처리 · 에러 응답](#예외-처리--에러-응답)
4. [감사 필드 채우기](#감사-필드-채우기)
5. [이미지 업로드](#이미지-업로드)
6. [이미지 삭제](#이미지-삭제)

---

## JWT 인증 필터

`JwtAuthFilter` · 모든 요청에 한 번씩 실행

```mermaid
flowchart TD
    A[요청] --> B{"Authorization 헤더가<br/>Bearer 로 시작하는가"}
    B -- 아니오 --> N[인증 정보 없이 다음 필터로]
    B -- 예 --> C{"서명 · 만료가 유효한가"}
    C -- 아니오 --> D["요청에 authError = INVALID_TOKEN 표시<br/>(여기서 응답하지 않음)"]
    D --> N
    C -- 예 --> E["토큰에서 회원 ID · role · adminLevel 꺼내기"]
    E --> F{"role = ADMIN ?"}
    F -- 예 --> G["권한: ROLE_ADMIN + ADMIN_SUPER 또는 ADMIN_MANAGER"]
    F -- 아니오 --> H["권한: ROLE_USER"]
    G --> I["SecurityContext에 AuthMember 저장"]
    H --> I
    I --> N2[다음 필터로]
```

- 토큰이 무효여도 필터는 응답하지 않습니다. 공개 API는 만료된 토큰을 보내도 정상 처리됩니다.
- 토큰의 권한은 로그인 시점 값입니다. DB를 다시 보지 않으므로, 탈퇴 · 관리자 해제 후에도 토큰 만료 전까지는 이 단계를 통과합니다. (서비스에서 회원 · 관리자를 다시 확인하는 API만 막힙니다.)

---

## URL 권한 검사

`SecurityConfig` · 세션 없음 (STATELESS)

```mermaid
flowchart TD
    A[필터 통과] --> B{"공개 URL인가<br/>화면 · 정적 파일 · /error · health<br/>회원가입 · 로그인 · 고객 상품 조회 · 웹훅"}
    B -- 예 --> OK[Controller로]
    B -- 아니오 --> C{"인증됐는가"}
    C -- 아니오 --> D{"authError 표시가 있는가"}
    D -- 예 --> E1[401 INVALID_TOKEN]
    D -- 아니오 --> E2[401 USER_UNAUTHORIZED]
    C -- 예 --> F{"URL에 필요한 권한이 있는가<br/>고객 API: ROLE_USER<br/>/api/admin/admins/**: ADMIN_SUPER<br/>/api/admin/**: ROLE_ADMIN<br/>그 외: 로그인만"}
    F -- 아니오 --> E3[403 ACCESS_DENIED]
    F -- 예 --> OK
```

- 401 · 403은 Controller까지 가지 않고 필터 단계에서 `ApiResponse.error` 형식으로 바로 응답하며, 경고 로그를 남깁니다.
- 관리자 토큰은 `ROLE_USER`가 없어 고객 장바구니 · 주문 · 결제 API를 호출할 수 없습니다.
- 권한 표는 [인증 · 권한](../README.md#인증--권한)을 참고하세요.

---

## 예외 처리 · 에러 응답

`GlobalExceptionHandler` · Controller 이후에 던져진 예외를 에러 응답으로 바꿉니다.

```mermaid
flowchart TD
    A[예외 발생] --> B{예외 종류}
    B -- "본문 파싱 실패 · 타입 불일치<br/>필수 파라미터 없음 · Content-Type 오류" --> E1[400 REQUEST_FORMAT_INVALID]
    B -- "Bean Validation 실패<br/>(@Valid · 메서드 검증 · 제약 위반)" --> E2["400 INVALID_INPUT<br/>+ validationErrors 필드별 메시지"]
    B -- "없는 URL" --> E3[404 REQUEST_URL_INVALID]
    B -- "지원하지 않는 HTTP 메서드" --> E4[405 METHOD_NOT_ALLOWED]
    B -- BusinessException --> E5["ErrorCode의 상태 · 코드 · 메시지"]
    B -- "DB 무결성 위반" --> E6[409 DATA_INTEGRITY_VIOLATION]
    B -- "메서드 보안 거부" --> E7[403 ACCESS_DENIED]
    B -- "업로드 크기 초과" --> E8[413 IMAGE_TOO_LARGE]
    B -- "그 밖의 모든 예외" --> E9["500 INTERNAL_ERROR<br/>error 로그 + 스택 트레이스"]
```

- 예상 가능한 예외는 warn 로그, 예상 못 한 예외는 error 로그를 남깁니다.
- 500 응답에는 내부 예외 메시지를 담지 않습니다.

---

## 감사 필드 채우기

`PersistenceConfig.auditorAware` · 엔티티 저장 · 수정 시 `created_by`, `updated_by`를 채웁니다.

```mermaid
flowchart TD
    A[엔티티 저장 · 수정] --> B{"SecurityContext에<br/>AuthMember가 있는가"}
    B -- 예 --> C["로그인한 회원 ID 기록"]
    B -- 아니오 --> D["NULL 기록<br/>(회원가입, 앱 시작 시 SUPER 생성, 스케줄러, 웹훅)"]
```

- 소프트 삭제의 `deleted_by`도 같은 값을 씁니다. ([회원 탈퇴](user.md#회원-탈퇴), [회원 삭제](admin.md#회원-삭제))

---

## 이미지 업로드

`ImageStorage.upload` · [상품 등록](product.md#상품-등록) · [상품 정보 수정](product.md#상품-정보-수정)에서 호출

```mermaid
flowchart TD
    A[업로드 요청] --> B{프로필}
    B -- "prod 외 (local 등)" --> L["파일을 저장하지 않고<br/>고정 시드 이미지 URL 반환"]
    B -- prod --> C{"Content-Type이<br/>jpeg · png · webp인가"}
    C -- 아니오 --> E1[400 INVALID_INPUT]
    C -- 예 --> D["S3 key 생성<br/>products/uploads/UUID.확장자"]
    D --> F["S3 업로드<br/>(Content-Type 메타데이터 포함)"]
    F -- 실패 --> E2[502 IMAGE_UPLOAD_FAILED]
    F -- 성공 --> OK["CloudFront URL 반환"]
```

- 파일 이름은 클라이언트 값을 쓰지 않고 UUID로 만듭니다.
- 형식 검증은 요청 DTO에서 먼저 하고, 저장소는 DTO를 거치지 않은 호출만 한 번 더 막습니다.

---

## 이미지 삭제

`ImageStorage.delete` · 이미지 교체 후(커밋 후) · 상품 저장 실패 시 호출

```mermaid
flowchart TD
    A[삭제 요청] --> B{프로필}
    B -- "prod 외" --> L[로그만 남기고 끝]
    B -- prod --> C{"업로드 API로 올린 URL인가<br/>baseUrl/products/uploads/ 로 시작"}
    C -- 아니오 --> S["삭제하지 않음<br/>(시드 이미지 · 외부 URL 보호)"]
    C -- 예 --> D[S3 객체 삭제]
    D -- 실패 --> W["경고 로그만 남김<br/>(요청은 성공 처리, S3에 파일만 남음)"]
    D -- 성공 --> OK[끝]
```
