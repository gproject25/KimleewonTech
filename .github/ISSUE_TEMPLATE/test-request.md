---
name: "🧪 TEST"
about: AI 에이전트에게 테스트 코드 작성을 요청합니다
title: "[Test] "
labels: agent-test-plan
assignees: ''
---

<!--
제목 규칙: [Test] AdminProductService 테스트 작성
이 이슈를 만들면 AI 에이전트가 테스트 계획을 댓글로 남깁니다.
계획을 검토한 뒤 `agent-test-approved` 라벨을 추가하면 테스트 작성과 PR 생성이 시작됩니다.
-->

## 🎯 테스트 대상

<!-- 클래스명 또는 API를 적어 주세요. 예) AdminProductService -->

## 🔎 대상 메서드 (선택)

<!-- 비워 두면 전체 public 메서드. 예) updateStatus, deleteProduct -->

## 🧪 테스트 종류

<!-- 해당하는 항목에 x 표시 -->

- [ ] Service 단위 테스트
- [ ] Controller 테스트

## 🔍 특히 확인할 케이스

<!-- 꼭 포함했으면 하는 상황이 있으면 적어 주세요. 예) 재고 0개일 때, 관리자 권한이 없을 때 -->

## 🧭 정책 / 기대 동작

<!-- 이 기능이 "어떻게 동작해야 하는지" 개발자가 정한 규칙을 적어 주세요. 에이전트는 이 내용을 코드보다 우선하는 기준으로 사용합니다.
예)
- 판매 중단(DISCONTINUED)으로 바꾸면 모든 장바구니에서 제거한다
- 재고가 0이면 ON_SALE 로 바꿔도 SOLDOUT 이 된다
- status 누락은 Controller 에서 400 으로 막는다 (Service 테스트 제외)
-->

## 🔗 관련 명세

<!-- 해당되는 경우에만 적어 주세요. 예) docs/api/admin-product.md -->

## 📝 참고 사항

<!-- 관련 이슈 번호(#번호), 기타 메모 -->