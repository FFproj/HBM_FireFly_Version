#!/usr/bin/env bash
# heater_firebox audit. Run from project root:
#   bash hbm_work/gen/audit_firebox.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
GUI="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/machine/gui_firebox.png"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/firebox.tsv"; REPORT="$ROOT/分析/63_firebox审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check BEHAVIOR "$JAVA/common/machine/behavior/HeaterFireboxBehavior.java" 'class HeaterFireboxBehavior' PASS
check HEAT-IFACE "$JAVA/common/machine/behavior/HeaterFireboxBehavior.java" 'IHeatSource' PASS
check HEAT-MAX "$JAVA/common/machine/behavior/HeaterFireboxBehavior.java" 'MAX_HEAT = 100_000' PASS
check SLOTS "$JAVA/common/machine/behavior/HeaterFireboxBehavior.java" 'SLOT_COUNT = 2' PASS
check MENU "$JAVA/common/menu/HeaterFireboxMenu.java" 'class HeaterFireboxMenu' PASS
check SCREEN "$JAVA/client/screen/HeaterFireboxScreen.java" 'class HeaterFireboxScreen' PASS
check MENU-REG "$JAVA/common/init/ModMenus.java" 'HEATER_FIREBOX' PASS
check SCREEN-REG "$JAVA/client/ClientSetupEvents.java" 'HEATER_FIREBOX' PASS
check BEHAVIOR-REG "$JAVA/common/event/CommonSetupEvents.java" 'HeaterFireboxBehavior.MACHINE' PASS
check ROLE "$JAVA/common/init/MachineRegistry.java" 'heater_firebox.*PASSIVE' PASS
row GUI-EXISTS "${GUI#$ROOT/}" "exists=$([ -f "$GUI" ] && echo 1 || echo 0)" "$([ -f "$GUI" ] && echo PASS || echo FAIL)"

for log in firebox-compile.log firebox-machine-publish.log firebox-nuclear-compile.log firebox-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/firebox-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/firebox-server-smoke.log" "Done (startup)" "$sr"
missing=$(grep -icE 'missing texture|unable to load model.*hbm1201resource|FileNotFoundException.*hbm1201resource' "$LOG/firebox-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/firebox-client-smoke.log" "resource_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 63 heater_firebox 审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_firebox.sh\`；数据源 \`hbm_work/audit/firebox.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
