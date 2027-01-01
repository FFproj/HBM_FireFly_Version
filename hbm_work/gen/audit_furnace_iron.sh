#!/usr/bin/env bash
# furnace_iron first-machine audit. Run from project root:
#   bash hbm_work/gen/audit_furnace_iron.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
RES="$ROOT/hbm1.20.1_machine/hbm1201machine"
RECIPES="$RES/src/main/resources/data/hbm1201resource/recipes"
GUI="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_furnace_iron.png"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/furnace_iron.tsv"; REPORT="$ROOT/分析/59_furnace_iron审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check BEHAVIOR "$JAVA/common/machine/behavior/FurnaceIronBehavior.java" 'class FurnaceIronBehavior' PASS
check SLOTS "$JAVA/common/machine/behavior/FurnaceIronBehavior.java" 'SLOT_COUNT = 5' PASS
check SPEED "$JAVA/common/machine/behavior/FurnaceIronBehavior.java" 'BASE_TIME / 2' PASS
check FUEL "$JAVA/common/machine/behavior/FurnaceIronBehavior.java" 'ForgeHooks.getBurnTime' PASS
check SMELT "$JAVA/common/machine/behavior/FurnaceIronBehavior.java" 'RecipeType.SMELTING' PASS
check MENU "$JAVA/common/menu/FurnaceIronMenu.java" 'class FurnaceIronMenu' PASS
check MENU-SLOTS "$JAVA/common/menu/FurnaceIronMenu.java" 'FurnaceIronBehavior.OUTPUT' PASS
check SCREEN "$JAVA/client/screen/FurnaceIronScreen.java" 'class FurnaceIronScreen' PASS
row GUI-EXISTS "${GUI#$ROOT/}" "exists=$([ -f "$GUI" ] && echo 1 || echo 0)" "$([ -f "$GUI" ] && echo PASS || echo FAIL)"
check MENU-REG "$JAVA/common/init/ModMenus.java" 'FURNACE_IRON' PASS
check SCREEN-REG "$JAVA/client/ClientSetupEvents.java" 'FURNACE_IRON' PASS
check BEHAVIOR-REG "$JAVA/common/event/CommonSetupEvents.java" 'FurnaceIronBehavior.MACHINE' PASS
check ROLE "$JAVA/common/init/MachineRegistry.java" 'furnace_iron.*PASSIVE' PASS

recipes=$(find "$RECIPES" -maxdepth 1 -name 'smelting_*.json' | wc -l)
row COUNT-recipes "${RECIPES#$ROOT/}" "recipes=$recipes" "$([ "$recipes" -ge 30 ] && echo PASS || echo FAIL)"
check RECIPE-URANIUM "$RECIPES/smelting_hbm1201resource_ore_uranium.json" 'ingot_uranium' PASS
check RECIPE-DEEPSLATE "$RECIPES/smelting_hbm1201resource_ore_uranium_deepslate.json" 'ingot_uranium' PASS

for log in furnace-iron-compile.log furnace-iron-resource-publish.log furnace-iron-machine-publish.log furnace-iron-nuclear-compile.log furnace-iron-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/furnace-iron-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/furnace-iron-server-smoke.log" "Done (startup)" "$sr"
parse=$(grep -icE 'Failed to parse recipe|Parsing error' "$sl" 2>/dev/null || true); parse=${parse:-0}
row LOG-recipe-parse "hbm_work/logs/n0/furnace-iron-server-smoke.log" "parse_errors=$parse" "$([ "$parse" -eq 0 ] && echo PASS || echo FAIL)"
missing=$(grep -icE 'missing texture|unable to load model.*hbm1201resource|FileNotFoundException.*hbm1201resource' "$LOG/furnace-iron-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/furnace-iron-client-smoke.log" "resource_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 59 furnace_iron 审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_furnace_iron.sh\`；数据源 \`hbm_work/audit/furnace_iron.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
