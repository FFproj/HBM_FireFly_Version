#!/usr/bin/env bash
# N3c analyzer highlight audit. Run from the project root:
#   bash hbm_work/gen/audit_n3c.sh
# Writes hbm_work/audit/n3c.tsv and 分析/20_N3分析仪高亮审计.md.
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
MACHINE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine"
OUT_DIR="$ROOT/hbm_work/audit"
TSV="$OUT_DIR/n3c.tsv"
REPORT="$ROOT/分析/20_N3分析仪高亮审计.md"
mkdir -p "$OUT_DIR"

check() {
  local id="$1" file="$2" pattern="$3" expect="$4"
  local result=FAIL matched=0
  if [ -f "$file" ] && grep -Eq "$pattern" "$file"; then matched=1; fi
  if [ "$expect" = "EXPECT_ABSENT" ]; then
    [ "$matched" -eq 0 ] && result=PASS
  else
    [ "$matched" -eq 1 ] && result="$expect"
  fi
  printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$result" >> "$TSV"
}

: > "$TSV"
printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check PKT-class "$MACHINE/common/network/NetworkAnalyzerPacket.java" 'record NetworkAnalyzerPacket' PASS
check PKT-encode "$MACHINE/common/network/NetworkAnalyzerPacket.java" 'writeBlockPos' PASS
check PKT-decode "$MACHINE/common/network/NetworkAnalyzerPacket.java" 'readBlockPos' PASS
check PKT-dist "$MACHINE/common/network/NetworkAnalyzerPacket.java" 'DistExecutor.unsafeRunWhenOn' PASS
check PKT-client-handler "$MACHINE/client/network/NetworkAnalyzerClientHandler.java" 'class NetworkAnalyzerClientHandler' PASS
check PKT-client-package "$MACHINE/client/network/NetworkAnalyzerClientHandler.java" '^package .*client\.network' PASS
check PKT-register "$MACHINE/common/event/CommonSetupEvents.java" 'NetworkAnalyzerPacket.class' PASS
check ITEM-send "$MACHINE/common/item/NetworkAnalyzerItem.java" 'NetworkAnalyzerPacket' PASS
check ITEM-cap "$MACHINE/common/item/NetworkAnalyzerItem.java" 'MAX_HIGHLIGHT' PASS
check ITEM-color "$MACHINE/common/item/NetworkAnalyzerItem.java" 'colorFor' PASS
check ITEM-serverplayer "$MACHINE/common/item/NetworkAnalyzerItem.java" 'ServerPlayer' PASS

for f in \
  "$MACHINE/common/network/NetworkAnalyzerPacket.java" \
  "$MACHINE/client/network/NetworkAnalyzerClientHandler.java" \
  "$MACHINE/common/item/NetworkAnalyzerItem.java" \
  "$MACHINE/common/event/CommonSetupEvents.java"; do
  lines=$(wc -l < "$f")
  result=PASS
  [ "$lines" -le 500 ] || result=FAIL
  printf 'SIZE-%s\t%s\tlines=%s\t%s\n' "$(basename "$f" .java)" "${f#$ROOT/}" "$lines" "$result" >> "$TSV"
done

for log in n3c-machine-compile.log n3c-machine-publish.log n3c-nuclear-compile.log n3c-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"
  result=FAIL
  [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && result=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$result" >> "$TSV"
done

server_log="$ROOT/hbm_work/logs/n0/n3c-server-smoke.log"
server_result=FAIL
[ -f "$server_log" ] && grep -q 'Done (' "$server_log" && server_result=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/n3c-server-smoke.log" "$server_result" >> "$TSV"

{
  echo "# 20 N3 分析仪高亮审计（自动生成）"
  echo
  echo "> 由 \`hbm_work/gen/audit_n3c.sh\` 生成；数据源 \`hbm_work/audit/n3c.tsv\`。"
  echo "> 日期：$(date +%F)。"
  echo
  echo "| 检查 | 文件 | 结果 |"
  echo "|---|---|---|"
  tail -n +2 "$TSV" | while IFS=$'\t' read -r id file pattern result; do
    echo "| $id | \`$file\` | $result |"
  done
  echo
  fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}')
  echo "失败项：**$fail**。"
  if [ "$fail" -ne 0 ]; then
    echo
    echo "失败明细："
    tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{print "- `"$1"` in `"$2"` (pattern: `"$3"`)"}'
  fi
} > "$REPORT"

echo "TSV: $TSV"
echo "Report: $REPORT"
fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}')
echo "FAIL=$fail"
[ "$fail" -eq 0 ]
