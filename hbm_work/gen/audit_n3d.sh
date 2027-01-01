#!/usr/bin/env bash
# N3d cable six-way appearance audit. Run from the project root:
#   bash hbm_work/gen/audit_n3d.sh
# Writes hbm_work/audit/n3d.tsv and 分析/21_N3d电缆6向审计.md.
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACHINE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine"
RES="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine"
OUT_DIR="$ROOT/hbm_work/audit"
TSV="$OUT_DIR/n3d.tsv"
REPORT="$ROOT/分析/21_N3d电缆6向审计.md"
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

check BLOCK-six-props "$MACHINE/common/block/CableBlock.java" 'BooleanProperty NORTH' PASS
check BLOCK-shapes "$MACHINE/common/block/CableBlock.java" 'SHAPES\[' PASS
check BLOCK-arm-shape "$MACHINE/common/block/CableBlock.java" 'VoxelShape arm\(' PASS
check BLOCK-capability "$MACHINE/common/block/CableBlock.java" 'ForgeCapabilities.ENERGY' PASS
check BLOCK-no-occlusion "$MACHINE/common/block/CableBlock.java" 'noOcclusion' PASS
check BLOCK-update "$MACHINE/common/block/CableBlock.java" 'updateConnections' PASS
check BE-onload-update "$MACHINE/common/blockentity/CableBlockEntity.java" 'updateConnections' PASS

check MODEL-core "$RES/models/block/cable_core.json" 'cable' PASS
for arm in north south east west up down; do
  check "MODEL-arm-$arm" "$RES/models/block/cable_arm_$arm.json" 'cable' PASS
done
for state in cable cable_mv cable_hv cable_ev; do
  check "STATE-$state" "$RES/blockstates/$state.json" '"multipart"' PASS
done
check ITEM-cube "$RES/models/item/cable.json" 'block/cable' PASS

lines=$(wc -l < "$MACHINE/common/block/CableBlock.java")
result=PASS
[ "$lines" -le 500 ] || result=FAIL
printf 'SIZE-CableBlock\t%s\tlines=%s\t%s\n' "${MACHINE#$ROOT/}/common/block/CableBlock.java" "$lines" "$result" >> "$TSV"

for log in n3d-machine-compile.log n3d-machine-publish.log n3d-nuclear-compile.log n3d-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"
  result=FAIL
  [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && result=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$result" >> "$TSV"
done

server_log="$ROOT/hbm_work/logs/n0/n3d-server-smoke.log"
server_result=FAIL
[ -f "$server_log" ] && grep -q 'Done (' "$server_log" && server_result=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/n3d-server-smoke.log" "$server_result" >> "$TSV"

{
  echo "# 21 N3d 电缆 6 向审计（自动生成）"
  echo
  echo "> 由 \`hbm_work/gen/audit_n3d.sh\` 生成；数据源 \`hbm_work/audit/n3d.tsv\`。"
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
