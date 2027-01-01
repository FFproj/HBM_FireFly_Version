#!/usr/bin/env bash
# Coker (A1) audit. Run from project root:
#   bash hbm_work/gen/audit_coker.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
RES="$MACH/src/main/resources"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/coker.tsv"; REPORT="$ROOT/分析/116_A1焦化塔审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3"; local r=FAIL; [ -f "$file" ] && grep -Eq "$pattern" "$file" && r=PASS; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check RECIPE      "$JAVA/common/recipe/CokerRecipe.java" 'class CokerRecipe' PASS
check RECIPE-REG  "$JAVA/common/init/ModRecipeTypes.java" 'register\("coker"' PASS
check BEHAVIOR    "$JAVA/common/machine/behavior/CokerBehavior.java" 'class CokerBehavior' PASS
check BEH-REG     "$JAVA/common/event/CommonSetupEvents.java" 'CokerBehavior.MACHINE' PASS
check HEAT        "$JAVA/common/machine/behavior/CokerBehavior.java" 'MAX_HEAT = 100_000' PASS
check TIME        "$JAVA/common/machine/behavior/CokerBehavior.java" 'PROCESS_TIME = 20_000' PASS
check MENU        "$JAVA/common/menu/CokerMenu.java" 'class CokerMenu' PASS
check MENU-REG    "$JAVA/common/init/ModMenus.java" 'register\("coker"' PASS
check SCREEN      "$JAVA/client/screen/CokerScreen.java" 'class CokerScreen' PASS
check SCREEN-REG  "$JAVA/client/ClientSetupEvents.java" 'ModMenus.COKER' PASS
check PORTS       "$JAVA/common/init/MachinePorts.java" 'machine_coker"' PASS
check DIRS        "$JAVA/common/init/MachinePortDirections.java" 'machine_coker"' PASS
check ROLE        "$JAVA/common/init/MachineRegistry.java" 'machine_coker", MachineRole.PASSIVE' PASS
check COKE-ITEM   "$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/item/LegacyM5ItemData.java" 'coke_petroleum' PASS
check OUT-SLOT    "$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core/common/util/ItemSlotUtil.java" 'class ItemSlotUtil' PASS
check BUCKET-RULE "$JAVA/common/block/MachineBlock.java" 'if \(fluidContainer\) \{' PASS
check BUCKET-PART "$JAVA/common/block/SlicedMachinePartBlock.java" 'if \(fluidContainer\) \{' PASS

# Bottom layer: central 3x3 + four corners only (13 cells at y=0).
cells_block="$(sed -n '/cells.put("machine_coker"/,/));/p' "$JAVA/common/init/SliceManifests.java")"
y0=$(echo "$cells_block" | grep -cE "new BlockPos\(-?[0-9]+, 0, -?[0-9]+\)")
row BASE-Y0 "SliceManifests.java" "y=0 cells=$y0 (expect 13)" "$([ "$y0" -eq 13 ] && echo PASS || echo FAIL)"
for cell in "-2, 0, -2" "2, 0, -2" "2, 0, 2" "-2, 0, 2" "0, 0, 0" "-1, 0, -1" "1, 0, 1"; do
  r=FAIL; echo "$cells_block" | grep -q "new BlockPos($cell)" && r=PASS
  row "BASE-$cell" "SliceManifests.java" "base cell present" "$r"
done
for cell in "-2, 0, -1" "2, 0, 1" "1, 0, -2" "-1, 0, 2"; do
  r=FAIL; echo "$cells_block" | grep -q "new BlockPos($cell)" || r=PASS
  row "BASE-ABSENT-$cell" "SliceManifests.java" "non-corner ring removed" "$r"
done

recipes=$(ls "$RES"/data/hbm1201machine/recipes/coker_*.json 2>/dev/null | wc -l)
row RECIPE-COUNT "data/hbm1201machine/recipes/coker_*.json" "count=$recipes" "$([ "$recipes" -eq 18 ] && echo PASS || echo FAIL)"

for log in coker-compile.log coker-compile2.log coker-machine-publish.log coker-nuclear-compile.log coker-base-compile.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done

sl="$LOG/coker-server-smoke3.log"; sr=FAIL
if [ -f "$sl" ] && grep -q 'Done (' "$sl" && ! grep -qE 'Failed to parse recipe|Parsing error' "$sl"; then sr=PASS; fi
row LOG-server-smoke "hbm_work/logs/n0/coker-server-smoke3.log" "Done (; parse_errors=0" "$sr"

sl2="$LOG/coker-base-server-smoke.log"; sr2=FAIL
if [ -f "$sl2" ] && grep -q 'Done (' "$sl2" && ! grep -qE 'Exception ticking|VerifyError|\[.*ERROR\]' "$sl2"; then sr2=PASS; fi
row LOG-base-smoke "hbm_work/logs/n0/coker-base-server-smoke.log" "Done (; no errors" "$sr2"

rl="$LOG/coker-server-smoke3-rcon.log"; proc=FAIL
if [ -f "$rl" ] && grep -q 'coke_petroleum' "$rl" && grep -q 'Amount: 1600' "$rl"; then proc=PASS; fi
row LOG-processing "hbm_work/logs/n0/coker-server-smoke3-rcon.log" 'heavyoil 16000 -> petcoke + oil_coker 1600' "$proc"

{
 echo "# 116 A1 焦化塔审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_coker.sh\`；数据源 \`hbm_work/audit/coker.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
 echo; echo "未做：世界内 GUI 视觉验收、热源实际连接、污染/粒子/音频。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
