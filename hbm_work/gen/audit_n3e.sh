#!/usr/bin/env bash
# N3e port overlay audit. Run from the project root:
#   bash hbm_work/gen/audit_n3e.sh
# Writes hbm_work/audit/n3e.tsv and 分析/22_N3e端口overlay审计.md.
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACHINE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine"
OUT_DIR="$ROOT/hbm_work/audit"
TSV="$OUT_DIR/n3e.tsv"
REPORT="$ROOT/分析/22_N3e端口overlay审计.md"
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

check OVERLAY-class "$MACHINE/client/render/PortOverlayRenderer.java" 'class PortOverlayRenderer' PASS
check OVERLAY-client-package "$MACHINE/client/render/PortOverlayRenderer.java" '^package .*client\.' PASS
check OVERLAY-event "$MACHINE/client/render/PortOverlayRenderer.java" 'RenderLevelStageEvent' PASS
check OVERLAY-stage "$MACHINE/client/render/PortOverlayRenderer.java" 'AFTER_TRANSLUCENT_BLOCKS' PASS
check OVERLAY-analyzer "$MACHINE/client/render/PortOverlayRenderer.java" 'NetworkAnalyzerItem' PASS
check OVERLAY-ports "$MACHINE/client/render/PortOverlayRenderer.java" 'MachinePorts\.of' PASS
check OVERLAY-rotation "$MACHINE/client/render/PortOverlayRenderer.java" 'SliceMultiblock\.worldOffset' PASS
check OVERLAY-cache "$MACHINE/client/render/PortOverlayRenderer.java" 'cachedPorts' PASS
check OVERLAY-line "$MACHINE/client/render/PortOverlayRenderer.java" 'renderLineBox' PASS
check OVERLAY-tooltip "$MACHINE/common/item/NetworkAnalyzerItem.java" 'outline its cable/pipe ports' PASS
check OVERLAY-no-server-ref "$MACHINE/client/render/PortOverlayRenderer.java" 'ServerLevel' EXPECT_ABSENT

lines=$(wc -l < "$MACHINE/client/render/PortOverlayRenderer.java")
result=PASS
[ "$lines" -le 500 ] || result=FAIL
printf 'SIZE-PortOverlayRenderer\t%s\tlines=%s\t%s\n' "${MACHINE#$ROOT/}/client/render/PortOverlayRenderer.java" "$lines" "$result" >> "$TSV"

for log in n3e-machine-compile.log n3e-machine-publish.log n3e-nuclear-compile.log n3e-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"
  result=FAIL
  [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && result=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$result" >> "$TSV"
done

server_log="$ROOT/hbm_work/logs/n0/n3e-server-smoke.log"
server_result=FAIL
[ -f "$server_log" ] && grep -q 'Done (' "$server_log" && server_result=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/n3e-server-smoke.log" "$server_result" >> "$TSV"

{
  echo "# 22 N3e 端口 overlay 审计（自动生成）"
  echo
  echo "> 由 \`hbm_work/gen/audit_n3e.sh\` 生成；数据源 \`hbm_work/audit/n3e.tsv\`。"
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
