#!/usr/bin/env bash
# M1 legacy material item audit. Run from project root:
#   bash hbm_work/gen/audit_m1.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
JAVA="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource"
ASSETS="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/m1.tsv"; REPORT="$ROOT/分析/45_M1材料物品审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"
check DATA "$JAVA/common/item/LegacyItemData.java" 'LegacyItemInfo' PASS
check CLASS "$JAVA/common/item/LegacyItem.java" 'class LegacyItem' PASS
check REGISTER "$JAVA/common/init/ModItems.java" 'LEGACY_MATERIAL_ITEMS' PASS
check CREATIVE "$JAVA/common/init/ModCreativeTabs.java" 'LEGACY_MATERIAL_ITEMS' PASS
count_row(){ local id="$1" dir="$2" glob="$3"; local n=$(find "$dir" -maxdepth 1 -name "$glob" | wc -l); local r=PASS; [ "$n" -gt 0 ] || r=FAIL; printf '%s\t%s\tcount=%s\t%s\n' "$id" "${dir#$ROOT/}" "$n" "$r" >> "$TSV"; }
count_row ASSET-models "$ASSETS/models/item" '*.json'
count_row ASSET-textures "$ASSETS/textures/item" '*.png'
for log in m1-resource-compile.log m1-resource-publish.log m1-machine-publish.log m1-nuclear-compile.log m1-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$r" >> "$TSV"
done
sl="$ROOT/hbm_work/logs/n0/m1-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/m1-server-smoke.log" "$sr" >> "$TSV"
{
 echo "# 45 M1 材料物品审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_m1.sh\`；数据源 \`hbm_work/audit/m1.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
