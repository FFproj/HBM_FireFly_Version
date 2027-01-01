#!/usr/bin/env bash
# Refinery audit. Run from project root:
#   bash hbm_work/gen/audit_refinery.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
DATA="$MACH/src/main/resources/data/hbm1201machine/recipes"
GUI="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_refinery.png"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/refinery.tsv"; REPORT="$ROOT/分析/103_精炼厂审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3"; local r=FAIL; [ -f "$file" ] && grep -Eq "$pattern" "$file" && r=PASS; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check RECIPE        "$JAVA/common/recipe/RefineryRecipe.java" 'class RefineryRecipe' PASS
check RECIPE-4OUT   "$JAVA/common/recipe/RefineryRecipe.java" 'outputs.size\(\) != 4' PASS
check RECIPE-SOLID  "$JAVA/common/recipe/RefineryRecipe.java" 'ItemStack solid' PASS
check TYPE          "$JAVA/common/init/ModRecipeTypes.java" 'REFINERY' PASS
check BEHAVIOR      "$JAVA/common/machine/behavior/RefineryBehavior.java" 'class RefineryBehavior' PASS
check POWER         "$JAVA/common/machine/behavior/RefineryBehavior.java" 'MAX_POWER = 1_000L' PASS
check POWER-OP      "$JAVA/common/machine/behavior/RefineryBehavior.java" 'POWER_PER_OP = 5' PASS
check INPUT-CAP     "$JAVA/common/machine/behavior/RefineryBehavior.java" 'INPUT_CAPACITY = 64_000' PASS
check OUTPUT-CAP    "$JAVA/common/machine/behavior/RefineryBehavior.java" 'OUTPUT_CAPACITY = 24_000' PASS
check SLOT-COUNT    "$JAVA/common/machine/behavior/RefineryBehavior.java" 'SLOT_COUNT = 13' PASS
check PORT-CONFIG   "$JAVA/common/machine/behavior/RefineryBehavior.java" 'FluidPortConfig' PASS
check MENU          "$JAVA/common/menu/RefineryMenu.java" 'class RefineryMenu' PASS
check SCREEN        "$JAVA/client/screen/RefineryScreen.java" 'class RefineryScreen' PASS
check MENU-REG      "$JAVA/common/init/ModMenus.java" 'REFINERY' PASS
check SCREEN-REG    "$JAVA/client/ClientSetupEvents.java" 'REFINERY' PASS
check BEH-REG       "$JAVA/common/event/CommonSetupEvents.java" 'RefineryBehavior.MACHINE' PASS
check ENERGY-DEF    "$JAVA/common/init/MachineRegistry.java" 'machine_refinery.*1_000L' PASS
check PORTS         "$JAVA/common/init/MachinePorts.java" 'machine_refinery' PASS
check SLICE         "$JAVA/common/init/SliceManifests.java" 'machine_refinery' PASS

row GUI-EXISTS "hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_refinery.png" "exists=$([ -f "$GUI" ] && echo 1 || echo 0)" "$([ -f "$GUI" ] && echo PASS || echo FAIL)"
recipes=$(grep -rl 'hbm1201machine:refinery' "$DATA" | wc -l)
row COUNT-recipes "data/hbm1201machine/recipes" "recipes=$recipes" "$([ "$recipes" -eq 4 ] && echo PASS || echo FAIL)"

for log in refinery-compile.log refinery-machine-publish.log refinery-nuclear-compile.log refinery-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/refinery-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/refinery-server-smoke.log" "Done (startup)" "$sr"
parse=$(grep -icE 'Failed to parse recipe|Parsing error' "$sl" 2>/dev/null || true); parse=${parse:-0}
row LOG-recipe-parse "hbm_work/logs/n0/refinery-server-smoke.log" "parse_errors=$parse" "$([ "$parse" -eq 0 ] && echo PASS || echo FAIL)"
missing=$(grep -icE 'missing texture|Unable to load model.*hbm1201machine' "$LOG/refinery-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/refinery-client-smoke.log" "asset_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

profile="$(cygpath -m "$MACH/run/devmonitor-profile.json")"
metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length,Object.values(d.eventHandlers||{}).filter(v=>v&&v.neverFired).length,(d.threadConfusion||[]).filter(v=>v&&v.suspicious).length].join(','))" "$profile" 2>/dev/null || echo '?,?,?,?')
row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" '0,0,0,0' "$([ "$metrics" = '0,0,0,0' ] && echo PASS || echo FAIL)"

{
 echo "# 103 精炼厂审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_refinery.sh\`；数据源 \`hbm_work/audit/refinery.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
 echo; echo "本批未移植：老版爆炸/起火、音频/粒子、污染、GUI 彩色管道；输入需 HOTOIL（热油）。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
