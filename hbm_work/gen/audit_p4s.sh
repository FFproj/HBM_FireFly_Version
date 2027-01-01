#!/usr/bin/env bash
# P4s buckets/fluid blocks audit. Run from project root:
#   bash hbm_work/gen/audit_p4s.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
JAVA="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource"
ASSETS="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/p4s.tsv"; REPORT="$ROOT/分析/39_桶与流体方块审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"
check FLUID-block "$JAVA/common/init/ModFluids.java" 'LiquidBlock' PASS
check FLUID-block-map "$JAVA/common/init/ModFluids.java" 'FLUID_BLOCKS' PASS
check FLUID-block-props "$JAVA/common/init/ModFluids.java" 'fluidBlockProps' PASS
check BUCKET-register "$JAVA/common/init/ModItems.java" 'BucketItem' PASS
check BUCKET-map "$JAVA/common/init/ModItems.java" 'FLUID_BUCKETS' PASS
check BUCKET-source "$JAVA/common/init/ModItems.java" 'ModFluids.SOURCE' PASS
check TEX-block-atlas "$JAVA/client/fluid/ResourceFluidClientTextures.java" 'block/fluid_' PASS
check CLIENT-tab "$JAVA/common/init/ModCreativeTabs.java" 'FLUID_BUCKETS' PASS
count_row(){ local id="$1" dir="$2" glob="$3"; local n=$(find "$dir" -maxdepth 1 -name "$glob" | wc -l); local r=PASS; [ "$n" -gt 0 ] || r=FAIL; printf '%s\t%s\tcount=%s\t%s\n' "$id" "${dir#$ROOT/}" "$n" "$r" >> "$TSV"; }
count_row ASSET-buckets "$ASSETS/models/item" '*_bucket.json'
count_row ASSET-fluid-blocks "$ASSETS/blockstates" '*_fluid.json'
count_row ASSET-fluid-models "$ASSETS/models/block" '*_fluid.json'
count_row ASSET-fluid-textures "$ASSETS/textures/block" 'fluid_*_still.png'
for log in p4s-resource-compile.log p4s-resource-publish.log p4s-machine-publish.log p4s-nuclear-compile.log p4s-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$r" >> "$TSV"
done
sl="$ROOT/hbm_work/logs/n0/p4s-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/p4s-server-smoke.log" "$sr" >> "$TSV"
# no fluid texture warnings
cl="$ROOT/hbm_work/logs/n0/p4s-client-smoke.log"; cr=FAIL; [ -f "$cl" ] && ! grep -qiE 'missing textures in model .*_fluid' "$cl" && cr=PASS
printf 'CLIENT-no-fluid-texture-warnings\t%s\tno missing fluid textures\t%s\n' "hbm_work/logs/n0/p4s-client-smoke.log" "$cr" >> "$TSV"
{
 echo "# 39 桶/流体方块审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_p4s.sh\`；数据源 \`hbm_work/audit/p4s.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
