#!/usr/bin/env bash
# Electrolyser (A2) audit. Run from project root:
#   bash hbm_work/gen/audit_electrolyser.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
RES="$MACH/src/main/resources"
RESMOD="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main"
COREJAVA="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/electrolyser.tsv"; REPORT="$ROOT/分析/117_A2电解机审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3"; local r=FAIL; [ -f "$file" ] && grep -Eq "$pattern" "$file" && r=PASS; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check RECIPE        "$JAVA/common/recipe/ElectrolysisRecipe.java" 'class ElectrolysisRecipe'
check RECIPE-REG    "$JAVA/common/init/ModRecipeTypes.java" 'register\("electrolysis"'
check EMPTY-GUARD   "$JAVA/common/recipe/ElectrolysisRecipe.java" 'Fluids\.EMPTY'
check BEHAVIOR      "$JAVA/common/machine/behavior/ElectrolyserBehavior.java" 'class ElectrolyserBehavior'
check BEH-REG       "$JAVA/common/event/CommonSetupEvents.java" 'ElectrolyserBehavior\.MACHINE'
check POWER         "$JAVA/common/machine/behavior/ElectrolyserBehavior.java" 'MAX_POWER = 20_000_000'
check USAGE         "$JAVA/common/machine/behavior/ElectrolyserBehavior.java" 'USAGE_BASE = 10_000'
check TANK          "$JAVA/common/machine/behavior/ElectrolyserBehavior.java" 'TANK_CAPACITY = 16_000'
check SLOTS         "$JAVA/common/machine/behavior/ElectrolyserBehavior.java" 'SLOT_COUNT = 14'
check CYCLES        "$JAVA/common/machine/behavior/ElectrolyserBehavior.java" 'overdrive \* 2, 7'
check MENU          "$JAVA/common/menu/ElectrolyserMenu.java" 'class ElectrolyserMenu'
check MENU-REG      "$JAVA/common/init/ModMenus.java" 'register\("electrolyser"'
check SCREEN        "$JAVA/client/screen/ElectrolyserScreen.java" 'class ElectrolyserScreen'
check SCREEN-REG    "$JAVA/client/ClientSetupEvents.java" 'ModMenus\.ELECTROLYSER'
check PORTS         "$JAVA/common/init/MachinePorts.java" 'machine_electrolyser"'
check DIRS          "$JAVA/common/init/MachinePortDirections.java" 'machine_electrolyser"'
check ROLE          "$JAVA/common/init/MachineRegistry.java" 'machine_electrolyser", MachineRole\.CONSUMER, 20_000_000L'
check DUST-ITEM     "$RESMOD/java/org/ffp/hbm1201resource/common/item/LegacyM2ItemData.java" 'LegacyItemInfo\("dust"'
check DUST-LANG-EN  "$RESMOD/resources/assets/hbm1201resource/lang/en_us.json" '"item\.hbm1201resource\.dust"'
check DUST-LANG-ZH  "$RESMOD/resources/assets/hbm1201resource/lang/zh_cn.json" '"item\.hbm1201resource\.dust"'
check WATER-NS      "$RES/data/hbm1201machine/recipes/electrolysis_water.json" '"input": "minecraft:water"'
check WATER-DEFAULT  "$JAVA/common/machine/behavior/ElectrolyserBehavior.java" 'input\.setFluid\(Fluids\.WATER\)'
check CORE-EMPTY     "$COREJAVA/api/fluid/HbmFluidTank.java" 'canonical == Fluids\.EMPTY'
check CORE-LOAD      "$COREJAVA/api/fluid/HbmFluidTank.java" 'stored == Fluids\.EMPTY'
check TRIM-ELECTRO   "$JAVA/common/init/ManualSliceManifests.java" 'ELECTROLYSER_BOUNDS'
check TRIM-FLUIDTANK "$JAVA/common/init/ManualSliceManifests.java" 'FLUIDTANK_BOUNDS'
check TRIM-OBSOLETE  "$JAVA/common/init/ManualSliceManifests.java" 'obsoleteCells'
check TRIM-MIGRATE   "$JAVA/common/blockentity/MachineBlockEntity.java" 'removeObsoleteParts'
check TRIM-SELF      "$JAVA/common/blockentity/SlicedMachinePartBlockEntity.java" 'isObsolete'
check FORM-RESULT    "$JAVA/common/init/SliceMultiblock.java" 'record PlacementResult'
check FORM-SOFT      "$JAVA/common/init/SliceMultiblock.java" 'canBeReplaced'
check FORM-GATE      "$JAVA/common/block/MachineBlock.java" 'result\.complete\(\)'
check FORM-PREPARE   "$JAVA/common/block/MachineBlock.java" 'getStateForPlacement'
check FORM-RETRY     "$JAVA/common/event/MachineChunkEvents.java" 'retryIncomplete'
check S3-POS         "$COREJAVA/client/machine/MachinePartModelData.java" 'ModelProperty<BlockPos> POS'
check S3-WARM        "$COREJAVA/client/machine/MultiblockSliceGeometry.java" 'warm\(BlockPos\.ZERO\)'
check S3-QUEUE       "$COREJAVA/client/machine/MultiblockSliceBakedModel.java" 'queueBake'
check S3-DIRTY       "$COREJAVA/client/machine/MultiblockSliceBakedModel.java" 'setBlocksDirty'
check P1-PART-ITEM   "$JAVA/common/item/SlicedMachinePartItem.java" 'updatePlacementContext'
check P1-SHAPE-CACHE "$JAVA/common/init/SliceMultiblock.java" 'BOUNDING_SHAPES'
check P1-WHOLE-CAP   "$JAVA/common/init/MachineShapes.java" 'clipToMaster'

