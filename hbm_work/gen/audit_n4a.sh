#!/usr/bin/env bash
# N4a port direction arrows audit. Run from the project root:
#   bash hbm_work/gen/audit_n4a.sh
# Writes hbm_work/audit/n4a.tsv and 分析/25_N4a端口方向箭头审计.md.
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACHINE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine"
GEN="$ROOT/hbm_work/gen"
OUT_DIR="$ROOT/hbm_work/audit"
TSV="$OUT_DIR/n4a.tsv"
REPORT="$ROOT/分析/25_N4a端口方向箭头审计.md"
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

check GEN-extract "$GEN/extract_port_dirs.mjs" 'extract_port_dirs' PASS
check GEN-emit "$GEN/emit_machine_port_dirs.mjs" 'MachinePortDirections' PASS
check GEN-tsv "$ROOT/hbm_work/ports/old_port_dirs.tsv" 'machine_stirling' PASS
check DATA-class "$MACHINE/common/init/MachinePortDirections.java" 'class MachinePortDirections' PASS
check DATA-api "$MACHINE/common/init/MachinePortDirections.java" 'List<Direction> of\(' PASS
check DATA-parse "$MACHINE/common/init/MachinePortDirections.java" 'Direction.byName' PASS
check OVERLAY-uses "$MACHINE/client/render/PortOverlayRenderer.java" 'MachinePortDirections\.of' PASS
check OVERLAY-rotate "$MACHINE/client/render/PortOverlayRenderer.java" 'rotation\.rotate' PASS
check OVERLAY-arrow "$MACHINE/client/render/PortOverlayRenderer.java" 'drawArrow' PASS
check OVERLAY-box "$MACHINE/client/render/PortOverlayRenderer.java" 'renderLineBox' PASS
check OVERLAY-cache "$MACHINE/client/render/PortOverlayRenderer.java" 'PortMarker' PASS

for f in \
  "$MACHINE/common/init/MachinePortDirections.java" \
  "$MACHINE/client/render/PortOverlayRenderer.java"; do
  lines=$(wc -l < "$f")
  result=PASS
  [ "$lines" -le 500 ] || result=FAIL
  printf 'SIZE-%s\t%s\tlines=%s\t%s\n' "$(basename "$f" .java)" "${f#$ROOT/}" "$lines" "$result" >> "$TSV"
done

for log in n4a-machine-compile.log n4a-machine-publish.log n4a-nuclear-compile.log n4a-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"
  result=FAIL
  [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && result=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$result" >> "$TSV"
done

server_log="$ROOT/hbm_work/logs/n0/n4a-server-smoke.log"
server_result=FAIL
[ -f "$server_log" ] && grep -q 'Done (' "$server_log" && server_result=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/n4a-server-smoke.log" "$server_result" >> "$TSV"

{
  echo "# 25 N4a 端口方向箭头审计（自动生成）"
  echo
  echo "> 由 \`hbm_work/gen/audit_n4a.sh\` 生成；数据源 \`hbm_work/audit/n4a.tsv\`。"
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
