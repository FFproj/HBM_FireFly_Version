#!/usr/bin/env bash
# N6a API completion audit. Run from the project root:
#   bash hbm_work/gen/audit_n6a.sh
# Writes hbm_work/audit/n6a.tsv and 分析/32_API完成审计.md.
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
MACHINE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine"
OUT_DIR="$ROOT/hbm_work/audit"
TSV="$OUT_DIR/n6a.tsv"
REPORT="$ROOT/分析/32_API完成审计.md"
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

check API-registry "$CORE/common/machine/MachineBehaviors.java" 'public final class MachineBehaviors' PASS
check API-registry-register "$CORE/common/machine/MachineBehaviors.java" 'public static void register' PASS
check API-simple-def "$CORE/api/machine/SimpleMachineDefinition.java" 'record SimpleMachineDefinition' PASS
check API-doc "$ROOT/docs/API.md" 'API_VERSION' PASS
check API-template "$ROOT/docs/ADDON_TEMPLATE.md" 'AbstractMachineBlockEntity' PASS
check MACHINE-registers-behaviors "$MACHINE/common/event/CommonSetupEvents.java" 'MachineBehaviors.register' PASS
check MACHINE-be-type-ctor "$MACHINE/common/blockentity/MachineBlockEntity.java" 'BlockEntityType<\? extends MachineBlockEntity>' PASS
check INTERNAL-nodegraph "$CORE/common/network/nodes/NodeGraph.java" '@ApiStatus.Internal' PASS
check INTERNAL-networkregistry "$CORE/common/network/nodes/NetworkRegistry.java" '@ApiStatus.Internal' PASS
check INTERNAL-node "$CORE/common/network/nodes/Node.java" '@ApiStatus.Internal' PASS
check INTERNAL-energy "$CORE/common/network/nodes/EnergyNetwork.java" '@ApiStatus.Internal' PASS
check INTERNAL-fluid "$CORE/common/network/nodes/FluidNetwork.java" '@ApiStatus.Internal' PASS
check INTERNAL-capability "$CORE/common/network/nodes/CapabilityLookup.java" '@ApiStatus.Internal' PASS
check INTERNAL-energybe "$CORE/common/blockentity/EnergyBlockEntity.java" '@ApiStatus.Internal' PASS
check INTERNAL-config "$CORE/common/config/Config.java" '@ApiStatus.Internal' PASS

for f in \
  "$CORE/common/machine/MachineBehaviors.java" \
  "$CORE/api/machine/SimpleMachineDefinition.java" \
  "$MACHINE/common/event/CommonSetupEvents.java" \
  "$MACHINE/common/blockentity/MachineBlockEntity.java"; do
  lines=$(wc -l < "$f")
  result=PASS
  [ "$lines" -le 500 ] || result=FAIL
  printf 'SIZE-%s\t%s\tlines=%s\t%s\n' "$(basename "$f" .java)" "${f#$ROOT/}" "$lines" "$result" >> "$TSV"
done

for log in n6a-core-publish.log n6a-machine-compile.log n6a-machine-publish.log n6a-nuclear-compile.log n6a-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"
  result=FAIL
  [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && result=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$result" >> "$TSV"
done

server_log="$ROOT/hbm_work/logs/n0/n6a-server-smoke.log"
server_result=FAIL
[ -f "$server_log" ] && grep -q 'Done (' "$server_log" && server_result=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/n6a-server-smoke.log" "$server_result" >> "$TSV"

{
  echo "# 32 API 完成审计（自动生成）"
  echo
  echo "> 由 \`hbm_work/gen/audit_n6a.sh\` 生成；数据源 \`hbm_work/audit/n6a.tsv\`。"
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
