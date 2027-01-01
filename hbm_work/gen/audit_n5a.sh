#!/usr/bin/env bash
# N5a sinking stage 1 audit. Run from the project root:
#   bash hbm_work/gen/audit_n5a.sh
# Writes hbm_work/audit/n5a.tsv and 分析/29_机器框架下沉阶段1审计.md.
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
MACHINE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine"
OUT_DIR="$ROOT/hbm_work/audit"
TSV="$OUT_DIR/n5a.tsv"
REPORT="$ROOT/分析/29_机器框架下沉阶段1审计.md"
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

check API-definition "$CORE/api/machine/MachineDefinition.java" 'interface MachineDefinition' PASS
check API-id "$CORE/api/machine/MachineDefinition.java" 'String id\(' PASS
check API-version "$CORE/FireFlyTechCore.java" 'API_VERSION' PASS
check MACHINE-def-implements "$MACHINE/common/init/MachineDef.java" 'implements MachineDefinition' PASS
check MACHINE-def-id "$MACHINE/common/init/MachineDef.java" 'String id\(' PASS
check BEHAVIOR-register "$MACHINE/common/machine/MachineBehaviors.java" 'public static void register' PASS
check BEHAVIOR-dup "$MACHINE/common/machine/MachineBehaviors.java" 'Duplicate machine behaviour' PASS
check BEHAVIOR-putIfAbsent "$MACHINE/common/machine/MachineBehaviors.java" 'putIfAbsent' PASS

check DOC-P4 "$ROOT/分析/28_P4与路线图快照.md" 'P4' PASS
check DOC-27 "$ROOT/分析/27_机器框架下沉core评估.md" 'seam-first' PASS

for f in \
  "$CORE/api/machine/MachineDefinition.java" \
  "$MACHINE/common/machine/MachineBehaviors.java" \
  "$MACHINE/common/init/MachineDef.java"; do
  lines=$(wc -l < "$f")
  result=PASS
  [ "$lines" -le 500 ] || result=FAIL
  printf 'SIZE-%s\t%s\tlines=%s\t%s\n' "$(basename "$f" .java)" "${f#$ROOT/}" "$lines" "$result" >> "$TSV"
done

for log in n5a-core-publish.log n5a-machine-publish.log n5a-nuclear-compile.log n5a-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"
  result=FAIL
  [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && result=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$result" >> "$TSV"
done

server_log="$ROOT/hbm_work/logs/n0/n5a-server-smoke.log"
server_result=FAIL
[ -f "$server_log" ] && grep -q 'Done (' "$server_log" && server_result=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/n5a-server-smoke.log" "$server_result" >> "$TSV"

{
  echo "# 29 机器框架下沉阶段 1 审计（自动生成）"
  echo
  echo "> 由 \`hbm_work/gen/audit_n5a.sh\` 生成；数据源 \`hbm_work/audit/n5a.tsv\`。"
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
