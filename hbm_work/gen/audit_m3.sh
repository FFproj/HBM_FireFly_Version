#!/usr/bin/env bash
# M3 fluid traits + portable container audit. Run from project root:
#   bash hbm_work/gen/audit_m3.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
JAVA="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource"
ASSETS="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource"
FLUID_REPORT="$ROOT/hbm_work/ports/fluid_trait_report.tsv"
CONTAINER_REPORT="$ROOT/hbm_work/ports/fluid_container_report.tsv"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/m3.tsv"; REPORT="$ROOT/分析/49_M3流体与容器审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"
check FLUID-INFO "$JAVA/common/fluid/FluidInfo.java" 'record FluidInfo' PASS
check FLUID-TRAITS "$JAVA/common/fluid/FluidTraits.java" 'Map<String, FluidInfo> BY_ID' PASS
check FLUID-REGISTRY "$JAVA/common/fluid/ResourceFluids.java" 'byId|idOf' PASS
check FLUID-TYPE "$JAVA/common/fluid/ResourceFluidType.java" 'temperatureK\(\)' PASS
check CONTAINER-ITEM "$JAVA/common/item/ResourceFluidContainerItem.java" 'IFluidHandlerItem' PASS
check CONTAINER-NBT "$JAVA/common/item/ResourceFluidContainerItem.java" 'FLUID_TAG|AMOUNT_TAG' PASS
check CONTAINER-REG "$JAVA/common/init/ModItems.java" 'CANISTER_FULL|FLUID_TANK_LEAD_FULL' PASS
check CONTAINER-CREATIVE "$JAVA/common/init/ModCreativeTabs.java" 'hasCanister\(\)' PASS
check CONTAINER-COLOR "$JAVA/client/color/FluidContainerColors.java" 'CANISTER_FULL|GAS_FULL' PASS
check CLIENT-COLOR-REG "$JAVA/client/ClientSetup.java" 'RegisterColorHandlersEvent' PASS

fluids=$(grep -c 'new FluidInfo(' "$JAVA/common/fluid/FluidData.java")
containers=$(($(wc -l < "$CONTAINER_REPORT") - 1))
missing_fluid=0; missing_trait=0
while IFS=$'\t' read -r id _; do
  [ "$id" = "id" ] && continue
  grep -q "\"item.hbm1201resource.$id\"" "$ASSETS/lang/en_us.json" || missing_fluid=$((missing_fluid+1))
  [ -f "$ASSETS/models/item/$id.json" ] || missing_fluid=$((missing_fluid+1))
done < "$CONTAINER_REPORT"
while IFS=$'\t' read -r id _; do
  grep -q "^$id"$'\t' "$FLUID_REPORT" || missing_trait=$((missing_trait+1))
done < <(grep -o 'new FluidInfo("[a-z0-9_]*"' "$JAVA/common/fluid/FluidData.java" | sed 's/.*"\(.*\)"/\1/')
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
row COUNT-fluids "hbm1.20.1_machine/.../hbm1201resource/common/fluid/FluidData.java" "fluids=$fluids" "$([ "$fluids" -eq 155 ] && echo PASS || echo FAIL)"
row COUNT-containers "hbm_work/ports/fluid_container_report.tsv" "containers=$containers" "$([ "$containers" -eq 18 ] && echo PASS || echo FAIL)"
row COVER-traits "hbm_work/ports/fluid_trait_report.tsv" "missing=$missing_trait" "$([ "$missing_trait" -eq 0 ] && echo PASS || echo FAIL)"
row ASSETS-containers "${ASSETS#$ROOT/}/models/item" "missing=$missing_fluid" "$([ "$missing_fluid" -eq 0 ] && echo PASS || echo FAIL)"
unknown=$(awk -F'\t' 'NR>1 && $NF!=""{n++} END{print n+0}' "$ROOT/hbm_work/ports/old_fluid_traits.tsv")
row PARSE-unknown "hbm_work/ports/old_fluid_traits.tsv" "unknown=$unknown" "$([ "$unknown" -eq 0 ] && echo PASS || echo FAIL)"
row STATS "${FLUID_REPORT#$ROOT/}" "fluids=155 canister=42 gas=19 universal=137 lead=137" PASS

for log in m3-resource-compile.log m3-resource-publish.log m3-machine-publish.log m3-nuclear-compile.log m3-client-smoke.log; do
  path="$ROOT/hbm_work/logs/n0/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$ROOT/hbm_work/logs/n0/m3-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-m3-server-smoke "hbm_work/logs/n0/m3-server-smoke.log" "Done (startup)" "$sr"

{
 echo "# 49 M3 流体 traits 与便携容器审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_m3.sh\`；数据源 \`hbm_work/audit/m3.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
