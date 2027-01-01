#!/usr/bin/env bash
# Hydrotreater (A3) audit. Run from project root:
#   bash hbm_work/gen/audit_hydrotreater.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
RES="$MACH/src/main/resources"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/hydrotreater.tsv"; REPORT="$ROOT/分析/118_A3加氢处理审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3"; local r=FAIL; [ -f "$file" ] && grep -Eq "$pattern" "$file" && r=PASS; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check RECIPE        "$JAVA/common/recipe/HydrotreatingRecipe.java" 'class HydrotreatingRecipe'
check RECIPE-REG    "$JAVA/common/init/ModRecipeTypes.java" 'register\("hydrotreating"'
check EMPTY-GUARD   "$JAVA/common/recipe/HydrotreatingRecipe.java" 'Fluids\.EMPTY'
check BEHAVIOR      "$JAVA/common/machine/behavior/HydrotreaterBehavior.java" 'class HydrotreaterBehavior'
check BEH-REG       "$JAVA/common/event/CommonSetupEvents.java" 'HydrotreaterBehavior\.MACHINE'
check POWER         "$JAVA/common/machine/behavior/HydrotreaterBehavior.java" 'MAX_POWER = 1_000_000'
check POWER-OP      "$JAVA/common/machine/behavior/HydrotreaterBehavior.java" 'POWER_PER_OP = 20_000'
check INPUT-OP      "$JAVA/common/machine/behavior/HydrotreaterBehavior.java" 'INPUT_PER_OP = 100'
check H2-PRESSURE   "$JAVA/common/machine/behavior/HydrotreaterBehavior.java" 'HYDROGEN_PRESSURE = 1'
check TANKS         "$JAVA/common/machine/behavior/HydrotreaterBehavior.java" 'OIL_CAPACITY = 64_000'
check OUTPUT-CAP    "$JAVA/common/machine/behavior/HydrotreaterBehavior.java" 'OUTPUT_CAPACITY = 24_000'
check SLOTS         "$JAVA/common/machine/behavior/HydrotreaterBehavior.java" 'SLOT_COUNT = 11'
check CATALYST      "$JAVA/common/machine/behavior/HydrotreaterBehavior.java" 'isCatalyst\(inventory\.getStackInSlot\(CATALYST_SLOT\)\)'
check PRESSURE-NET  "$JAVA/common/machine/behavior/HydrotreaterBehavior.java" 'viewAtPressure'
check MENU          "$JAVA/common/menu/HydrotreaterMenu.java" 'class HydrotreaterMenu'
check MENU-REG      "$JAVA/common/init/ModMenus.java" 'register\("hydrotreater"'
check SCREEN        "$JAVA/client/screen/HydrotreaterScreen.java" 'class HydrotreaterScreen'
check SCREEN-REG    "$JAVA/client/ClientSetupEvents.java" 'ModMenus\.HYDROTREATER'
check TEX           "$JAVA/client/screen/MachineGuiTextures.java" 'gui_hydrotreater\.png'
check PORTS         "$JAVA/common/init/MachinePorts.java" 'machine_hydrotreater"'
check DIRS          "$JAVA/common/init/MachinePortDirections.java" 'machine_hydrotreater"'
check ROLE          "$JAVA/common/init/MachineRegistry.java" 'machine_hydrotreater", MachineRole\.CONSUMER, 1_000_000L'

# One-line entry: sed ranges would spill into the next machine, so match the line itself.
ports=$(grep 'm.put("machine_hydrotreater"' "$JAVA/common/init/MachinePorts.java" \
  | grep -oE 'new BlockPos\(-?[0-9]+, ?-?[0-9]+, ?-?[0-9]+\)' | wc -l)
row PORT-COUNT "MachinePorts.java" "port cells=$ports (expect 4)" "$([ "$ports" -eq 4 ] && echo PASS || echo FAIL)"

recipes=$(ls "$RES"/data/hbm1201machine/recipes/hydrotreating_*.json 2>/dev/null | wc -l)
row RECIPE-COUNT "data/hbm1201machine/recipes/hydrotreating_*.json" "count=$recipes (expect 6)" "$([ "$recipes" -eq 6 ] && echo PASS || echo FAIL)"

for log in hydrotreater-compile.log hydrotreater-machine-publish.log hydrotreater-nuclear-compile.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done

sl="$(ls -t "$LOG"/hydrotreater-server-smoke-2026*.log 2>/dev/null | head -1)"
sr=FAIL
if [ -n "$sl" ] && grep -q 'Done (' "$sl" \
   && ! grep -qE 'Failed to parse recipe|Parsing error' "$sl" \
   && ! grep -qE '\[.*ERROR\]|Exception ticking' "$sl"; then sr=PASS; fi
row LOG-server-smoke "${sl#$ROOT/}" "Done (; parse_errors=0; no errors" "$sr"

rl="$LOG/hydrotreater-server-smoke-run.log"
h2=$(grep -oE 'hydrogen", Amount: [0-9]+' "$rl" 2>/dev/null | grep -oE '[0-9]+' | head -1)
pr=FAIL
if [ -f "$rl" ] && grep -Eq 'oil_ds", Amount: [1-9]' "$rl" \
   && grep -Eq 'sourgas", Amount: [1-9]' "$rl" \
   && [ -n "$h2" ] && [ "$h2" -lt 64000 ] && [ "$h2" -gt 0 ]; then pr=PASS; fi
row LOG-processing "hbm_work/logs/n0/hydrotreater-server-smoke-run.log" \
  'oil + hydrogen(p1) -> oil_ds + sourgas' "$pr"

cr=FAIL
if [ -f "$rl" ] && grep -q 'no catalyst -> no desulfated oil' "$rl" \
   && grep -q 'no catalyst -> energy untouched' "$rl"; then cr=PASS; fi
row LOG-catalyst-gate "hbm_work/logs/n0/hydrotreater-server-smoke-run.log" \
  'catalyst required; energy untouched without it' "$cr"

fr=FAIL
if [ -f "$rl" ] && [ "$(grep -o 'formed: 1b' "$rl" | wc -l)" -ge 2 ]; then fr=PASS; fi
row LOG-formed "hbm_work/logs/n0/hydrotreater-server-smoke-run.log" "both machines formed" "$fr"

{
 echo "# 118 A3 加氢处理审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_hydrotreater.sh\`；数据源 \`hbm_work/audit/hydrotreater.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
 echo; echo "未做：世界内 GUI 视觉验收、管道压力层世界内接管、污染/粒子/音频。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
