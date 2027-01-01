#!/usr/bin/env bash
# P4 resource content audit. Run from project root:
#   bash hbm_work/gen/audit_p4r.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
RES="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$RES/src/main/java/org/ffp/hbm1201resource"
ASSETS="$RES/src/main/resources/assets/hbm1201resource"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/p4r.tsv"; REPORT="$ROOT/分析/37_材料流体搬迁审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"
check MAT-data "$JAVA/common/material/MaterialData.java" 'public static final List<MaterialInfo> ALL' PASS
check MAT-count "$JAVA/common/material/MaterialData.java" 'new MaterialInfo' PASS
check MAT-register "$JAVA/common/init/ModMaterials.java" 'MaterialData.ALL' PASS
check ITEM-material "$JAVA/common/item/MaterialItem.java" 'class MaterialItem' PASS
check ITEM-register "$JAVA/common/init/ModItems.java" 'MATERIAL_ITEMS' PASS
check BLOCK-material "$JAVA/common/block/MaterialBlock.java" 'class MaterialBlock' PASS
check BLOCK-register "$JAVA/common/init/ModBlocks.java" 'MATERIAL_BLOCKS' PASS
check FLUID-data "$JAVA/common/fluid/FluidData.java" 'public static final List<FluidInfo> ALL' PASS
check FLUID-register "$JAVA/common/init/ModFluids.java" 'ForgeFlowingFluid.Source' PASS
check FLUID-type "$JAVA/common/fluid/ResourceFluidType.java" 'class ResourceFluidType' PASS
check FLUID-client "$JAVA/client/fluid/ResourceFluidClientTextures.java" 'class ResourceFluidClientTextures' PASS
check FLUID-main "$JAVA/Hbm1201resource.java" 'ModFluids.register' PASS
# resource counts
count_row(){ local id="$1" dir="$2" glob="$3"; local n=$(find "$dir" -maxdepth 1 -name "$glob" | wc -l); local r=PASS; [ "$n" -gt 0 ] || r=FAIL; printf '%s\t%s\tcount=%s\t%s\n' "$id" "${dir#$ROOT/}" "$n" "$r" >> "$TSV"; }
count_row ASSET-item-models "$ASSETS/models/item" '*.json'
count_row ASSET-item-textures "$ASSETS/textures/item" '*.png'
count_row ASSET-block-models "$ASSETS/models/block" '*.json'
count_row ASSET-blockstates "$ASSETS/blockstates" '*.json'
count_row ASSET-fluid-textures "$ASSETS/textures/fluid" '*_still.png'
count_row ASSET-lang-en "$ASSETS/lang" 'en_us.json'
count_row ASSET-lang-zh "$ASSETS/lang" 'zh_cn.json'
# logs
for log in p4r-resource-compile.log p4r-resource-publish.log p4r-machine-publish.log p4r-nuclear-compile.log p4r-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  printf 'LOG-%s\t%s\tBUILD SUCCESSFUL\t%s\n' "$log" "hbm_work/logs/n0/$log" "$r" >> "$TSV"
done
sl="$ROOT/hbm_work/logs/n0/p4r-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
printf 'LOG-server-smoke\t%s\tDone (startup)\t%s\n' "hbm_work/logs/n0/p4r-server-smoke.log" "$sr" >> "$TSV"
{
 echo "# 37 材料/流体搬迁审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_p4r.sh\`；数据源 \`hbm_work/audit/p4r.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
