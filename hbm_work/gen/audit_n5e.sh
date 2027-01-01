#!/usr/bin/env bash
# N5e sinking stage 2/3 audit. Run from the project root:
#   bash hbm_work/gen/audit_n5e.sh
# Writes hbm_work/audit/n5e.tsv and 分析/30_机器框架下沉阶段2-3审计.md.
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
MACHINE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine"
OUT_DIR="$ROOT/hbm_work/audit"
TSV="$OUT_DIR/n5e.tsv"
REPORT="$ROOT/分析/30_机器框架下沉阶段2-3审计.md"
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

# --- stage 2: core contracts/base classes ---
check API-behavior "$CORE/api/machine/MachineBehavior.java" 'interface MachineBehavior' PASS
check API-host "$CORE/api/machine/MachineHost.java" 'interface MachineHost' PASS
check API-role "$CORE/api/machine/MachineRole.java" 'enum MachineRole' PASS
check API-shape "$CORE/api/machine/MachineShapeProvider.java" 'interface MachineShapeProvider' PASS
check BASE-be "$CORE/common/machine/AbstractMachineBlockEntity.java" 'class AbstractMachineBlockEntity' PASS
check BASE-block "$CORE/common/machine/AbstractMachineBlock.java" 'class AbstractMachineBlock' PASS
check BASE-no-content-be "$CORE/common/machine/AbstractMachineBlockEntity.java" 'MachinePorts|SliceManifests|MachineFootprints|hbm1201machine' EXPECT_ABSENT
check MACHINE-be-extends "$MACHINE/common/blockentity/MachineBlockEntity.java" 'extends AbstractMachineBlockEntity' PASS
check MACHINE-block-extends "$MACHINE/common/block/MachineBlock.java" 'extends AbstractMachineBlock' PASS
check MACHINE-shape-provider "$MACHINE/common/init/MachineShapes.java" 'MachineShapeProvider' PASS

# --- stage 3: render framework in core client ---
check RENDER-geometry "$CORE/client/machine/MultiblockSliceGeometry.java" 'class MultiblockSliceGeometry' PASS
check RENDER-baked "$CORE/client/machine/MultiblockSliceBakedModel.java" 'class MultiblockSliceBakedModel' PASS
check RENDER-loader "$CORE/client/machine/MultiblockSliceLoader.java" 'class MultiblockSliceLoader' PASS
check RENDER-registry "$CORE/client/machine/SliceManifestRegistry.java" 'class SliceManifestRegistry' PASS
check RENDER-offset "$CORE/client/machine/MachinePartModelData.java" 'ModelProperty<BlockPos> OFFSET' PASS
check RENDER-no-machine-import "$CORE/client/machine/MultiblockSliceBakedModel.java" 'org\.ffp\.hbm1201machine' EXPECT_ABSENT
check RENDER-loader-default-ns "$CORE/client/machine/MultiblockSliceLoader.java" 'namespace' PASS
check MACHINE-alias "$MACHINE/client/model/MultiblockSliceLoader.java" 'hbm1201core.client.machine.MultiblockSliceLoader' PASS
check MACHINE-registry-populate "$MACHINE/client/ClientSetupEvents.java" 'SliceManifestRegistry.register' PASS
check MACHINE-part-offset "$MACHINE/common/blockentity/SlicedMachinePartBlockEntity.java" 'MachinePartModelData.OFFSET' PASS
check MACHINE-core-setup "$CORE/client/CoreClientSetupEvents.java" 'event.register\("slice"' PASS

for f in \
  "$CORE/api/machine/MachineBehavior.java" \
  "$CORE/api/machine/MachineHost.java" \
  "$CORE/api/machine/MachineRole.java" \
  "$CORE/api/machine/MachineShapeProvider.java" \
  "$CORE/common/machine/AbstractMachineBlockEntity.java" \
  "$CORE/common/machine/AbstractMachineBlock.java" \
  "$CORE/client/machine/MultiblockSliceBakedModel.java" \
  "$CORE/client/machine/MultiblockSliceLoader.java" \
  "$MACHINE/common/block/MachineBlock.java" \
  "$MACHINE/common/blockentity/MachineBlockEntity.java"; do
  lines=$(wc -l < "$f")
  result=PASS
  [ "$lines" -le 500 ] || result=FAIL
  printf 'SIZE-%s\t%s\tlines=%s\t%s\n' "$(basename "$f" .java)" "${f#$ROOT/}" "$lines" "$result" >> "$TSV"
done

for log in n5e-core-publish.log n5e-machine-compile.log n5e-machine-publish.log n5e-nuclear-compile.log n5e-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"
  result=FAIL
  [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && result=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$result" >> "$TSV"
done

server_log="$ROOT/hbm_work/logs/n0/n5e-server-smoke.log"
server_result=FAIL
[ -f "$server_log" ] && grep -q 'Done (' "$server_log" && server_result=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/n5e-server-smoke.log" "$server_result" >> "$TSV"

{
  echo "# 30 机器框架下沉阶段 2/3 审计（自动生成）"
  echo
  echo "> 由 \`hbm_work/gen/audit_n5e.sh\` 生成；数据源 \`hbm_work/audit/n5e.tsv\`。"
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
