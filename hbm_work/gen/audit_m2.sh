#!/usr/bin/env bash
# M2 legacy content audit. Run from project root:
#   bash hbm_work/gen/audit_m2.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
JAVA="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource"
ASSETS="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource"
REPORT_TSV="$ROOT/hbm_work/ports/legacy_m2_report.tsv"
DEFERRED_TSV="$ROOT/hbm_work/ports/legacy_m2_deferred.tsv"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/m2.tsv"; REPORT="$ROOT/分析/47_M2材料物品审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"
check DATA "$JAVA/common/item/LegacyM2ItemData.java" 'LegacyItemData.LegacyItemInfo' PASS
check REGISTER "$JAVA/common/init/ModItems.java" 'LEGACY_M2_ITEMS' PASS
check CREATIVE "$JAVA/common/init/ModCreativeTabs.java" 'LEGACY_M2_ITEMS' PASS

# Per-item assets + language.
rows=$(($(wc -l < "$REPORT_TSV") - 1))
missing_model=0; missing_tex=0; missing_en=0; missing_zh=0; dup=0
[ "$(tail -n +2 "$REPORT_TSV" | cut -f1 | sort | uniq -d | wc -l)" -eq 0 ] || dup=1
while IFS=$'\t' read -r id cat tex en zh; do
  [ "$id" = "id" ] && continue
  [ -f "$ASSETS/models/item/$id.json" ] || missing_model=$((missing_model+1))
  [ -f "$ASSETS/textures/item/$id.png" ] || missing_tex=$((missing_tex+1))
  grep -q "\"item.hbm1201resource.$id\"" "$ASSETS/lang/en_us.json" || missing_en=$((missing_en+1))
  grep -q "\"item.hbm1201resource.$id\"" "$ASSETS/lang/zh_cn.json" || missing_zh=$((missing_zh+1))
done < "$REPORT_TSV"
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
row COUNT-items "hbm_work/ports/legacy_m2_report.tsv" "rows=$rows" "$([ "$rows" -eq 117 ] && echo PASS || echo FAIL)"
row ASSET-models "${ASSETS#$ROOT/}/models/item" "missing=$missing_model" "$([ "$missing_model" -eq 0 ] && echo PASS || echo FAIL)"
row ASSET-textures "${ASSETS#$ROOT/}/textures/item" "missing=$missing_tex" "$([ "$missing_tex" -eq 0 ] && echo PASS || echo FAIL)"
row LANG-en "${ASSETS#$ROOT/}/lang/en_us.json" "missing=$missing_en" "$([ "$missing_en" -eq 0 ] && echo PASS || echo FAIL)"
row LANG-zh "${ASSETS#$ROOT/}/lang/zh_cn.json" "missing=$missing_zh" "$([ "$missing_zh" -eq 0 ] && echo PASS || echo FAIL)"
row UNIQUE-ids "hbm_work/ports/legacy_m2_report.tsv" "duplicates=$dup" "$([ "$dup" -eq 0 ] && echo PASS || echo FAIL)"
row DEFERRED "hbm_work/ports/legacy_m2_deferred.tsv" "rows=$(($(wc -l < "$DEFERRED_TSV") - 1))" "$([ -s "$DEFERRED_TSV" ] && echo PASS || echo FAIL)"

for log in m2-resource-compile.log m2-resource-publish.log m2-machine-publish.log m2-nuclear-compile.log m2-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$ROOT/hbm_work/logs/n0/m2-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-m2-server-smoke "hbm_work/logs/n0/m2-server-smoke.log" "Done (startup)" "$sr"

{
 echo "# 47 M2 材料物品审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_m2.sh\`；数据源 \`hbm_work/audit/m2.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
