#!/usr/bin/env bash
# Vacuum distillation audit. Run from project root:
#   bash hbm_work/gen/audit_vacuum_distill.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
DATA="$MACH/src/main/resources/data/hbm1201machine/recipes"
GUI="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_vacuum_distill.png"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/vacuum_distill.tsv"; REPORT="$ROOT/分析/93_真空蒸馏审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check RECIPE        "$JAVA/common/recipe/VacuumDistillRecipe.java" 'class VacuumDistillRecipe' PASS
check RECIPE-4OUT   "$JAVA/common/recipe/VacuumDistillRecipe.java" 'outputs.size\(\) != 4' PASS
check TYPE          "$JAVA/common/init/ModRecipeTypes.java" 'VACUUM_DISTILL' PASS
check SERIALIZER    "$JAVA/common/init/ModRecipeTypes.java" 'vacuum_distill' PASS
check BEHAVIOR      "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'class VacuumDistillBehavior' PASS
check POWER         "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'MAX_POWER = 1_000_000L' PASS
check POWER-OP      "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'POWER_PER_OP = 10_000' PASS
check INPUT-CAP     "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'INPUT_CAPACITY = 64_000' PASS
check OUTPUT-CAP    "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'OUTPUT_CAPACITY = 24_000' PASS
check PRESSURE      "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'setPressure\(2\)' PASS
check PRESSURE-VIEW "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'pressure == 2' PASS
check SIDE-MODE     "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'setFluidSideMode' PASS
check SIDE-PORT     "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'fluidHandlerForPort' PASS
check SIDE-DIRS     "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'MachinePortDirections\.of' PASS
check SIDE-SAVE     "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'side_" \+ side' PASS
check CORE-HOOK     "$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core/api/machine/MachineBehavior.java" 'fluidHandlerForPort' PASS
check PART-CAP      "$JAVA/common/capability/PartCapabilityProvider.java" 'fluidHandlerForPort' PASS
check PIPE-GATE     "$JAVA/common/block/FluidPipeBlock.java" 'be\.getCapability\(ForgeCapabilities\.FLUID_HANDLER' PASS
check SIDE-NEIGHBOR "$JAVA/common/block/MachineBlock.java" 'updateNeighborsAt\(pos, state\.getBlock\(\)\)' PASS
check PART-NEIGHBOR "$JAVA/common/block/SlicedMachinePartBlock.java" 'updateNeighborsAt\(pos, state\.getBlock\(\)\)' PASS
check MENU          "$JAVA/common/menu/VacuumDistillMenu.java" 'class VacuumDistillMenu' PASS
check SCREEN        "$JAVA/client/screen/VacuumDistillScreen.java" 'class VacuumDistillScreen' PASS
check MENU-REG      "$JAVA/common/init/ModMenus.java" 'VACUUM_DISTILL' PASS
check SCREEN-REG    "$JAVA/client/ClientSetupEvents.java" 'VACUUM_DISTILL' PASS
check BEH-REG       "$JAVA/common/event/CommonSetupEvents.java" 'VacuumDistillBehavior.MACHINE' PASS
check ENERGY-DEF    "$JAVA/common/init/MachineRegistry.java" 'machine_vacuum_distill.*1_000_000L' PASS
check GUI-TEX       "$JAVA/client/screen/MachineGuiTextures.java" 'gui_vacuum_distill' PASS

row GUI-EXISTS "hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_vacuum_distill.png" "exists=$([ -f "$GUI" ] && echo 1 || echo 0)" "$([ -f "$GUI" ] && echo PASS || echo FAIL)"
row MODEL-EXISTS "hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines/machine_vacuum_distill.obj" "exists=$([ -f "$MACH/src/main/resources/assets/hbm1201machine/models/machines/machine_vacuum_distill.obj" ] && echo 1 || echo 0)" "$([ -f "$MACH/src/main/resources/assets/hbm1201machine/models/machines/machine_vacuum_distill.obj" ] && echo PASS || echo FAIL)"

for j in vacuum_distill_oil.json vacuum_distill_oil_ds.json; do
  check "JSON-$j" "$DATA/$j" 'hbm1201machine:vacuum_distill' PASS
done
recipes=$(grep -rl 'hbm1201machine:vacuum_distill' "$DATA" | wc -l)
row COUNT-recipes "data/hbm1201machine/recipes" "recipes=$recipes" "$([ "$recipes" -eq 2 ] && echo PASS || echo FAIL)"

for log in vacuum-compile.log vacuum-machine-publish.log vacuum-nuclear-compile.log vacuum-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/vacuum-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/vacuum-server-smoke.log" "Done (startup)" "$sr"
parse=$(grep -icE 'Failed to parse recipe|Parsing error' "$sl" 2>/dev/null || true); parse=${parse:-0}
row LOG-recipe-parse "hbm_work/logs/n0/vacuum-server-smoke.log" "parse_errors=$parse" "$([ "$parse" -eq 0 ] && echo PASS || echo FAIL)"
missing=$(grep -icE 'missing texture|Unable to load model.*hbm1201machine' "$LOG/vacuum-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/vacuum-client-smoke.log" "asset_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

profile="$(cygpath -m "$MACH/run/devmonitor-profile.json")"
metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length,Object.values(d.eventHandlers||{}).filter(v=>v&&v.neverFired).length,(d.threadConfusion||[]).filter(v=>v&&v.suspicious).length].join(','))" "$profile" 2>/dev/null || echo '?,?,?,?')
row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" '0,0,0,0' "$([ "$metrics" = '0,0,0,0' ] && echo PASS || echo FAIL)"

{
 echo "# 93 真空蒸馏审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_vacuum_distill.sh\`；数据源 \`hbm_work/audit/vacuum_distill.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
