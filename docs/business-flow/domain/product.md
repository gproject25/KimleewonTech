# Product 비즈니스 플로우

고객 상품 조회 · 관리자 상품 관리 API의 비즈니스 로직 흐름입니다. 현재 구현 기준입니다.

- 인증 · 권한 · 입력값 검증(`400 INVALID_INPUT`)은 [공통 요청 처리 흐름](../README.md#공통-요청-처리-흐름)을 따르며, 아래 그림은 Controller 검증을 통과한 뒤부터 그립니다.
- 요청 · 응답 필드는 [Product API 명세](../../api-spec/domain/product.md)를 참고하세요.

## 목차

1. [상품 상태 규칙](#상품-상태-규칙)
2. [고객 상품 목록 조회](#고객-상품-목록-조회)
3. [고객 상품 상세 조회](#고객-상품-상세-조회)
4. [상품 등록](#상품-등록)
5. [관리자 상품 목록 조회](#관리자-상품-목록-조회)
6. [상품 정보 수정](#상품-정보-수정)
7. [상품 재고 변경](#상품-재고-변경)
8. [상품 상태 변경](#상품-상태-변경)
9. [상품 삭제](#상품-삭제)

---

## 상품 상태 규칙

| 상태           | 고객 목록 | 고객 상세 | 장바구니 담기 | 주문(재고 차감) |
|----------------|:---------:|:---------:|:-------------:|:---------------:|
| `ON_SALE`      |     O     |     O     |       O       |        O        |
| `SOLDOUT`      | O (품절)  |     O     |       X       |        X        |
| `DISCONTINUED` |     X     |     X     |       X       |        X        |
| 삭제됨         |     X     |     X     |       X       |        X        |

상태는 관리자 변경 외에도 재고에 따라 자동으로 바뀝니다.

| 언제                    | 자동 변경                                                        |
|-------------------------|------------------------------------------------------------------|
| 주문 생성으로 재고 0    | `ON_SALE` → `SOLDOUT`                                            |
| 취소 · 만료 · 환불로 재고 복구 | `SOLDOUT` → `ON_SALE`                                     |
| 관리자 재고 변경        | 재고 0이면 `SOLDOUT`, 1 이상이면 `ON_SALE` (`DISCONTINUED`는 유지) |
| 관리자 상태 변경        | 재고 0인데 `ON_SALE`로 바꾸면 `SOLDOUT`으로 저장                 |

---

## 고객 상품 목록 조회

`GET /api/customer/products` · 누구나

```mermaid
flowchart TD
    A[요청] --> B["검색어 특수문자 이스케이프<br/>(%, _ 를 글자 그대로)"]
    B --> C["삭제되지 않은 ON_SALE · SOLDOUT 상품을<br/>상품명 검색 · 정렬 · 페이징 조회"]
    C --> OK["200 상품 목록 + 페이지 정보<br/>(SOLDOUT이면 soldOut=true)"]
```

---

## 고객 상품 상세 조회

`GET /api/customer/products/{productId}` · 누구나

```mermaid
flowchart TD
    A[요청] --> B{"삭제되지 않은 상품이 있는가"}
    B -- 없음 --> E1[404 PRODUCT_NOT_FOUND]
    B -- 있음 --> C{DISCONTINUED인가}
    C -- 예 --> E1
    C -- 아니오 --> OK[200 상품 상세 반환]
```

---

## 상품 등록

`POST /api/admin/products` · `ROLE_ADMIN` · `multipart/form-data`

```mermaid
flowchart TD
    A[요청] --> B{이미지 파일이 있는가}
    B -- 있음 --> C["이미지 업로드<br/>(트랜잭션 밖)"]
    C -- 실패 --> E1[502 IMAGE_UPLOAD_FAILED]
    C -- 성공 --> D
    B -- 없음 --> D{"[트랜잭션 시작]<br/>로그인한 회원이<br/>해제되지 않은 관리자인가"}
    D -- 아니오 --> E2[404 ADMIN_NOT_FOUND]
    D -- 예 --> F[Product 생성 · 저장]
    F -- 성공 --> OK[201 등록된 상품 반환]
    F -- 실패 --> R
    E2 --> R["업로드한 이미지가 있으면 삭제<br/>원래 예외 그대로 응답"]
```

- 10MB를 넘는 파일은 Controller 전에 막혀 `413 IMAGE_TOO_LARGE`가 됩니다.
- 이미지를 먼저 올리고 DB는 짧은 트랜잭션으로 저장합니다. 저장이 실패하면 업로드한 이미지를 지워 저장소에 고아 파일이 남지 않게 합니다.

---

## 관리자 상품 목록 조회

`GET /api/admin/products` · `ROLE_ADMIN`

```mermaid
flowchart TD
    A[요청] --> B["검색어 특수문자 이스케이프"]
    B --> C["삭제되지 않은 상품을<br/>상품명 · 재고 이하(stockLte) · 상태 조건으로<br/>정렬 · 페이징 조회"]
    C --> OK[200 상품 목록 + 페이지 정보]
```

- 고객 목록과 달리 `DISCONTINUED` 상품도 포함합니다. 조건을 보내지 않으면 전체입니다.

---

## 상품 정보 수정

`PATCH /api/admin/products/{productId}` · `ROLE_ADMIN` · `multipart/form-data`

```mermaid
flowchart TD
    A[요청] --> B{재고 값을 보냈는가}
    B -- 예 --> E1[400 STOCK_NOT_ALLOWED]
    B -- 아니오 --> C{"삭제되지 않은 상품이 있는가<br/>(업로드 전 확인)"}
    C -- 없음 --> E2[404 PRODUCT_NOT_FOUND]
    C -- 있음 --> D{새 이미지가 있는가}
    D -- 있음 --> U["새 이미지 업로드<br/>(트랜잭션 밖)"]
    U -- 실패 --> E3[502 IMAGE_UPLOAD_FAILED]
    U -- 성공 --> F
    D -- 없음 --> F["[트랜잭션 시작]<br/>상품 다시 조회"]
    F --> G["보낸 값만 변경<br/>이름 · 가격 · 설명"]
    G -- "가격 < 0" --> E4[400 INVALID_PRODUCT_PRICE]
    G --> H{새 이미지가 있는가}
    H -- 있음 --> I["이미지 URL 교체<br/>기존 이미지가 있으면 삭제 이벤트 발행"]
    H -- 없음 --> OK[200 수정된 상품 반환]
    I --> OK
    OK -.-> J["커밋 후 기존 이미지 삭제<br/>(AFTER_COMMIT 리스너)"]
    E4 -.-> R["트랜잭션 실패 시<br/>방금 올린 새 이미지 삭제"]
```

- 재고는 [상품 재고 변경](#상품-재고-변경) API로만 바꿉니다.
- 기존 이미지는 커밋이 성공한 뒤에만 지웁니다. 롤백되면 기존 이미지가 그대로 남습니다.

---

## 상품 재고 변경

`PATCH /api/admin/products/{productId}/stocks` · `ROLE_ADMIN`

```mermaid
flowchart TD
    A[요청] --> B{"삭제되지 않은 상품이 있는가"}
    B -- 없음 --> E1[404 PRODUCT_NOT_FOUND]
    B -- 있음 --> C{"재고가 0 이상인가"}
    C -- 아니오 --> E2[400 INVALID_PRODUCT_STOCK]
    C -- 예 --> D[재고 변경]
    D --> F{DISCONTINUED인가}
    F -- 예 --> OK[200 변경된 상품 반환]
    F -- 아니오 --> G{"재고 = 0 ?"}
    G -- 예 --> H[SOLDOUT]
    G -- 아니오 --> I[ON_SALE]
    H --> OK
    I --> OK
```

---

## 상품 상태 변경

`PATCH /api/admin/products/{productId}/statuses` · `ROLE_ADMIN`

```mermaid
flowchart TD
    A[요청] --> B["조건부 UPDATE<br/>삭제되지 않은 상품만<br/>ON_SALE 요청 + 재고 0이면 SOLDOUT으로 저장"]
    B --> C{"바뀐 행 수 = 0 ?"}
    C -- 예 --> E1[404 PRODUCT_NOT_FOUND]
    C -- 아니오 --> D[변경된 상품 조회]
    D --> F{DISCONTINUED인가}
    F -- 예 --> G["모든 회원의 장바구니에서<br/>이 상품 항목 삭제"]
    F -- 아니오 --> OK[200 변경된 상품 반환]
    G --> OK
```

- 조회 후 수정이 아니라 UPDATE 한 번으로 바꿔서, 주문의 재고 차감과 겹쳐도 재고 0인 상품이 `ON_SALE`로 남지 않습니다.
- 상태 변경과 장바구니 정리는 한 트랜잭션입니다.

---

## 상품 삭제

`DELETE /api/admin/products/{productId}` · `ROLE_ADMIN`

```mermaid
flowchart TD
    A[요청] --> B{"삭제되지 않은 상품이 있는가"}
    B -- 없음 --> E1[404 PRODUCT_NOT_FOUND]
    B -- 있음 --> C["소프트 삭제<br/>deleted_at, deleted_by 기록"]
    C --> D["모든 회원의 장바구니에서<br/>이 상품 항목 삭제"]
    D --> OK[204 본문 없음]
```

- 이미 주문된 상품은 주문 항목에 상품명 · 가격 스냅샷이 남아 있어 주문 조회에 영향이 없습니다.
- 소프트 삭제된 상품도 취소 · 만료 · 환불 시 재고 복구 대상입니다.
