# ADR (Architecture Decision Records)

이 폴더는 프로젝트의 주요 기술/설계 의사결정을 기록합니다.

## 목록

| 번호                                   | 제목                                                                          | 상태     | 날짜       |
|----------------------------------------|-------------------------------------------------------------------------------|----------|------------|
| [001](./001-stock-deduction-timing.md) | 재고 차감 시점 — 주문 생성 때 조건부 UPDATE로 차감, 미결제 주문은 만료로 복구 | Accepted | 2026-11-25 |
| [002](./002-payment-confirmation.md)   | 결제 성공 확정 — PortOne 단건 조회로 PAID + 금액 일치 확인                    | Accepted | 2026-12-02 |
| [003](./003-idempotent-processing.md)  | 중복 요청 처리 — 조건부 UPDATE + webhook_id UNIQUE                            | Accepted | 2026-12-02 |
| [004](./004-post-approval-failure.md)  | 결제 승인 후 서버 처리 실패 — 재시도로 회복, 만료 시 자동 환불                | Accepted | 2026-12-03 |
| [005](./005-refund-order.md)           | 환불 순서 — PG 취소 먼저, 성공하면 DB 갱신                                    | Accepted | 2026-12-02 |

## 작성 규칙

- 파일명: `{번호}-{kebab-case-제목}.md` (예: `002-redis-caching.md`)
- 번호는 3자리, 순차 증가
- 새 ADR 추가 시 위 표에 한 줄 추가
- 폐기된 결정은 삭제하지 말고 상태만 `Deprecated`로 변경하고, 대체 ADR 링크 추가
- 상태 종류: `Proposed` / `Accepted` / `Deprecated` / `Superseded by ADR-XXX`

## 템플릿

새 ADR 작성 시 아래를 복사해서 사용하세요.

```markdown
# ADR-XXX: 결정 제목

- 상태: Proposed
- 날짜: YYYY-MM-DD
- 결정자: @팀원1,

## 맥락

어떤 상황에서 어떤 결정을 해야 했는지

## 결정

무엇을 선택했는지

## 대안

고려했지만 버린 선택지와 그 이유

## 결과

좋은 점 / 감수한 트레이드오프
```
