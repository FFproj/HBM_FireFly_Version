#!/usr/bin/env bash
# P4a Stirling audit. Run from the project root:
#   bash hbm_work/gen/audit_p4a.sh
# Writes hbm_work/audit/p4a.tsv and 分析/34_P4a斯特林审计.md.
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
MACHINE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine"
OUT_DIR="$ROOT/hbm_work/audit"
TSV="$OUT_DIR/p4a.tsv"
REPORT="$ROOT/分析/34_P4a斯特林审计.md"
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

check ENERGY-add "$CORE/api/energy/EnergyStorage64.java" 'addEnergyInternal' PASS
check HOST-add "$CORE/api/machine/MachineHost.java" 'addEnergyLong' PASS
check BASE-add "$CORE/common/machine/AbstractMachineBlockEntity.java" 'addEnergyLong' PASS
check STIRLING-class "$MACHINE/common/machine/behavior/StirlingBehavior.java" 'class StirlingBehavior' PASS
check STIRLING-diffusion "$MACHINE/common/machine/behavior/StirlingBehavior.java" 'DIFFUSION = 0.1' PASS
check STIRLING-efficiency "$MACHINE/common/machine/behavior/StirlingBehavior.java" 'EFFICIENCY = 0.5' PASS
check STIRLING-heat "$MACHINE/common/machine/behavior/StirlingBehavior.java" 'IHeatSource' PASS
check STIRLING-register "$MACHINE/common/event/CommonSetupEvents.java" 'StirlingBehavior.MACHINE' PASS
check STIRLING-steel "$MACHINE/common/event/CommonSetupEvents.java" 'StirlingBehavior.MACHINE_STEEL' PASS
check DOC-guide "$ROOT/docs/ADDON_DEVELOPER_GUIDE.md" 'AbstractMachineBlockEntity' PASS

for f in \
  "$MACHINE/common/machine/behavior/StirlingBehavior.java" \
  "$CORE/api/energy/EnergyStorage64.java"; do
  lines=$(wc -l < "$f")
  result=PASS
  [ "$lines" -le 500 ] || result=FAIL
  printf 'SIZE-%s\t%s\tlines=%s\t%s\n' "$(basename "$f" .java)" "${f#$ROOT/}" "$lines" "$result" >> "$TSV"
done

for log in p4a-core-publish.log p4a-machine-publish.log p4a-nuclear-compile.log p4a-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"
  result=FAIL
  [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && result=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$result" >> "$TSV"
done

server_log="$ROOT/hbm_work/logs/n0/p4a-server-smoke.log"
server_result=FAIL
[ -f "$server_log" ] && grep -q 'Done (' "$server_log" && server_result=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/p4a-server-smoke.log" "$server_result" >> "$TSV"

{
  echo "# 34 P4a 斯特林审计（自动生成）"
  echo
  echo "> 由 \`hbm_work/gen/audit_p4a.sh\` 生成；数据源 \`hbm_work/audit/p4a.tsv\`。"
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
