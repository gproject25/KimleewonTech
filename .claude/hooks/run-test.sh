#!/bin/bash
# src/testagent 의 *Test.java 가 작성·수정되면 그 테스트만 실행하고, 실패하면 에이전트에게 알린다
FILE=$(jq -r '.tool_input.file_path // ""' | tr '\\' '/')

[[ "$FILE" =~ src/testagent/.*Test\.java$ ]] || exit 0

CLASS=$(basename "$FILE" .java)
cd "$CLAUDE_PROJECT_DIR" || exit 0

if ! OUT=$(./gradlew testagent --tests "*.$CLASS" --console=plain 2>&1); then
  echo "테스트 실패: $CLASS" >&2
  echo "$OUT" | grep -v '^> Task' | tail -60 >&2
  echo "테스트 코드만 수정한다. main 코드 버그로 보이면 @Disabled(\"사유\") 후 PR에 보고한다." >&2
  exit 2
fi
exit 0