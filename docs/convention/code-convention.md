# 코드 컨벤션

## 목차

0. [규칙의 큰 그림](#0-규칙의-큰-그림)
1. [Naver 코드 컨벤션](#1-naver-코드-컨벤션)
2. [네이밍](#2-네이밍)
3. [패키지 구조](#3-패키지-구조)
4. [Entity](#4-entity)
5. [DTO](#5-dto)
6. [Service · Repository · Controller](#6-service--repository--controller)
7. [API URL](#7-api-url)
8. [예외 처리](#8-예외-처리)

---

## 0. 규칙의 큰 그림

```
Controller  → 요청 검증(@Valid) + 응답 변환 (공통 응답 형식)
   ↓
Service     → 비즈니스 로직, 트랜잭션, 다른 도메인은 Service 메서드로 호출
   ↓
Repository  → DB 접근 (자기 도메인 것만 사용)
   ↓
Entity      → 상태 변경은 의미 있는 메서드로 (@Setter 금지)

예외        → BusinessException(ErrorCode) → GlobalExceptionHandler → 공통 에러 응답
```

규칙이 없으면 이런 문제가 생깁니다.

| 문제                    | 설명                                                             |
|-------------------------|------------------------------------------------------------------|
| 코드 스타일이 제각각    | 사람마다 이름 · 포맷이 달라 남의 코드를 읽기 어려움              |
| 도메인 경계가 무너짐    | 다른 도메인의 Repository를 직접 써서 수정 영향 범위를 알 수 없음 |
| 엔티티 상태가 불안정    | `@Setter`로 어디서든 값이 바뀌어 상태 변경을 추적할 수 없음      |
| 응답 · 에러 형식 불일치 | API마다 응답이 달라 프론트와 협업 비용이 늘어남                  |

---

## 1. Naver 코드 컨벤션

[Naver 코드 컨벤션](https://bolder-shrimp-6f4.notion.site/Naver-41edf7a8441c80ba841afafb050427ee)을 사용합니다.

---

## 2. 네이밍

### 대상별 규칙

| 대상                | 규칙                               | 예시                                                |
|---------------------|------------------------------------|-----------------------------------------------------|
| 클래스 · 인터페이스 | PascalCase                         | `OrderService`, `OrderRepository`                   |
| 메서드              | camelCase + 동사로 시작            | `createOrder()`, `findOrderList()`, `cancelOrder()` |
| 변수                | camelCase                          | `orderNumber`, `totalAmount`                        |
| 상수 · enum 값      | UPPER_SNAKE_CASE                   | `MAX_QUANTITY`, `PENDING_PAYMENT`                   |
| DTO                 | 도메인 + 동작 + Request / Response | `OrderCreateRequest`, `OrderDetailResponse`         |
| 패키지              | 전부 소문자                        | `com.kimleewontech.order.dto.request`               |
| DB 테이블 · 컬럼    | snake_case, 테이블은 복수형        | `order_items`, `created_at`                         |
| 엔티티              | PascalCase + 단수형                | `Order`, `OrderItem`                                |
| 컨트롤러            | 관리자용은 Admin 접두사            | `OrderController`, `AdminOrderController`           |

### 메서드 접두사

| 동작     | 접두사                                                  | 
|----------|---------------------------------------------------------|
| 조회     | `find`                                                  | 
| 생성     | `create`                                                | 
| 수정     | `update`                                                |
| 삭제     | `remove`                                                | 
| 전체삭제 | `clear`                                                 | 
| 검증     | `validate`                                              | 
| 존재확인 | `exists`                                                | 
| 상태변경 | `complete` / `cancel` / `refund` / `deduct` / `restore` | 
| boolean  | `is` / `has` / `can`                                    |

---

## 3. 패키지 구조

도메인별로 패키지를 나누고, 각 도메인 안에서 계층으로 나눕니다.

```
com.kimleewontech
├── user       
├── product     
├── cart       
├── order       
├── payment     
├── admin       
├── web        
└── common     
```

도메인 안의 구조는 모두 같고, 필요한 패키지만 만듭니다.

```
{domain}
├── controller
├── service
├── repository
├── entity
└── dto
    ├── request
    └── response
```

| 필요할 때만 추가     | 용도                                                  |
|----------------------|-------------------------------------------------------|
| `facade`             | 여러 도메인에 걸친 처리 (회원 탈퇴, 결제 확인 · 환불) |
| `enums`              | 도메인 enum (`OrderStatus`, `ProductStatus` ...)      |
| `dto/info`           | 도메인 간 주고받는 DTO                                |
| `scheduler`          | 주기 작업 (결제대기 주문 자동 만료)                   |
| `gateway` · `config` | 외부 연동 (PortOne API 호출 · 설정)                   |

화면 리소스는 `src/main/resources`의 `templates`(Thymeleaf)와 `static`(JS · CSS · 이미지)에 둡니다.

### 구조 규칙

**1. 필요한 패키지만 만든다**

- 도메인에 없는 계층은 만들지 않습니다.

**2. 관리자 컨트롤러는 `Admin` 접두사를 붙인다**

- 관리자 임명 · 회원 관리 · 주문 조회 및 상태 변경 · 대시보드는 `admin` 패키지에 둡니다. (`AdminController`, `AdminOrderController`)
- 상품 관리는 `product` 패키지에 둡니다. (`AdminProductController`)

**3. 도메인 간 DTO는 `dto/info`에 둔다**

- 서비스 사이에서 주고받는 DTO는 `dto/info`에 두고, 요청 · 응답 DTO와 구분합니다.

---

## 4. Entity

**1. 값은 의미 있는 메서드로 바꾼다**

- `@Setter`, `@Data`를 쓰지 않습니다.
- 상태 변경은 `order.cancel()`, `product.deductStock(qty)`처럼 이름 있는 메서드로 합니다.

**2. 생성은 정적 팩토리 메서드로만 한다**

- 기본 생성자는 protected → `@NoArgsConstructor(access = AccessLevel.PROTECTED)`
- 생성자는 private + `@Builder(access = AccessLevel.PRIVATE)`
- 외부에서는 `create(...)`로만 생성합니다. (`Order.create(user, totalAmount, shippingAddress)`)
- 초기 상태 (예: 주문 상태 `PENDING_PAYMENT`)와 생성 규칙 (예: 주문번호 생성)은 호출하는 쪽이 아니라 `create(...)` 안에서 정합니다.

**3. 공통 필드는 `BaseEntity`를 상속한다**

- 생성 · 수정 · 삭제 시각과 처리자 (`created_at` / `created_by`, `updated_at` / `updated_by`, `deleted_at` / `deleted_by`)가 JPA
  Auditing으로 자동 기록됩니다.

**4. 소프트 삭제는 `BaseEntity`로 처리한다**

- `softDelete(deletedBy)` / `restore()`를 사용합니다.
- 조회할 때 삭제된 데이터를 제외합니다. (예: `findByIdAndDeletedAtIsNull`)

**5. 컬럼과 연관관계 설정**

- enum 컬럼은 `@Enumerated(EnumType.STRING)`만 씁니다. (`ORDINAL` 금지)
- `@ManyToOne`, `@OneToOne`은 `fetch = FetchType.LAZY`
- 양방향 연관관계는 꼭 필요할 때만 사용합니다.

---

## 5. DTO

**1. record 대신 class를 쓴다**

**2. Request는 종류에 맞는 어노테이션을 쓴다**

| 종류                              | 어노테이션                        | 설명                                               |
|-----------------------------------|-----------------------------------|----------------------------------------------------|
| JSON 본문 (POST · PATCH)          | `@Getter` + `@NoArgsConstructor`  | JSON을 객체로 바꿀 때 필요                         |
| 쿼리 파라미터 (GET 검색 · 페이지) | `@Getter` + `@AllArgsConstructor` | setter 없이 생성자로 값을 받음 (`@ModelAttribute`) |

- 쿼리 파라미터 Request는 필드 순서를 바꾸지 않습니다. (생성자 인자 순서가 같이 바뀜)

**3. Request는 컨트롤러에서 검증한다**

- `@NotBlank`, `@NotNull`, `@Min`, `@Email`, `@Size` 등을 쓰고, 컨트롤러에서 `@Valid`를 붙입니다.

**4. Response는 정적 팩토리 메서드로 만든다**

- 엔티티에서 만들 때는 `from(Entity)` (예: `OrderDetailResponse.from(order)`)
- 여러 값을 조합할 때는 `of(...)`

**5. 응답에 넣지 않는 것**

- 엔티티를 그대로 반환하지 않습니다.
- 비밀번호 등 민감 정보는 넣지 않습니다.

---

## 6. Service · Repository · Controller

| 계층       | 역할                                                                                                |
|------------|-----------------------------------------------------------------------------------------------------|
| Service    | 클래스에 `@Transactional(readOnly = true)`, 데이터를 바꾸는 메서드에만 `@Transactional`을 붙입니다. |
| Repository | 자기 도메인의 것만 씁니다.                                                                          |
| Controller | 요청 검증과 응답 변환만 합니다. 비즈니스 로직은 Service에 작성합니다.                               |

**1. 응답 형식은 통일한다**

- `common/response`의 `ApiResponse`를 사용합니다.

**2. 다른 도메인은 Service를 통해 호출한다**

- 다른 도메인의 Repository를 직접 쓰지 않습니다.
- 예: 주문에서 재고를 바꿀 때 `ProductService.deductStock`을 호출합니다.

**3. 다른 사람 도메인의 엔티티는 건드리지 않는다**

- 엔티티 파일을 수정하지 않고, 필요하면 담당자에게 요청합니다.

---

## 7. API URL

**1. `/api`로 시작하고 자원 이름은 복수형으로 쓴다**

- `/api/products`, `/api/orders`

**2. 여러 단어는 kebab-case로 쓴다**

- `/api/customer/orders/{orderId}/shipping-addresses`

**3. 사용자 종류로 경로를 나눈다**

| 구분   | 경로                |
|--------|---------------------|
| 관리자 | `/api/admin/...`    |
| 고객   | `/api/customer/...` |

관리자와 고객이 함께 쓰는 **공통 기능**은 `admin` · `customer`를 붙이지 않습니다.

| 공통 기능 | 경로            |
|-----------|-----------------|
| 인증      | `/api/auth/...` |
| 내 정보   | `/api/users/me` |

**4. 경로 변수는 구체적인 이름을 쓴다**

- `{productId}`, `{orderId}`

**5. 동작은 HTTP 메서드로 구분한다**

| 메서드   | 동작 |
|----------|------|
| `GET`    | 조회 |
| `POST`   | 생성 |
| `PATCH`  | 수정 |
| `DELETE` | 삭제 |

---

## 8. 예외 처리

```
Service / Entity
  └─ throw new BusinessException(ErrorCode.ORDER_NOT_FOUND)
        └─ GlobalExceptionHandler → 공통 에러 응답
```

**1. 예외 클래스는 공통으로 쓴다**

- 도메인마다 만들지 않고 `common/exception`의 `BusinessException` + `ErrorCode`를 씁니다.

**2. 에러는 `ErrorCode`에 정의한다**

- HTTP 상태, 코드, 메시지를 함께 정의합니다. (예: `ErrorCode.ORDER_NOT_FOUND`)

**3. 변환은 `GlobalExceptionHandler`가 한다**

- 던진 예외를 공통 에러 응답으로 바꿉니다. 컨트롤러에서 예외를 직접 변환하지 않습니다.

**4. 남의 주문 · 장바구니는 404로 숨긴다**

- 다른 사람의 주문 · 장바구니에 접근하면 **404**를 던져 존재 여부를 숨깁니다.
