#!/usr/bin/env bash
# Wood burner audit. Run from project root:
#   bash hbm_work/gen/audit_woodburner.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
GUI="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/generators/gui_wood_burner_alt.png"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/woodburner.tsv"; REPORT="$ROOT/分析/69_woodburner审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check BEHAVIOR "$JAVA/common/machine/behavior/WoodBurnerBehavior.java" 'class WoodBurnerBehavior' PASS
check FE "$JAVA/common/machine/behavior/WoodBurnerBehavior.java" 'FE_PER_TICK = 100' PASS
check ASH "$JAVA/common/machine/behavior/WoodBurnerBehavior.java" 'powder_ash_wood' PASS
check TOGGLE "$JAVA/common/machine/behavior/WoodBurnerBehavior.java" 'toggle\(' PASS
check MENU "$JAVA/common/menu/WoodBurnerMenu.java" 'class WoodBurnerMenu' PASS
check SCREEN "$JAVA/client/screen/WoodBurnerScreen.java" 'class WoodBurnerScreen' PASS
check MENU-REG "$JAVA/common/init/ModMenus.java" 'WOOD_BURNER' PASS
check SCREEN-REG "$JAVA/client/ClientSetupEvents.java" 'WOOD_BURNER' PASS
check BEHAVIOR-REG "$JAVA/common/event/CommonSetupEvents.java" 'WoodBurnerBehavior.MACHINE' PASS
check ROLE "$JAVA/common/init/MachineRegistry.java" 'machine_wood_burner.*SOURCE' PASS
row GUI-EXISTS "${GUI#$ROOT/}" "exists=$([ -f "$GUI" ] && echo 1 || echo 0)" "$([ -f "$GUI" ] && echo PASS || echo FAIL)"

for log in woodburner-compile.log woodburner-machine-publish.log woodburner-nuclear-compile.log woodburner-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/woodburner-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/woodburner-server-smoke.log" "Done (startup)" "$sr"
missing=$(grep -icE 'missing texture|unable to load model.*hbm1201resource' "$LOG/woodburner-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/woodburner-client-smoke.log" "resource_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 69 木柴燃烧机审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_woodburner.sh\`；数据源 \`hbm_work/audit/woodburner.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
