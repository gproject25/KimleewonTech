#!/bin/bash
# main / develop / release 브랜치에서 git commit / git push 를 막고, force push 와 보호 브랜치로의 push 를 막는다
CMD=$(jq -r '.tool_input.command // ""')
BRANCH=$(git -C "$CLAUDE_PROJECT_DIR" branch --show-current)
PROTECTED='^(main|develop|release/.*)$'

block() {
  echo "$1 먼저 작업 브랜치를 만드세요. (예: git checkout -b test/151-agent-getAllProducts)" >&2
  exit 2
}

if [[ "$CMD" =~ git[[:space:]]+push.*(--force|[[:space:]]-f([[:space:]]|$)) ]]; then
  block "force push 는 사용할 수 없습니다."
fi

if [[ "$CMD" =~ git[[:space:]]+push.*[[:space:]:](main|develop|release/[^[:space:]]*)([[:space:]]|$) ]]; then
  block "main / develop / release 브랜치로 직접 push 할 수 없습니다."
fi

if [[ "$BRANCH" =~ $PROTECTED && "$CMD" =~ git[[:space:]]+(commit|push) ]]; then
  block "$BRANCH 브랜치에서는 commit/push 할 수 없습니다."
fi
exit 0