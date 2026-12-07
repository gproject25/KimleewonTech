#!/bin/bash
# .env / application*.yml 접근을 막고, Write·Edit 은 docs/ 와 src/testagent/ 안에서만 허용한다
INPUT=$(cat)
TOOL=$(echo "$INPUT" | jq -r '.tool_name')
FILE=$(echo "$INPUT" | jq -r '.tool_input.file_path // ""')
CMD=$(echo "$INPUT" | jq -r '.tool_input.command // ""')

FILE=${FILE//\\//}
ROOT=${CLAUDE_PROJECT_DIR//\\//}

if [[ "$FILE $CMD" =~ (\.env|application[^[:space:]]*\.ya?ml) ]]; then
  echo ".env / yml 설정 파일은 읽거나 수정할 수 없습니다. 설정값이 필요하면 테스트에서 직접 주입합니다." >&2
  exit 2
fi

if [[ "$TOOL" =~ ^(Write|Edit)$ ]]; then
  case "$FILE" in
    "$ROOT"/docs/*|"$ROOT"/src/testagent/*) ;;
    *)
      echo "docs/ 와 src/testagent/ 밖의 파일은 수정할 수 없습니다: ${FILE#"$ROOT"/}" >&2
      exit 2
      ;;
  esac
fi
exit 0