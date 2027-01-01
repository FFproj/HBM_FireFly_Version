#!/usr/bin/env bash
# M5 machine parts audit. Run from project root:
#   bash hbm_work/gen/audit_m5.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
RES="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$RES/src/main/java/org/ffp/hbm1201resource"
ASSETS="$RES/src/main/resources/assets/hbm1201resource"
REPORT_TSV="$ROOT/hbm_work/ports/m5_content_report.tsv"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/m5.tsv"; REPORT="$ROOT/分析/57_M5机器零件审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check M5-FLAT-DATA "$JAVA/common/item/LegacyM5ItemData.java" 'record Info' PASS
check M5-UPGRADE-DATA "$JAVA/common/item/LegacyUpgradeData.java" 'record Info' PASS
check M5-BATTERY-DATA "$JAVA/common/item/LegacyBatteryData.java" 'record Info' PASS
check M5-DRILL-DATA "$JAVA/common/item/LegacyDrillData.java" 'record Info' PASS
check M5-UPGRADE-ITEM "$JAVA/common/item/LegacyUpgradeItem.java" 'class LegacyUpgradeItem' PASS
check M5-BATTERY-ITEM "$JAVA/common/item/LegacyBatteryItem.java" 'IEnergyStorage' PASS
check M5-BATTERY-LONG "$JAVA/common/item/LegacyBatteryItem.java" 'ENERGY_TAG|getLong' PASS
check M5-DRILL-ITEM "$JAVA/common/item/LegacyDrillbitItem.java" 'class LegacyDrillbitItem' PASS
check M5-REG "$JAVA/common/init/ModItems.java" 'LEGACY_M5_ITEMS|LEGACY_UPGRADE_ITEMS|LEGACY_BATTERY_ITEMS|LEGACY_DRILL_ITEMS' PASS
check M5-CREATIVE "$JAVA/common/init/ModCreativeTabs.java" 'LEGACY_M5_ITEMS|LEGACY_BATTERY_ITEMS' PASS

rows=$(($(wc -l < "$REPORT_TSV") - 1))
flat=$(awk -F'\t' 'NR>1&&$3=="flat"{n++} END{print n+0}' "$REPORT_TSV")
upg=$(awk -F'\t' 'NR>1&&$3=="upgrade"{n++} END{print n+0}' "$REPORT_TSV")
bat=$(awk -F'\t' 'NR>1&&$3=="battery"{n++} END{print n+0}' "$REPORT_TSV")
drill=$(awk -F'\t' 'NR>1&&$3=="drill"{n++} END{print n+0}' "$REPORT_TSV")
row COUNT-total "hbm_work/ports/m5_content_report.tsv" "total=$rows" "$([ "$rows" -eq 120 ] && echo PASS || echo FAIL)"
row COUNT-kinds "hbm_work/ports/m5_content_report.tsv" "flat=$flat upgrade=$upg battery=$bat drill=$drill" "$([ "$flat" -eq 49 ] && [ "$upg" -eq 36 ] && [ "$bat" -eq 25 ] && [ "$drill" -eq 10 ] && echo PASS || echo FAIL)"

missing_model=0; missing_tex=0; missing_en=0; missing_zh=0
while IFS=$'\t' read -r id cat kind tex en zh; do
  [ "$id" = "id" ] && continue
  [ -f "$ASSETS/models/item/$id.json" ] || missing_model=$((missing_model+1))
  [ -f "$ASSETS/textures/item/$id.png" ] || missing_tex=$((missing_tex+1))
  grep -q "\"item.hbm1201resource.$id\"" "$ASSETS/lang/en_us.json" || missing_en=$((missing_en+1))
  grep -q "\"item.hbm1201resource.$id\"" "$ASSETS/lang/zh_cn.json" || missing_zh=$((missing_zh+1))
done < "$REPORT_TSV"
row ASSET-models "${ASSETS#$ROOT/}/models/item" "missing=$missing_model" "$([ "$missing_model" -eq 0 ] && echo PASS || echo FAIL)"
row ASSET-textures "${ASSETS#$ROOT/}/textures/item" "missing=$missing_tex" "$([ "$missing_tex" -eq 0 ] && echo PASS || echo FAIL)"
row LANG-en "${ASSETS#$ROOT/}/lang/en_us.json" "missing=$missing_en" "$([ "$missing_en" -eq 0 ] && echo PASS || echo FAIL)"
row LANG-zh "${ASSETS#$ROOT/}/lang/zh_cn.json" "missing=$missing_zh" "$([ "$missing_zh" -eq 0 ] && echo PASS || echo FAIL)"

for log in m5-resource-compile.log m5-resource-publish.log m5-machine-publish.log m5-nuclear-compile.log m5-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/m5-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-m5-server-smoke "hbm_work/logs/n0/m5-server-smoke.log" "Done (startup)" "$sr"
missing=$(grep -icE 'missing texture|unable to load model.*hbm1201resource|FileNotFoundException.*hbm1201resource' "$LOG/m5-client-smoke.log" 2>/dev/null || true)
missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/m5-client-smoke.log" "resource_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 57 M5 机器零件审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_m5.sh\`；数据源 \`hbm_work/audit/m5.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
