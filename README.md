<p align="center">
  <img src="docs/images/kimleewonlogo.svg" alt="KimleewonTech" width="700" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white" alt="Java" />
  <img src="https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?logo=springboot&logoColor=white" alt="Spring_Boot" />
  <img src="https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white" alt="MySQL" />
  <img src="https://img.shields.io/badge/-JWT-000000?logo=jsonwebtokens&logoColor=white" alt="JWT" />
  <img src="https://img.shields.io/badge/-Docker-2496ED?logo=docker&logoColor=white" alt="Docker" />
  <img src="https://img.shields.io/badge/AWS-S3-232F3E?logo=amazonwebservices&logoColor=white" alt="AWS" />
</p>

## 목차

1. [프로젝트 소개](#프로젝트-소개)
2. [팀원 소개](#팀원-소개)
3. [기술 스택](#기술-스택)
4. [주요 기능](#주요-기능)
5. [아키텍처](#아키텍처)
6. [주문 · 결제 상태 흐름](#주문--결제-상태-흐름)
7. [핵심 기술적 의사결정](#핵심-기술적-의사결정)
8. [AI Agent 활용](#AI-Agent-활용)
9. [실행 방법](#실행-방법)
10. [문서](#문서)
    - [ADR](./docs/adr/README.md) · [트러블슈팅](./docs/troubleshooting/README.md) · [API 명세](./docs/api-spec/README.md) · [테이블 명세](./docs/table-spec/table-spec.md)
    - [컨벤션](./docs/convention/README.md) · [비즈니스 플로우](./docs/business-flow/README.md) · [시퀀스](./docs/sequence/README.md) · [아키텍처](./docs/architecture/README.md) · [테스트](./docs/test/README.md)

## 프로젝트 소개

KimleewonTech는 컴퓨터 용품을 판매하는 온라인 쇼핑몰입니다.
고객은 상품 조회, 장바구니, 주문·결제를 이용할 수 있고, 관리자는 상품·주문·회원 관리와 매출 대시보드를 이용할 수 있습니다.

**개발 기간**: 2026.11.24 (화) ~ 2026.12.08 (화)

**배포 주소**: <https://kimleewontech.click> (서비스 종료)

## 팀원 소개

| 성명                                                 | 담당 도메인             | 주요 업무                                                                                                                                                                                                                                                                                               |
|----------------------------------------------------|--------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| [전영주](https://github.com/youngju0zoo)<br>(팀장)      | 결제<br>관리자          | • 관리자 엔티티 · 임명/해제 · 회원 삭제 API<br>• 결제 도메인 (엔티티 · 상태 · 서비스)<br>• PortOne 결제 조회 · 취소 연동<br>• 관리자 회원 목록 · 주문 목록 · 매출 대시보드<br>• 앱 시작 시 첫 SUPER 관리자 시드<br>• 서버 시간 UTC 통일 · 날짜 검색 · 매출 집계 KST 하루 기준 보정                                                                                                    |
| [전주한](https://github.com/gproject25)               | 공통<br>인프라<br>인증/인가 | • 예외 처리 · 공통 응답<br>• JWT 인증 필터 · Spring Security URL별 권한<br>• 바인딩 · 파일 크기 에러 핸들러 · 공통 PageResponse · BaseEntity 감사 필드<br>• 상품 목록 · 상세 조회 API<br>• 관리자 상품 삭제 · 관리자 주문 상세 조회 API<br>• 주문 만료 시 결제 상태 처리<br>• Docker · GitHub Actions CI · AWS 배포<br>• S3 + CloudFront 상품 이미지 업로드<br>• 프론트엔드 · 결제 화면 연동 |
| [원주호](https://github.com/Ruka-won)                 | 회원<br>인증<br>결제 확인  | • 회원 엔티티 · 레포지토리<br>• 회원가입 (입력값 검증 · 이메일 중복 검사 · 비밀번호 암호화) · 로그인 API<br>• 내 정보 조회 · 변경 API<br>• 회원 탈퇴 (Facade: 비밀번호 · 관리자 여부 · 진행 중 주문 검사)<br>• 관리자 회원 목록 · 삭제용 공용 메서드<br>• 결제 완료 확인 API (Facade, 조건부 UPDATE로 중복 처리 방지)<br>• 서비스 단위 테스트                                                             |
| [손현식](https://github.com/a01090462896-web)<br>(발표) | 관리자 상품<br>결제 웹훅    | • 관리자 상품 등록 · 수정 · 재고 변경 · 상태 변경 · 목록 조회 API<br>• 재고에 따른 자동 품절 · 판매 재개<br>• 상품 상태 변경 동시성 개선<br>• 주문용 상품 스냅샷 조회 · 재고 차감<br>• 상품 · 웹훅 이벤트 엔티티, 상품 · 관리자 엔티티 연관관계<br>• PortOne 웹훅 수신 (서명 검증 · 중복 웹훅 방지 · 웹훅 이벤트 기록) · 결제 완료 처리                                                                         |
| [이건명](https://github.com/Leegunmyeong)             | 장바구니<br>환불         | • 장바구니 · 장바구니 항목 · 환불 이력 엔티티<br>• 장바구니 조회 · 담기 · 수량 변경 · 항목 삭제 API<br>• 재고 초과 · 품절 기준 검증 (담기 · 조회 기준 통일, 수량 비교 오버플로우 방지)<br>• 장바구니 비우기 공용 메서드 (회원 탈퇴 · 관리자 회원 삭제 · 상품 판매중지 · 삭제 시 사용)<br>• 환불 API (PortOne 취소 → 주문 환불 · 재고 복구 · 결제 REFUNDED)                                                        |
| [김다은](https://github.com/euneuneun)                | 주문                 | • 주문 · 주문 항목 엔티티<br>• 주문 생성 (PortOne 결제 ID 발급) · 상세 · 목록 조회 (상품 이미지 포함) · 배송지 변경 · 취소 API<br>• 결제대기 주문 자동 만료 스케줄러<br>• 관리자 주문 상태 단계별 변경<br>• 진행 중 주문 확인 (회원 탈퇴 · 관리자 회원 삭제용)<br>• 회원별 주문 수 · 결제 금액 집계<br>• GitHub 템플릿 · README                                                                      |

## 기술 스택

| 구분       | 기술                                                                                                           |
|----------|--------------------------------------------------------------------------------------------------------------|
| Backend  | Java 17, Spring Boot 4.2, Spring Security, Spring Data JPA, Bean Validation                                  |
| Frontend | Thymeleaf, JavaScript                                                                                        |
| Database | MySQL 8.4 (AWS RDS)                                                                                          |
| Auth     | JWT (jjwt 0.12.6)                                                                                            |
| Payment  | PortOne (server-sdk 0.24.0, 웹훅)                                                                              |
| Infra    | AWS (EC2 Auto Scaling, RDS, S3, CloudFront, Parameter Store, SSM), Docker, Docker Hub, GitHub Actions (OIDC) |
| Test     | JUnit 5, Mockito                                                                                             |
| Etc      | Lombok, Spring Actuator, Postman                                                                             |

## 주요 기능

### 고객

- **회원**: 회원가입 · 로그인 (JWT), 내 정보 조회 · 수정 · 탈퇴
- **상품**: 상품 목록 (검색 · 정렬 · 페이징) · 상세 조회, 품절 표시
- **장바구니**: 상품 담기 · 수량 변경 · 삭제, 선택한 상품만 주문
- **주문 · 결제**: 주문 생성 (PortOne 결제 연동), 주문 목록 (검색 · 상태 · 기간 필터) · 상세 조회, 배송지 변경, 주문 취소, 환불
- **결제 확정**: 결제 완료 확인 · 웹훅 (서명 검증 · 중복 무시)

### 관리자

- **상품 관리**: 상품 등록 · 수정 · 삭제, 판매 상태 변경, 재고 관리
- **주문 관리**: 주문 목록 조회, 주문 상태 변경
- **회원 관리**: 회원 목록 조회, 회원 삭제, 관리자 계정 임명 · 해제
- **대시보드**: 일별 매출 등 현황 조회

## 아키텍처

<img src="docs/images/kimleewontech.drawio.png" alt="아키텍처" width="100%" />

## 주문 · 결제 상태 흐름

```mermaid
flowchart LR
    A[상품 탐색] --> B[장바구니] --> C[주문 생성<br/>재고 차감] --> D[PortOne 결제창]
    D --> E[결제 확인 · 웹훅<br/>PortOne 조회로 금액 대조] --> F[주문완료]
F --> G[환불<br/>PG 취소 후 재고 복구]
C -. 취소 · 30분 만료 .-> H[재고 복구]
```

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT: 주문 생성
    PENDING_PAYMENT --> ORDERED: 결제 확인 · 웹훅
    PENDING_PAYMENT --> CANCELLED: 고객 취소
    PENDING_PAYMENT --> EXPIRED: 30분 경과
    ORDERED --> PREPARING
    PREPARING --> READY_TO_SHIP
    READY_TO_SHIP --> SHIPPING
    SHIPPING --> DELIVERED
    ORDERED --> REFUND_REQUESTED: 환불 요청
    PREPARING --> REFUND_REQUESTED: 환불 요청
    REFUND_REQUESTED --> REFUNDED: PG 취소 성공
    REFUND_REQUESTED --> ORDERED: PG 취소 실패 (원래 상태로)
    REFUND_REQUESTED --> PREPARING: PG 취소 실패 (원래 상태로)
```

| 상황                   | 주문 상태                                     | 결제 상태       | 재고 |
|----------------------|-------------------------------------------|-------------|----|
| 주문 생성                | 결제대기 `PENDING_PAYMENT`                    | `READY`     | 차감 |
| 결제 확인                | 결제대기 → 주문완료 `ORDERED`                     | `PAID`      | -  |
| 고객 취소 (결제 전)         | 결제대기 → 주문취소 `CANCELLED`                   | `CANCELLED` | 복구 |
| 30분 동안 결제 안 함        | 결제대기 → 만료 `EXPIRED`                       | `CANCELLED` | 복구 |
| 관리자 배송 처리 (한 단계씩)    | 주문완료 → 상품준비중 → 배송준비중 → 배송중 → 배송완료         | `PAID`      | -  |
| 환불 요청 (주문완료 · 상품준비중) | → 환불처리중 `REFUND_REQUESTED` (관리자 상태 변경 불가) | `PAID`      | -  |
| PG 환불 성공             | 환불처리중 → 환불완료 `REFUNDED`                   | `REFUNDED`  | 복구 |
| PG 환불 실패             | 환불처리중 → 원래 상태                             | `PAID`      | -  |

상태별 가능한 동작은 [docs/business-flow](./docs/business-flow/README.md#주문-상태-전이), 단계별 요청
흐름은 [docs/sequence](./docs/sequence/README.md)에 정리했습니다.

## 핵심 기술적 의사결정

| #                                               | 질문                          | 우리 선택                                                            |
|-------------------------------------------------|-----------------------------|------------------------------------------------------------------|
| [001](./docs/adr/001-stock-deduction-timing.md) | 재고는 언제 차감할까?                | 주문 생성 때 조건부 UPDATE로 차감, 결제 안 한 주문은 30분 뒤 스케줄러가 `EXPIRED` + 재고 복구 |
| [002](./docs/adr/002-payment-confirmation.md)   | 결제 성공을 무엇으로 확정할까?           | 결제 확인 요청 · 웹훅은 신호일 뿐, PortOne 단건 조회로 `PAID` + 금액 일치 확인           |
| [003](./docs/adr/003-idempotent-processing.md)  | 중복 요청을 어떻게 한 번만 처리할까?       | 조건부 UPDATE (결제대기일 때만 주문완료) + `webhook_id` UNIQUE                 |
| [004](./docs/adr/004-post-approval-failure.md)  | 결제 승인 후 서버 처리가 실패하면?        | 바로 취소하지 않고 500 → 재시도 · 웹훅 재전송으로 회복, 만료되면 PortOne 결제 취소 (도전 과제)   |
| [005](./docs/adr/005-refund-order.md)           | 환불 시 PG 취소와 DB 갱신 중 무엇을 먼저? | PG 취소 먼저, 성공하면 DB                                                |

선택 이유와 대안은 [docs/adr](./docs/adr/README.md)에 정리했습니다.

## AI Agent 활용

반복적인 테스트 코드 작성을 AI 에이전트(Claude Code)에 맡기고, 개발자는 무엇을 테스트할지 설계하고 검토하는 데 집중합니다.
GitHub 이슈와 라벨만으로 **테스트 계획 → 사람 검토 → 테스트 작성 → 테스트 실행 → PR 생성**까지 자동으로 진행됩니다.

저희는 에이전트를 도입하여 다음과 같은 성과를 얻었습니다:

- **시간 단축**: Mock 설정, 예외 검증처럼 반복적인 테스트 작성을 에이전트가 담당
- **엣지 케이스 검증**: 코드의 모든 분기를 분석해 사람이 놓치기 쉬운 경계값까지 계획
- **버그 발견**: 계획 단계에서 테스트 작성 전에 버그 후보를 먼저 알려 줌

| 테스트 대상                                  | 수동 작성    | AI 에이전트 (계획 + 작성·테스트)      | 단축       |
|-----------------------------------------|----------|----------------------------|----------|
| `OrderService.createOrder()`            | 약 20~30분 | 1m 39s + 3m 19s (약 5분)     | 약 75~83% |
| `AdminDashboardService.findDashboard()` | 약 20~30분 | 1m 18s + 3m 30s (약 4분 48초) | 약 76~84% |
| `WebhookService.processWebhook()`       | 약 20~30분 | 1m 27s + 3m 19s (약 4분 46초) | 약 76~84% |
| `AdminProductService.deleteProduct()`   | 약 20~30분 | 1m 27s + 2m 31s (약 4분)     | 약 80~87% |

> 수동 작성 시간은 팀원 체감 시간, 에이전트 시간은 GitHub Actions 실행 시간이며 계획 검토 · PR 리뷰 시간은 포함하지 않았습니다.

<img src="docs/images/ai_compare_bar_graph.png" alt="compareGraph" width="100%" />

### 동작 흐름

<img src="docs/images/testagentflow.png" alt="testaiflow" width="100%" />

> 사용 방법: 🧪 TEST 이슈 작성 → 계획 댓글 검토 후 `agent-test-approved` 라벨 추가 → 생성된 PR 리뷰
>
> 테스트 작성 규칙: [`docs/test/README.md`](docs/test/README.md)

## 실행 방법

로컬에서는 Docker로 MySQL을 띄우고 Spring Boot 앱을 실행합니다.

### 준비물

- Java 17
- Docker (MySQL 컨테이너용)

### 1. 저장소 받기

```bash
git clone https://github.com/gproject25/KimleewonTech.git
cd KimleewonTech
```

### 2. MySQL 실행

```bash
docker compose up -d mysql
```

- MySQL 8.4가 `localhost:3307`에서 실행됩니다. (컨테이너 이름 `kimleewontech-mysql`, DB 이름 `kimleewontech`)
- 데이터는 Docker 볼륨 (`mysql-data`)에 저장되어 컨테이너를 껐다 켜도 남습니다.

### 3. 앱 실행

```bash
./gradlew bootRun
```

- 기본 프로필이 `local`이라 위에서 띄운 Docker MySQL에 접속하고, 테이블은 자동으로 만듭니다. (`ddl-auto: update`)
- 앱이 뜰 때마다 시드 데이터 (`src/main/resources/initial/seed-local.sql`)로 슈퍼 관리자와 샘플 상품이 들어갑니다. 이미 있으면 상품 이미지 주소만 갱신합니다.
- 브라우저에서 <http://localhost:8080> 으로 접속합니다. 상태 확인은 <http://localhost:8080/actuator/health>입니다.

### 로컬 관리자 계정

| 이메일               | 비밀번호        |
|-------------------|-------------|
| `admin@admin.com` | `admin1234` |

로컬 시드 전용 계정입니다. 운영 환경에서는 사용하지 않습니다.

### 빌드 · 테스트

```bash
./gradlew build      # 테스트 + build/libs/app.jar 생성
./gradlew test       # 테스트만 실행
```

### 참고

- **이미지**: 로컬에서는 상품 이미지를 S3에 올리지 않고 고정 URL을 반환합니다. AWS 계정이 필요 없습니다.
- **결제**: PortOne 연동에는 `portone.api-secret`, `portone.store-id`, `portone.webhook-secret` 설정이 필요합니다. 로컬 설정 파일에는 값이 들어 있지
  않아서 그대로는 결제 확인이 동작하지 않습니다. 결제까지 확인하려면 환경 변수 (`PORTONE_API_SECRET` 등)로 값을 넣어 주세요.
- **운영 프로필**: `SPRING_PROFILES_ACTIVE=prod`로 실행하면 AWS Parameter Store (`/kiwt/prod/`)에서 설정을 읽고 S3에 이미지를 올립니다. 로컬에서는 사용하지
  않습니다.

## 문서

* 🧭 [adr/](./docs/adr/README.md) — 핵심 기술적 의사결정 (ADR)
* 🛠 [troubleshooting/](./docs/troubleshooting/README.md) — 트러블슈팅
* 📐 [api-spec/](./docs/api-spec/README.md) — API 명세
* 🗂 [table-spec/](docs/table-spec/table-spec.md) — 테이블 명세
* 📋 [convention/](./docs/convention/README.md) — 코드/ Github 컨벤션
* 🔀 [business-flow/](./docs/business-flow/README.md) — 비즈니스 플로우
* 📨 [sequence/](./docs/sequence/README.md) — 주문 · 결제 시퀀스
* 🧩 [architecture/](./docs/architecture/README.md) — 도메인별 아키텍처
* 🧪 [test/](./docs/test/README.md) — 테스트 코드 명세 작성 지침

