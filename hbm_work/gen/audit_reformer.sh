#!/usr/bin/env bash
# Catalytic reformer (A1) audit. Run from project root:
#   bash hbm_work/gen/audit_reformer.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
RES="$MACH/src/main/resources"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/reformer.tsv"; REPORT="$ROOT/分析/115_A1催化重整审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3"; local r=FAIL; [ -f "$file" ] && grep -Eq "$pattern" "$file" && r=PASS; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check RECIPE      "$JAVA/common/recipe/ReformingRecipe.java" 'class ReformingRecipe' PASS
check RECIPE-REG  "$JAVA/common/init/ModRecipeTypes.java" 'register\("reforming"' PASS
check BEHAVIOR    "$JAVA/common/machine/behavior/CatalyticReformerBehavior.java" 'class CatalyticReformerBehavior' PASS
check BEH-REG     "$JAVA/common/event/CommonSetupEvents.java" 'CatalyticReformerBehavior.MACHINE' PASS
check POWER       "$JAVA/common/machine/behavior/CatalyticReformerBehavior.java" 'POWER_PER_OP = 20_000' PASS
check TANKS       "$JAVA/common/machine/behavior/CatalyticReformerBehavior.java" 'INPUT_CAPACITY = 64_000' PASS
check CATALYST    "$JAVA/common/machine/behavior/CatalyticReformerBehavior.java" 'catalytic_converter' PASS
check MENU        "$JAVA/common/menu/CatalyticReformerMenu.java" 'class CatalyticReformerMenu' PASS
check MENU-REG    "$JAVA/common/init/ModMenus.java" 'catalytic_reformer' PASS
check SCREEN      "$JAVA/client/screen/CatalyticReformerScreen.java" 'class CatalyticReformerScreen' PASS
check SCREEN-REG  "$JAVA/client/ClientSetupEvents.java" 'CATALYTIC_REFORMER' PASS
check PORTS       "$JAVA/common/init/MachinePorts.java" 'machine_catalytic_reformer"' PASS
check DIRS        "$JAVA/common/init/MachinePortDirections.java" 'machine_catalytic_reformer"' PASS
check ROLE        "$JAVA/common/init/MachineRegistry.java" 'machine_catalytic_reformer", MachineRole.CONSUMER' PASS
check SLICE       "$JAVA/common/init/SliceManifests.java" 'machine_catalytic_reformer' PASS
check ITEM        "$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/item/LegacyM5ItemData.java" 'catalytic_converter' PASS
check TEX         "$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_catalytic_reformer.png" 'x' PASS

recipes=$(ls "$RES"/data/hbm1201machine/recipes/reforming_*.json 2>/dev/null | wc -l)
row RECIPE-COUNT "data/hbm1201machine/recipes/reforming_*.json" "count=$recipes" "$([ "$recipes" -eq 9 ] && echo PASS || echo FAIL)"

for log in reformer-compile.log reformer-machine-publish.log reformer-nuclear-compile.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done

sl="$LOG/reformer-server-smoke.log"; sr=FAIL
if [ -f "$sl" ] && grep -q 'Done (' "$sl" && ! grep -qE 'Failed to parse recipe|Parsing error' "$sl"; then sr=PASS; fi
row LOG-server-smoke "hbm_work/logs/n0/reformer-server-smoke.log" "Done (; parse_errors=0" "$sr"
rl="$LOG/reformer-server-smoke-rcon.log"; proc=FAIL
if [ -f "$rl" ] && grep -q 'Amount: 500' "$rl" && grep -q 'Amount: 150' "$rl" && grep -q 'Amount: 100' "$rl"; then proc=PASS; fi
row LOG-processing "hbm_work/logs/n0/reformer-server-smoke-rcon.log" 'naphtha x10 -> 500/150/100' "$proc"
sl2="$LOG/reformer-server-smoke2.log"; sr2=FAIL
if [ -f "$sl2" ] && grep -q 'Done (' "$sl2" && ! grep -qE 'Failed to parse recipe|Parsing error' "$sl2"; then sr2=PASS; fi
row LOG-server-smoke2 "hbm_work/logs/n0/reformer-server-smoke2.log" "Done (; parse_errors=0" "$sr2"

{
 echo "# 115 A1 催化重整审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_reformer.sh\`；数据源 \`hbm_work/audit/reformer.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
 echo; echo "未做：世界内 GUI 视觉验收、液体容器实际灌装、爆炸/音频/粒子。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
