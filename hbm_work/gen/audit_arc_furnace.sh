#!/usr/bin/env bash
# Arc furnace audit. Run from project root:
#   bash hbm_work/gen/audit_arc_furnace.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
DATA="$MACH/src/main/resources/data/hbm1201machine/recipes"
GUI="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_arc_furnace.png"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/arc_furnace.tsv"; REPORT="$ROOT/分析/65_arc_furnace审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check RECIPE-CODE "$JAVA/common/recipe/ArcFurnaceRecipe.java" 'class ArcFurnaceRecipe' PASS
check RECIPE-TYPE "$JAVA/common/init/ModRecipeTypes.java" 'ARC_FURNACE' PASS
check BEHAVIOR "$JAVA/common/machine/behavior/ArcFurnaceBehavior.java" 'class ArcFurnaceBehavior' PASS
check ENERGY "$JAVA/common/init/MachineRegistry.java" '2_500_000L' PASS
check JSON-TYPE "$DATA/arc_furnace_hbm1201resource_ore_uranium.json" 'hbm1201machine:arc_furnace' PASS
check MENU "$JAVA/common/menu/ArcFurnaceMenu.java" 'class ArcFurnaceMenu' PASS
check SCREEN "$JAVA/client/screen/ArcFurnaceScreen.java" 'class ArcFurnaceScreen' PASS
check MENU-REG "$JAVA/common/init/ModMenus.java" 'ARC_FURNACE' PASS
check SCREEN-REG "$JAVA/client/ClientSetupEvents.java" 'ARC_FURNACE' PASS
check BEHAVIOR-REG "$JAVA/common/event/CommonSetupEvents.java" 'ArcFurnaceBehavior.MACHINE' PASS
row GUI-EXISTS "${GUI#$ROOT/}" "exists=$([ -f "$GUI" ] && echo 1 || echo 0)" "$([ -f "$GUI" ] && echo PASS || echo FAIL)"

recipes=$(find "$DATA" -maxdepth 1 -name 'arc_furnace_*.json' | wc -l)
row COUNT-recipes "${DATA#$ROOT/}" "recipes=$recipes" "$([ "$recipes" -ge 25 ] && echo PASS || echo FAIL)"

for log in arc-furnace-compile.log arc-furnace-machine-publish.log arc-furnace-nuclear-compile.log arc-furnace-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/arc-furnace-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/arc-furnace-server-smoke.log" "Done (startup)" "$sr"
parse=$(grep -icE 'Failed to parse recipe|Parsing error' "$sl" 2>/dev/null || true); parse=${parse:-0}
row LOG-recipe-parse "hbm_work/logs/n0/arc-furnace-server-smoke.log" "parse_errors=$parse" "$([ "$parse" -eq 0 ] && echo PASS || echo FAIL)"
missing=$(grep -icE 'missing texture|unable to load model.*hbm1201resource|FileNotFoundException.*hbm1201resource' "$LOG/arc-furnace-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/arc-furnace-client-smoke.log" "resource_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 65 电弧炉审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_arc_furnace.sh\`；数据源 \`hbm_work/audit/arc_furnace.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
