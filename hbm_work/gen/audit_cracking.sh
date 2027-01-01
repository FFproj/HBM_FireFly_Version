#!/usr/bin/env bash
# Catalytic cracker (A1) audit. Run from project root:
#   bash hbm_work/gen/audit_cracking.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
RES="$MACH/src/main/resources"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/cracking.tsv"; REPORT="$ROOT/分析/113_A1裂化塔审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3"; local r=FAIL; [ -f "$file" ] && grep -Eq "$pattern" "$file" && r=PASS; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check RECIPE     "$JAVA/common/recipe/CrackingRecipe.java" 'class CrackingRecipe' PASS
check RECIPE-REG "$JAVA/common/init/ModRecipeTypes.java" 'register\("cracking"' PASS
check BEHAVIOR   "$JAVA/common/machine/behavior/CatalyticCrackerBehavior.java" 'class CatalyticCrackerBehavior' PASS
check BEH-REG    "$JAVA/common/event/CommonSetupEvents.java" 'CatalyticCrackerBehavior.MACHINE' PASS
check PORTS      "$JAVA/common/init/MachinePorts.java" 'machine_catalytic_cracker"' PASS
check DIRS       "$JAVA/common/init/MachinePortDirections.java" 'machine_catalytic_cracker"' PASS
check ROLE       "$JAVA/common/init/MachineRegistry.java" 'machine_catalytic_cracker", MachineRole.PASSIVE' PASS
check HUD-PROVIDER "$JAVA/common/machine/behavior/CatalyticCrackerBehavior.java" 'statusLines' PASS
check HUD-SERVER   "$JAVA/common/event/MachineStatusOverlayEvents.java" 'MachineStatusPacket' PASS
check HUD-CLIENT   "$JAVA/client/network/MachineStatusClientHandler.java" 'public static void render' PASS
check INPUT      "$JAVA/common/machine/behavior/CatalyticCrackerBehavior.java" 'CrackingRecipe.find' PASS
check STEAM      "$JAVA/common/machine/behavior/CatalyticCrackerBehavior.java" 'steamAmount' PASS
check SPENT      "$JAVA/common/machine/behavior/CatalyticCrackerBehavior.java" 'SPENT_PER_OPERATION' PASS
check IDENT      "$JAVA/common/machine/behavior/CatalyticCrackerBehavior.java" 'onFluidIdentifier' PASS
check PORT-CFG   "$JAVA/common/machine/behavior/CatalyticCrackerBehavior.java" 'FluidPortConfig' PASS

cells_block="$(sed -n '/cells.put("machine_catalytic_cracker"/,/));/p' "$JAVA/common/init/SliceManifests.java")"
for cell in "-1, 0, 3" "2, 0, 3" "-1, 0, -3" "2, 0, -3" "-2, 0, 2" "-2, 0, -2" "3, 0, 2" "3, 0, -2"; do
  r=FAIL; echo "$cells_block" | grep -q "new BlockPos($cell)" && r=PASS
  row "CELL-$cell" "SliceManifests.java" "cracker port cell present" "$r"
done
z3=$(echo "$cells_block" | grep -cE "new BlockPos\(-?[0-9]+, -?[0-9]+, 3\)")
row Z3-LAYER "SliceManifests.java" "z=3 layer cells=$z3 (expect 64)" "$([ "$z3" -eq 64 ] && echo PASS || echo FAIL)"
check PORT-DIRS "$JAVA/common/init/MachinePortDirections.java" 'machine_catalytic_cracker".*-1,0,3=SOUTH.*3,0,-2=EAST' PASS

recipes=$(ls "$RES"/data/hbm1201machine/recipes/cracking_*.json 2>/dev/null | wc -l)
row RECIPE-COUNT "data/hbm1201machine/recipes/cracking_*.json" "count=$recipes" "$([ "$recipes" -eq 12 ] && echo PASS || echo FAIL)"

for log in a1-cracker-compile.log a1-cracker-compile2.log a1-cracker-compile3.log cracker-ports-compile.log cracker-restore-compile.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done

sl="$LOG/a1-cracker-server-smoke.log"; sr=FAIL
if [ -f "$sl" ] && grep -q 'Done (' "$sl" && ! grep -qE 'Failed to parse recipe|Parsing error' "$sl"; then sr=PASS; fi
row LOG-server-smoke "hbm_work/logs/n0/a1-cracker-server-smoke.log" "Done (; parse_errors=0" "$sr"

{
 echo "# 113 A1 裂化塔审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_cracking.sh\`；数据源 \`hbm_work/audit/cracking.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
 echo; echo "未做：完整看向 HUD 视觉验收、世界内输液测试、 reforming 后续机器。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
