#!/usr/bin/env bash
# N1/N2 close-out audit. Run from the project root:
#   bash hbm_work/gen/audit_n1n2_close.sh
# Writes hbm_work/audit/n1n2-close.tsv and 分析/17_N1N2收尾审计.md (report generated from the TSV).
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
MACHINE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine"
OUT_DIR="$ROOT/hbm_work/audit"
TSV="$OUT_DIR/n1n2-close.tsv"
REPORT="$ROOT/分析/17_N1N2收尾审计.md"
mkdir -p "$OUT_DIR"

check() {
  local id="$1" file="$2" pattern="$3" expect="$4"
  local result=FAIL
  local matched=0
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

check N1-range "$MACHINE/common/blockentity/ItemEndpointBlockEntity.java" 'TIER_RANGES' PASS
check N1-range-check "$MACHINE/common/blockentity/ItemEndpointBlockEntity.java" 'distSqr\(targetPos\)' PASS
check N1-send-order "$MACHINE/common/blockentity/ItemEndpointBlockEntity.java" 'enum SendOrder' PASS
check N1-receive-order "$MACHINE/common/blockentity/ItemEndpointBlockEntity.java" 'enum ReceiveOrder' PASS
check N1-order-nbt "$MACHINE/common/blockentity/ItemEndpointBlockEntity.java" 'sendOrder.*ordinal|putByte\("sendOrder"' PASS
check N1-tag-filter "$MACHINE/common/blockentity/ItemEndpointBlockEntity.java" 'getTags\(\).*anyMatch|filterMatches' PASS
check N1-ui-freeze "$MACHINE/common/blockentity/ItemEndpointBlockEntity.java" 'FILTERS_ENABLED = false' PASS
check N2-priority-api "$CORE/api/fluid/FluidPriority.java" 'enum FluidPriority' PASS
check N2-priority-storage "$CORE/api/fluid/HbmFluidStorage.java" 'getPriority' PASS
check N2-priority-settle "$CORE/common/network/nodes/FluidNetwork.java" 'groupByPriority' PASS
check N2-priority-scratch "$CORE/common/network/nodes/FluidScratch.java" 'demandByPriority' PASS
check N2-foreign-refs "$CORE/common/network/nodes/NodeGraph.java" 'registerForeign' PASS
check N2-foreign-energy "$CORE/common/network/nodes/EnergyNet.java" 'registerForeign' PASS
check N2-foreign-fluid "$CORE/common/network/nodes/FluidNet.java" 'registerForeign' PASS
check N2-foreign-cable "$MACHINE/common/blockentity/CableBlockEntity.java" 'refreshForeignNeighbors' PASS
check N2-foreign-pipe "$MACHINE/common/blockentity/FluidPipeBlockEntity.java" 'refreshForeignNeighbors' PASS
check N2-foreign-gate "$MACHINE/common/blockentity/FluidPipeBlockEntity.java" 'networkForeignInterop' PASS
check N2-bounded-probe "$CORE/common/network/nodes/FluidNetwork.java" 'new FluidStack\(fluid, speed\)' PASS
check N2-canonical-fluid "$CORE/api/fluid/FluidIds.java" 'canonical\(' PASS
check N2-canonical-used "$CORE/common/network/nodes/FluidNetwork.java" 'FluidIds.isSame' PASS
check N0-no-static-maps "$CORE/common/network/nodes/EnergyNet.java" 'static.*Map' EXPECT_ABSENT
check N0-no-static-maps-fluid "$CORE/common/network/nodes/FluidNet.java" 'static.*Map' EXPECT_ABSENT
check N0-no-static-maps-item "$CORE/common/network/nodes/ItemNet.java" 'static.*Map' EXPECT_ABSENT

# Class-size red line (<=500 lines) for files touched in this batch.
for f in \
  "$CORE/common/network/nodes/NodeGraph.java" \
  "$CORE/common/network/nodes/FluidNetwork.java" \
  "$CORE/common/network/nodes/FluidScratch.java" \
  "$CORE/api/fluid/HbmFluidTank.java" \
  "$MACHINE/common/blockentity/ItemEndpointBlockEntity.java" \
  "$MACHINE/common/blockentity/CableBlockEntity.java" \
  "$MACHINE/common/blockentity/FluidPipeBlockEntity.java"; do
  lines=$(wc -l < "$f")
  result=PASS
  [ "$lines" -le 500 ] || result=FAIL
  printf 'SIZE-%s\t%s\tlines=%s\t%s\n' "$(basename "$f" .java)" "${f#$ROOT/}" "$lines" "$result" >> "$TSV"
done

# Build/smoke evidence (existence + tail status) is recorded as rows too.
for log in n1n2-core-publish.log n1n2-machine-publish.log n1n2-nuclear-compile.log n1n2-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"
  result=FAIL
  [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && result=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$result" >> "$TSV"
done

# The dedicated server was stopped by force after startup, so BUILD FAILED is expected.
server_log="$ROOT/hbm_work/logs/n0/n1n2-server-smoke.log"
server_result=FAIL
[ -f "$server_log" ] && grep -q 'Done (' "$server_log" && server_result=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/n1n2-server-smoke.log" "$server_result" >> "$TSV"

# Generate the markdown report from the TSV (no hand-written results).
{
  echo "# 17 N1/N2 收尾审计（自动生成）"
  echo
  echo "> 由 \`hbm_work/gen/audit_n1n2_close.sh\` 生成；数据源 \`hbm_work/audit/n1n2-close.tsv\`。"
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
