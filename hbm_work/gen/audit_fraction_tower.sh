#!/usr/bin/env bash
# Fraction tower audit. Run from project root:
#   bash hbm_work/gen/audit_fraction_tower.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
DATA="$MACH/src/main/resources/data/hbm1201machine/recipes"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/fraction_tower.tsv"; REPORT="$ROOT/分析/96_分馏塔审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check RECIPE        "$JAVA/common/recipe/FractionRecipe.java" 'class FractionRecipe' PASS
check RECIPE-2OUT   "$JAVA/common/recipe/FractionRecipe.java" 'outputs.size\(\) != 2' PASS
check TYPE          "$JAVA/common/init/ModRecipeTypes.java" 'FRACTION' PASS
check BEHAVIOR      "$JAVA/common/machine/behavior/FractionTowerBehavior.java" 'class FractionTowerBehavior' PASS
check TANK-CAP      "$JAVA/common/machine/behavior/FractionTowerBehavior.java" 'TANK_CAPACITY = 4_000' PASS
check INTERVAL      "$JAVA/common/machine/behavior/FractionTowerBehavior.java" 'PROCESS_INTERVAL = 10' PASS
check STACK         "$JAVA/common/machine/behavior/FractionTowerBehavior.java" 'above\(3\)' PASS
check IDENT-BOTTOM  "$JAVA/common/machine/behavior/FractionTowerBehavior.java" 'below\(3\)' PASS
check IDENT-HOOK    "$JAVA/common/machine/behavior/FractionTowerBehavior.java" 'onFluidIdentifier' PASS
check BEH-REG       "$JAVA/common/event/CommonSetupEvents.java" 'FractionTowerBehavior.MACHINE' PASS
check ROLE-PASSIVE  "$JAVA/common/init/MachineRegistry.java" 'machine_fraction_tower", MachineRole.PASSIVE' PASS
check CORE-HOOK     "$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core/api/machine/MachineBehavior.java" 'onFluidIdentifier' PASS
check NO-MENU       "$JAVA/common/init/ModMenus.java" 'FRACTION' EXPECT_ABSENT
check PORTS         "$JAVA/common/init/MachinePorts.java" 'machine_fraction_tower' PASS
check SLICE         "$JAVA/common/init/SliceManifests.java" 'machine_fraction_tower' PASS
check HUD-PROVIDER  "$JAVA/common/machine/behavior/FractionTowerBehavior.java" 'statusLines' PASS
check HUD-SERVER    "$JAVA/common/event/MachineStatusOverlayEvents.java" 'StatusLineProvider' PASS
check HUD-CLIENT    "$JAVA/client/network/MachineStatusClientHandler.java" 'public static void render' PASS
check SPACER-DEF    "$JAVA/common/init/MachineRegistry.java" 'new MachineDef\("fraction_spacer", MachineRole\.PASSIVE\)' PASS
row SPACER-ASSETS "hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/blockstates/fraction_spacer.json" "exists" "$([ -f "$MACH/src/main/resources/assets/hbm1201machine/blockstates/fraction_spacer.json" ] && [ -f "$MACH/src/main/resources/assets/hbm1201machine/models/block/fraction_spacer.json" ] && echo PASS || echo FAIL)"

recipes=$(grep -rl 'hbm1201machine:fraction' "$DATA" | wc -l)
row COUNT-recipes "data/hbm1201machine/recipes" "recipes=$recipes" "$([ "$recipes" -eq 19 ] && echo PASS || echo FAIL)"
tsv="$ROOT/hbm_work/ports/fraction_recipes.tsv"
rows=$(tail -n +2 "$tsv" 2>/dev/null | wc -l); rows=${rows:-0}
row COUNT-tsv "hbm_work/ports/fraction_recipes.tsv" "rows=$rows" "$([ "$rows" -eq 19 ] && echo PASS || echo FAIL)"

for log in fraction-core-publish.log fraction-compile.log fraction-machine-publish.log fraction-nuclear-compile.log fraction-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/fraction-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/fraction-server-smoke.log" "Done (startup)" "$sr"
parse=$(grep -icE 'Failed to parse recipe|Parsing error' "$sl" 2>/dev/null || true); parse=${parse:-0}
row LOG-recipe-parse "hbm_work/logs/n0/fraction-server-smoke.log" "parse_errors=$parse" "$([ "$parse" -eq 0 ] && echo PASS || echo FAIL)"
missing=$(grep -icE 'missing texture|Unable to load model.*hbm1201machine' "$LOG/fraction-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/fraction-client-smoke.log" "asset_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

profile="$(cygpath -m "$MACH/run/devmonitor-profile.json")"
metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length,Object.values(d.eventHandlers||{}).filter(v=>v&&v.neverFired).length,(d.threadConfusion||[]).filter(v=>v&&v.suspicious).length].join(','))" "$profile" 2>/dev/null || echo '?,?,?,?')
row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" '0,0,0,0' "$([ "$metrics" = '0,0,0,0' ] && echo PASS || echo FAIL)"

{
 echo "# 96 分馏塔审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_fraction_tower.sh\`；数据源 \`hbm_work/audit/fraction_tower.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
