#!/usr/bin/env bash
# furnace_steel audit. Run from project root:
#   bash hbm_work/gen/audit_furnace_steel.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
GUI="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_furnace_steel.png"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/furnace_steel.tsv"; REPORT="$ROOT/分析/61_furnace_steel审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check BEHAVIOR "$JAVA/common/machine/behavior/FurnaceSteelBehavior.java" 'class FurnaceSteelBehavior' PASS
check HEAT "$JAVA/common/machine/behavior/FurnaceSteelBehavior.java" 'IHeatSource' PASS
check PROCESS "$JAVA/common/machine/behavior/FurnaceSteelBehavior.java" 'PROCESS_TIME = 40_000' PASS
check MAXHEAT "$JAVA/common/machine/behavior/FurnaceSteelBehavior.java" 'MAX_HEAT = 100_000' PASS
check SLOTS "$JAVA/common/machine/behavior/FurnaceSteelBehavior.java" 'SLOT_COUNT = 6' PASS
check BONUS "$JAVA/common/machine/behavior/FurnaceSteelBehavior.java" 'bonus\[index\]' PASS
check MENU "$JAVA/common/menu/FurnaceSteelMenu.java" 'class FurnaceSteelMenu' PASS
check SCREEN "$JAVA/client/screen/FurnaceSteelScreen.java" 'class FurnaceSteelScreen' PASS
check MENU-REG "$JAVA/common/init/ModMenus.java" 'FURNACE_STEEL' PASS
check SCREEN-REG "$JAVA/client/ClientSetupEvents.java" 'FURNACE_STEEL' PASS
check BEHAVIOR-REG "$JAVA/common/event/CommonSetupEvents.java" 'FurnaceSteelBehavior.MACHINE' PASS
check ROLE "$JAVA/common/init/MachineRegistry.java" 'furnace_steel.*PASSIVE' PASS
check FORM-ORDER "$JAVA/common/block/MachineBlock.java" 'largeMultiblock && !sliced && !be.isFormed' PASS
check CELLS-TOP "$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core/api/world/MultiblockHelper.java" 'dx == 0 && dz == 0 && y == 0' PASS
check DIRECT-GLOBAL "$JAVA/common/block/MachineBlock.java" 'ASSEMBLY_ENABLED = false' PASS
check DIRECT-SHAPE "$JAVA/common/init/MachineBoxes.java" 'furnace_steel.*1.0, 2.0, 1.0' PASS
check DIRECT-FALLBACK "$JAVA/common/init/MachineShapes.java" 'MachineBlock.ASSEMBLY_ENABLED' PASS
row GUI-EXISTS "${GUI#$ROOT/}" "exists=$([ -f "$GUI" ] && echo 1 || echo 0)" "$([ -f "$GUI" ] && echo PASS || echo FAIL)"

for log in global-direct-compile.log global-direct-machine-publish.log global-direct-nuclear-compile.log global-direct-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/global-direct-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/global-direct-server-smoke.log" "Done (startup)" "$sr"
parse=$(grep -icE 'Failed to parse recipe|Parsing error' "$sl" 2>/dev/null || true); parse=${parse:-0}
row LOG-recipe-parse "hbm_work/logs/n0/global-direct-server-smoke.log" "parse_errors=$parse" "$([ "$parse" -eq 0 ] && echo PASS || echo FAIL)"
missing=$(grep -icE 'missing texture|unable to load model.*hbm1201resource|FileNotFoundException.*hbm1201resource' "$LOG/global-direct-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/global-direct-client-smoke.log" "resource_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 61 furnace_steel 审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_furnace_steel.sh\`；数据源 \`hbm_work/audit/furnace_steel.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