ports=$(sed -n '/m.put("machine_electrolyser"/,/));/p' "$JAVA/common/init/MachinePorts.java" \
  | grep -oE 'new BlockPos\(-?[0-9]+, ?-?[0-9]+, ?-?[0-9]+\)' | wc -l)
row PORT-COUNT "MachinePorts.java" "port cells=$ports (expect 16)" "$([ "$ports" -eq 16 ] && echo PASS || echo FAIL)"

recipes=$(ls "$RES"/data/hbm1201machine/recipes/electrolysis_*.json 2>/dev/null | wc -l)
row RECIPE-COUNT "data/hbm1201machine/recipes/electrolysis_*.json" "count=$recipes (expect 8)" "$([ "$recipes" -eq 8 ] && echo PASS || echo FAIL)"

for log in electrolyser-compile.log electrolyser-resource-publish.log electrolyser-machine-publish.log \
           electrolyser-machine-publish2.log electrolyser-nuclear-compile.log \
           water-fix-core-publish.log water-fix-machine-publish.log water-fix-nuclear-compile.log \
           render-fix-compile.log render-fix-machine-publish.log render-fix-machine-publish3.log \
           s1-compile.log s1-compile5.log s1-machine-publish.log \
           s3-core-publish.log s3-machine-publish.log p1-cleanup-machine-publish.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done

sl="$(ls -t "$LOG"/electrolyser-server-smoke-2026*.log 2>/dev/null | head -1)"
sr=FAIL
if [ -n "$sl" ] && grep -q 'Done (' "$sl" \
   && ! grep -qE 'Failed to parse recipe|Parsing error' "$sl" \
   && ! grep -qE '\[.*ERROR\]|Exception ticking' "$sl"; then sr=PASS; fi
row LOG-server-smoke "${sl#$ROOT/}" "Done (; parse_errors=0; no errors" "$sr"

rl="$LOG/electrolyser-server-smoke-run2.log"
wr=FAIL
if [ -f "$rl" ] && grep -Eq 'hydrogen", Amount: [1-9]' "$rl" && grep -Eq 'oxygen", Amount: [1-9]' "$rl"; then wr=PASS; fi
row LOG-processing-water "hbm_work/logs/n0/electrolyser-server-smoke-run2.log" \
  '16000 water + FE -> hydrogen + oxygen' "$wr"

pr=FAIL
if [ -f "$rl" ] && grep -Eq 'chlorine", Amount: [1-9]' "$rl" \
   && grep -Eq 'hbm1201resource:dust", Count: [1-9]' "$rl"; then pr=PASS; fi
row LOG-processing-byproduct "hbm_work/logs/n0/electrolyser-server-smoke-run2.log" \
  'potassium_chloride -> chlorine + dust' "$pr"

fr=FAIL
if [ -f "$rl" ] && [ "$(grep -o 'formed: 1b' "$rl" | wc -l)" -ge 3 ]; then fr=PASS; fi
row LOG-formed "hbm_work/logs/n0/electrolyser-server-smoke-run2.log" "all machines formed" "$fr"

wr2=FAIL
if [ -f "$rl" ] && grep -q 'PASS  water bucket fills input tank' "$rl" \
   && grep -q 'PASS  water bucket -> empty bucket in slot 6' "$rl" \
   && grep -q 'PASS  EMPTY save migrated to water' "$rl"; then wr2=PASS; fi
row LOG-water-fill "hbm_work/logs/n0/electrolyser-server-smoke-run2.log" \
  'bucket fills t0; empty bucket in slot 6; EMPTY save migrated' "$wr2"

mr=FAIL
if [ -f "$LOG/slice-migration-run.log" ] && grep -q '\[slice-migration\] PASS' "$LOG/slice-migration-run.log"; then mr=PASS; fi
row LOG-slice-migration "hbm_work/logs/n0/slice-migration-run.log" \
  'stale overhang parts removed on reload; kept parts survive' "$mr"

fr2=FAIL
if [ -f "$LOG/s1-formation-run.log" ] && grep -q '\[s1\] PASS' "$LOG/s1-formation-run.log"; then fr2=PASS; fi
row LOG-s1-formation "hbm_work/logs/n0/s1-formation-run.log" \
  'soft replaced; hard blocked; clear -> completes; partial shell cleaned' "$fr2"

{
 echo "# 117 A2 电解机审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_electrolyser.sh\`；数据源 \`hbm_work/audit/electrolyser.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
 echo; echo "未做：世界内 GUI 视觉验收、金属/铸造模式（硝酸罐）、污染/粒子/音频、端口世界内接管验收、"
 echo "储罐/电解机多余切片清理后的世界内视觉验收。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
