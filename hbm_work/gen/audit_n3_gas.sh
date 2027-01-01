#!/usr/bin/env bash
# N3 diagnostics + gas seam audit. Run from the project root:
#   bash hbm_work/gen/audit_n3_gas.sh
# Writes hbm_work/audit/n3-gas.tsv and 分析/19_N3气体预留与诊断审计.md (report generated from TSV).
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
MACHINE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine"
RES="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine"
OUT_DIR="$ROOT/hbm_work/audit"
TSV="$OUT_DIR/n3-gas.tsv"
REPORT="$ROOT/分析/19_N3气体预留与诊断审计.md"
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

# --- gas seam ---
check GAS-nodekind "$CORE/api/network/NodeKind.java" 'GAS' PASS
check GAS-networkkey "$CORE/api/network/NetworkKey.java" 'NetworkKey gas\(' PASS
check GAS-registry "$CORE/common/network/nodes/NetworkRegistry.java" 'NodeGraph gas\(' PASS
check GAS-registry-ifpresent "$CORE/common/network/nodes/NetworkRegistry.java" 'gasIfPresent' PASS
check GAS-fluid-helper "$CORE/api/fluid/FluidIds.java" 'isGaseous\(' PASS
check GAS-command "$CORE/common/event/CommandEvents.java" 'case "gas"' PASS
check GAS-no-transport "$CORE/common/network/nodes/GasNet.java" 'class GasNet' EXPECT_ABSENT

# --- stats ---
check STATS-field "$CORE/common/network/nodes/NodeGraph.java" 'totalTransfer' PASS
check STATS-record "$CORE/common/network/nodes/NodeGraph.java" 'recordTransfer' PASS
check STATS-energy "$CORE/common/network/nodes/EnergyNetwork.java" 'recordTransfer\(used\)' PASS
check STATS-fluid "$CORE/common/network/nodes/FluidNetwork.java" 'recordTransfer\(moved\)' PASS
check STATS-item "$CORE/common/network/nodes/ItemNet.java" 'recordTransfer' PASS
check STATS-command "$CORE/common/event/CommandEvents.java" 'lastTransfer=%d totalTransfer=%d' PASS
check STATS-reset "$CORE/common/event/CommandEvents.java" 'resetTransferStats' PASS

# --- analyzer item ---
check ANALYZER-class "$MACHINE/common/item/NetworkAnalyzerItem.java" 'class NetworkAnalyzerItem' PASS
check ANALYZER-common-only "$MACHINE/common/item/NetworkAnalyzerItem.java" 'import .*client' EXPECT_ABSENT
check ANALYZER-register "$MACHINE/common/init/ModItems.java" 'NETWORK_ANALYZER' PASS
check ANALYZER-tab "$MACHINE/common/init/ModCreativeTabs.java" 'NETWORK_ANALYZER' PASS
check ANALYZER-model "$RES/models/item/network_analyzer.json" 'item/network_analyzer' PASS
check ANALYZER-texture "$RES/textures/item/network_analyzer.png" '.' PASS
check ANALYZER-lang-en "$RES/lang/en_us.json" 'network_analyzer' PASS
check ANALYZER-lang-zh "$RES/lang/zh_cn.json" 'network_analyzer' PASS

# --- class-size red line ---
for f in \
  "$CORE/common/network/nodes/NodeGraph.java" \
  "$CORE/common/event/CommandEvents.java" \
  "$MACHINE/common/item/NetworkAnalyzerItem.java" \
  "$MACHINE/common/blockentity/ItemEndpointBlockEntity.java"; do
  [ -f "$f" ] || continue
  lines=$(wc -l < "$f")
  result=PASS
  [ "$lines" -le 500 ] || result=FAIL
  printf 'SIZE-%s\t%s\tlines=%s\t%s\n' "$(basename "$f" .java)" "${f#$ROOT/}" "$lines" "$result" >> "$TSV"
done

# --- build/smoke evidence ---
for log in n3b-core-publish.log n3b-machine-publish.log n3b-nuclear-compile.log n3b-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"
  result=FAIL
  [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && result=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$result" >> "$TSV"
done

# The server is stopped by force after startup, so BUILD FAILED is expected.
server_log="$ROOT/hbm_work/logs/n0/n3b-server-smoke.log"
server_result=FAIL
[ -f "$server_log" ] && grep -q 'Done (' "$server_log" && server_result=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/n3b-server-smoke.log" "$server_result" >> "$TSV"

{
  echo "# 19 N3 诊断 + 气体预留审计（自动生成）"
  echo
  echo "> 由 \`hbm_work/gen/audit_n3_gas.sh\` 生成；数据源 \`hbm_work/audit/n3-gas.tsv\`。"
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
