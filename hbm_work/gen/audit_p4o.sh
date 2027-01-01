#!/usr/bin/env bash
# P4o ore block audit. Run from project root:
#   bash hbm_work/gen/audit_p4o.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
JAVA="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource"
RES="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/resources"
ASSETS="$RES/assets/hbm1201resource"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/p4o.tsv"; REPORT="$ROOT/分析/41_矿物方块审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"
check ORE-data "$JAVA/common/ore/OreData.java" 'record OreInfo' PASS
check ORE-block "$JAVA/common/block/OreBlock.java" 'class OreBlock' PASS
check ORE-block-register "$JAVA/common/init/ModBlocks.java" 'ORES' PASS
check ORE-item-register "$JAVA/common/init/ModItems.java" 'ORE_ITEMS' PASS
check ORE-creative "$JAVA/common/init/ModCreativeTabs.java" 'ORE_ITEMS' PASS
count_row(){ local id="$1" dir="$2" glob="$3"; local n=$(find "$dir" -maxdepth 1 -name "$glob" | wc -l); local r=PASS; [ "$n" -gt 0 ] || r=FAIL; printf '%s\t%s\tcount=%s\t%s\n' "$id" "${dir#$ROOT/}" "$n" "$r" >> "$TSV"; }
count_row ASSET-ore-blockstates "$ASSETS/blockstates" 'ore_*.json'
count_row ASSET-ore-models "$ASSETS/models/block" 'ore_*.json'
count_row ASSET-ore-textures "$ASSETS/textures/block" 'ore_*.png'
count_row DATA-ore-loot "$RES/data/hbm1201resource/loot_tables/blocks" 'ore_*.json'
for log in p4o-resource-compile.log p4o-resource-publish.log p4o-machine-publish.log p4o-nuclear-compile.log p4o-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$r" >> "$TSV"
done
sl="$ROOT/hbm_work/logs/n0/p4o-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/p4o-server-smoke.log" "$sr" >> "$TSV"
{
 echo "# 41 矿物方块审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_p4o.sh\`；数据源 \`hbm_work/audit/p4o.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
