# ADR-003: 중복 요청 처리 — 조건부 UPDATE + webhook_id UNIQUE

- 상태: Accepted
- 날짜: 2026-12-02
- 결정자: 전원

## 맥락

발제 질문: **중복 요청을 어떻게 한 번만 처리할까?**

결제대기 (`PENDING_PAYMENT`) 주문 하나에 아래 요청들이 동시에, 또는 여러 번 들어올 수 있다.

- 프론트의 결제 확인 요청 (재시도 포함)
- PortOne 웹훅 (재전송 포함)
- 고객의 주문 취소
- 만료 스케줄러

이 중 하나만 반영되어야 한다. 둘 이상 반영되면 결제된 주문이 취소되거나, 재고가 두 번 복구될 수 있다.

## 결정

### 1) 상태 전이를 조건부 UPDATE로

```sql
UPDATE Order o
SET o.status    = ORDERED,
    o.paidAt    = :paidAt,
    o.updatedAt = :now
WHERE o.id = :orderId
  AND o.status = PENDING_PAYMENT
```

- 1건 변경: 결제를 `READY` → `PAID`로 바꾼다.
- 0건 변경: 이미 다른 요청이 처리한 것으로 보고, 결제는 건드리지 않고 200으로 응답한다.

### 2) 같은 패턴을 모든 결제대기 전이에 적용

| 전이                    | 메서드                   |
|-------------------------|--------------------------|
| 결제 완료 (`ORDERED`)   | `completeIfPending`      |
| 고객 취소 (`CANCELLED`) | `cancelMyOrderIfPending` |
| 만료 (`EXPIRED`)        | `cancelIfPending`        |

모두 `WHERE status = PENDING_PAYMENT` 조건이라, 먼저 온 요청이 상태를 바꾸면 뒤에 온 요청은 조건에 맞지 않아 0건이 된다. 네 경로 중 **먼저 커밋한 하나만** 반영된다.

### 3) 웹훅은 webhook_id로 한 번 더 거름

- `webhook_events.webhook_id`에 UNIQUE 제약을 건다.
- 처리 전에 같은 `webhook-id`가 있는지 확인하고, 있으면 처리하지 않고 200으로 응답한다.
- 받은 웹훅은 `PROCESSED` · `IGNORED` 상태와 함께 기록한다.

### 4) 결제 확정 단계에서는 재고를 건드리지 않음

재고는 주문 생성 때 이미 차감했다. ([ADR-001](./001-stock-deduction-timing.md)) 그래서 결제 확정이 여러 번 실행돼도 재고가 두 번 차감될 일이 구조적으로 없다.

## 대안

| 대안                                         | 판단 근거                                                                             |
|----------------------------------------------|---------------------------------------------------------------------------------------|
| A. 조회 후 상태 확인 → 변경                  | 동시 요청이 둘 다 `PENDING_PAYMENT`를 읽고 둘 다 처리한다. (check-then-act 경쟁)      |
| B. 멱등키 테이블 (요청마다 키 저장)          | 클라이언트가 키를 관리해야 한다. 주문 상태 자체가 이미 멱등성 기준 역할을 한다.       |
| C. 조건부 UPDATE + webhook_id UNIQUE ✅ 채택 | 쿼리 하나로 경쟁을 정리하고, 추가 인프라가 필요 없다.                                 |

## 결과

### 좋은 점

- 결제 확인 · 웹훅 · 취소 · 만료가 동시에 와도 하나만 반영된다. 결제된 주문이 취소되거나 재고가 두 번 복구되지 않는다.
- 추가 인프라 없이 DB만으로 처리한다.
- 주문 도메인의 모든 결제대기 전이가 같은 패턴이라 읽고 고치기 쉽다.

### 감수한 트레이드오프

- 0건이 "이미 처리됨"인지 "없는 주문 · 다른 상태"인지 UPDATE 결과만으로는 알 수 없다. 고객 취소처럼 응답을 나눠야 하는 곳은 한 번 더 조회한다. (404 `ORDER_NOT_FOUND` / 409
  `ORDER_NOT_CANCELLABLE`)
- 벌크 UPDATE라 JPA Auditing과 영속성 컨텍스트를 거치지 않는다. `updatedAt`을 쿼리에서 직접 갱신하고, 같은 트랜잭션에서 다시 읽을 때는 영속성 컨텍스트를 비워야 한다.
- 주문이 먼저 취소 · 만료된 뒤 결제가 끝나면, 결제 확인은 0건으로 조용히 끝나고 PortOne에는 `PAID`가 남는다. ([ADR-004](./004-post-approval-failure.md))

## 관련 문서

- [주문 · 결제 시퀀스 — 6. 동시에 들어올 때](../sequence/README.md#6-동시에-들어올-때)
- 코드: `OrderRepository`, `OrderService.completeOrderIfPending`, `PaymentFacade`, `WebhookService`, `WebhookEvent`
- PR: #112 결제 완료 확인 API, #121 포트원 웹훅 수신 및 처리
