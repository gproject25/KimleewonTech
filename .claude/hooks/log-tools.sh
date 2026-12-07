#!/bin/bash
# 에이전트가 도구를 쓸 때마다 logs/agent/YYYY-MM-DD-사용자.log 에 한 줄씩 남긴다
LOG_DIR="$CLAUDE_PROJECT_DIR/logs/agent"
mkdir -p "$LOG_DIR"

WHO=$(git -C "$CLAUDE_PROJECT_DIR" config user.name 2>/dev/null | tr ' /\\' '___')
WHO=${WHO:-unknown}

jq -r --arg root "$CLAUDE_PROJECT_DIR/" '
  [ (now | strflocaltime("%H:%M:%S")),
    .tool_name,
    ((.tool_input.file_path
      // .tool_input.command
      // .tool_input.skill
      // .tool_input.pattern
      // .tool_input.subagent_type
      // "-") | tostring | split("\n")[0] | ltrimstr($root)
      | gsub("(?<k>(password|secret|token|api[_-]?key)[=: ]+)[^ ]+"; "\(.k)****"; "i"))
  ] | join(" | ")
' >> "$LOG_DIR/$(date +%F)-$WHO.log"
exit 0