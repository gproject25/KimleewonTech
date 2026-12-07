#!/bin/bash
# git commit 메시지가 '유형: 작업 요약 (#이슈번호)' 형식인지 검사한다
CMD=$(jq -r '.tool_input.command // ""')

[[ "$CMD" =~ git[[:space:]]+commit ]] || exit 0
[[ "$CMD" =~ --no-edit ]] && exit 0

TYPES='(feat|fix|refactor|docs|chore|test)'
PATTERN="(^|[\"'[:space:]])${TYPES}(\([^)]+\))?:[[:space:]].+\(#[0-9]+\)"

if ! [[ "$CMD" =~ $PATTERN ]]; then
  echo "커밋 메시지는 '유형: 작업 요약 (#이슈번호)' 형식이어야 합니다." >&2
  echo "유형: feat | fix | refactor | docs | chore | test" >&2
  echo "예) test: 상품 전체 조회 API 테스트 (#151)" >&2
  exit 2
fi
exit 0