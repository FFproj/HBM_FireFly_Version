#!/usr/bin/env bash
# Fluid texture / bucket appearance fix audit. Run from project root:
#   bash hbm_work/gen/audit_fluidfix.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
JAVA="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource"
ASSETS="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/fluidfix.tsv"; REPORT="$ROOT/分析/51_流体修复审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check FLUID-ID "$JAVA/common/fluid/ResourceFluidType.java" 'getDescriptionId\(\)' PASS
check FLUID-ID-NOT "$JAVA/common/fluid/ResourceFluidType.java" 'apply\(id, consumer\)' EXPECT_ABSENT
check RENDER-LAYER "$JAVA/client/ClientSetup.java" 'ItemBlockRenderTypes\.setRenderLayer' PASS
check RENDER-TRANSLUCENT "$JAVA/client/ClientSetup.java" 'RenderType\.translucent' PASS
check BUCKET-COLOR "$JAVA/client/ClientSetup.java" 'FLUID_BUCKETS' PASS
check DEBUG-REMOVED "$JAVA/client/FluidSpriteDebug.java" 'M3DEBUG' EXPECT_ABSENT

fluids=$(grep -c 'new FluidInfo(' "$JAVA/common/fluid/FluidData.java")
fluid_tex=$(find "$ASSETS/textures/block" -maxdepth 1 -name 'fluid_*_still.png' | wc -l)
buckets=$(find "$ASSETS/models/item" -maxdepth 1 -name '*_bucket.json' | wc -l)
bad_bucket=$(grep -L 'forge:item/mask/bucket_fluid' "$ASSETS"/models/item/*_bucket.json | wc -l)
water_bucket=$(grep -l 'minecraft:item/water_bucket' "$ASSETS"/models/item/*_bucket.json | wc -l)
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
row COUNT-fluids "hbm1.20.1_machine/.../hbm1201resource/common/fluid/FluidData.java" "fluids=$fluids" "$([ "$fluids" -eq 155 ] && echo PASS || echo FAIL)"
row COUNT-fluid-textures "${ASSETS#$ROOT/}/textures/block" "stack=155 count=$fluid_tex" "$([ "$fluid_tex" -eq 155 ] && echo PASS || echo FAIL)"
row COUNT-buckets "${ASSETS#$ROOT/}/models/item" "buckets=$buckets" "$([ "$buckets" -eq 153 ] && echo PASS || echo FAIL)"
row BUCKET-MASK "${ASSETS#$ROOT/}/models/item" "bad=$bad_bucket" "$([ "$bad_bucket" -eq 0 ] && echo PASS || echo FAIL)"
row BUCKET-NO-WATER "${ASSETS#$ROOT/}/models/item" "water_bucket=$water_bucket" "$([ "$water_bucket" -eq 0 ] && echo PASS || echo FAIL)"
zh_bucket=$(grep -c '"item.hbm1201resource\..*_bucket": ".*桶"' "$ASSETS/lang/zh_cn.json")
row BUCKET-ZH "${ASSETS#$ROOT/}/lang/zh_cn.json" "zh=$zh_bucket" "$([ "$zh_bucket" -eq 153 ] && echo PASS || echo FAIL)"

for log in fluidfix-resource-publish.log fluidfix-machine-publish.log fluidfix-nuclear-compile.log fluidfix-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/fluidfix-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-fluidfix-server-smoke "hbm_work/logs/n0/fluidfix-server-smoke.log" "Done (startup)" "$sr"
missing=$(grep -icE 'missing texture|unable to load model.*hbm1201resource|FileNotFoundException.*hbm1201resource' "$LOG/fluidfix-client-smoke.log" 2>/dev/null || true)
missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/fluidfix-client-smoke.log" "resource_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 51 流体贴图与桶外观修复审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_fluidfix.sh\`；数据源 \`hbm_work/audit/fluidfix.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
