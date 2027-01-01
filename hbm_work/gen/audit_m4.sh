#!/usr/bin/env bash
# M4 ore drops / worldgen / tags audit. Run from project root:
#   bash hbm_work/gen/audit_m4.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
RES="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$RES/src/main/java/org/ffp/hbm1201resource"
ASSETS="$RES/src/main/resources/assets/hbm1201resource"
DATA="$RES/src/main/resources/data/hbm1201resource"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/m4.tsv"; REPORT="$ROOT/分析/53_M4矿物审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check LOOT-FLUORITE "$DATA/loot_tables/blocks/ore_fluorite.json" 'silk_touch' PASS
check LOOT-FLUORITE-FORTUNE "$DATA/loot_tables/blocks/ore_fluorite.json" 'minecraft:fortune' PASS
check LOOT-NETHER-FIRE "$DATA/loot_tables/blocks/ore_nether_fire.json" 'random_chance' PASS
check LOOT-OIL-NO-SILK "$DATA/loot_tables/blocks/ore_oil.json" 'silk_touch' EXPECT_ABSENT
check LOOT-ALEX-CAP "$DATA/loot_tables/blocks/ore_alexandrite.json" 'limit_count' PASS
check WORLDGEN-URANIUM "$DATA/worldgen/placed_feature/ore_uranium.json" 'minecraft:height_range' PASS
check WORLDGEN-BIOME-MOD "$DATA/forge/biome_modifier/add_ore_uranium.json" 'gated_add_features' PASS
check WORLDGEN-GNEISS "$DATA/worldgen/configured_feature/stone_gneiss.json" 'stone_gneiss' PASS
check WORLDGEN-DEEPSLATE "$DATA/worldgen/placed_feature/ore_uranium_deepslate.json" 'above_bottom' PASS
check WORLDGEN-DEEPSLATE-TARGET "$DATA/worldgen/configured_feature/ore_uranium.json" 'deepslate_ore_replaceables' PASS
check WORLDGEN-DEEPSLATE-STATE "$DATA/worldgen/configured_feature/ore_uranium.json" 'ore_uranium_deepslate' PASS
check DEEPSLATE-DATA "$JAVA/common/ore/DeepslateOreData.java" 'ore_uranium_deepslate' PASS
check DEEPSLATE-BLOCK "$JAVA/common/init/ModBlocks.java" 'DEEPSLATE_ORES' PASS
check DEEPSLATE-ITEM "$JAVA/common/init/ModItems.java" 'DEEPSLATE_ORE_ITEMS' PASS
check DEEPSLATE-LOOT "$DATA/loot_tables/blocks/ore_fluorite_deepslate.json" 'ore_fluorite_deepslate' PASS
check DEEPSLATE-TAG "${RES#$ROOT/}/src/main/resources/data/forge/tags/blocks/ores.json" 'ore_uranium_deepslate' PASS
check WORLDGEN-DEPTH-NETHER "$DATA/worldgen/configured_feature/ore_depth_nether_neodymium.json" 'stone_depth_nether' PASS
check WORLDGEN-DEPTH-NETHER-HIGH "$DATA/worldgen/placed_feature/ore_depth_nether_neodymium_high.json" 'minecraft:height_range' PASS
check TAG-ORE-MATERIAL "$RES/src/main/resources/data/forge/tags/items/ores/uranium.json" 'ore_nether_uranium' PASS
check TAG-PICKAXE "$RES/src/main/resources/data/minecraft/tags/blocks/mineable/pickaxe.json" 'stone_gneiss' PASS
check TAG-INGOTS "$RES/src/main/resources/data/forge/tags/items/ingots.json" 'hbm1201resource:ingot_' PASS
check DROP-ITEMS "$JAVA/common/init/ModItems.java" 'COAL_INFERNAL' PASS
check HOST-STONES "$JAVA/common/init/ModBlocks.java" 'STONE_DEPTH_NETHER' PASS

loot=$(find "$DATA/loot_tables/blocks" -maxdepth 1 -name 'ore_*.json' | wc -l)
cfgs=$(find "$DATA/worldgen/configured_feature" -maxdepth 1 -name '*.json' | wc -l)
placed=$(find "$DATA/worldgen/placed_feature" -maxdepth 1 -name '*.json' | wc -l)
mods=$(find "$DATA/forge/biome_modifier" -maxdepth 1 -name '*.json' | wc -l)
tags=$(find "$RES/src/main/resources/data" -path '*/tags/*' -name '*.json' | wc -l)
dropitems=$(find "$ASSETS/models/item" -maxdepth 1 \( -name 'fluorite.json' -o -name 'niter.json' -o -name 'sulfur.json' -o -name 'lignite.json' -o -name 'cinnebar.json' -o -name 'oil_tar.json' -o -name 'coal_infernal.json' \) | wc -l)
dsloot=$(find "$DATA/loot_tables/blocks" -maxdepth 1 -name 'ore_*_deepslate.json' | wc -l)
dsmodels=$(find "$ASSETS/models/item" -maxdepth 1 -name 'ore_*_deepslate.json' | wc -l)
row COUNT-loot "${DATA#$ROOT/}/loot_tables/blocks" "loot=$loot deepslate_loot=$dsloot" "$([ "$loot" -eq 51 ] && [ "$dsloot" -eq 16 ] && echo PASS || echo FAIL)"
row COUNT-deepslate-assets "${ASSETS#$ROOT/}/models/item" "models=$dsmodels" "$([ "$dsmodels" -eq 16 ] && echo PASS || echo FAIL)"
row COUNT-worldgen "${DATA#$ROOT/}/worldgen" "configured=$cfgs placed=$placed modifiers=$mods" "$([ "$cfgs" -ge 35 ] && [ "$placed" -ge 35 ] && [ "$mods" -ge 35 ] && echo PASS || echo FAIL)"
row COUNT-tags "${RES#$ROOT/}/src/main/resources/data" "tags=$tags" "$([ "$tags" -ge 900 ] && echo PASS || echo FAIL)"
row ASSETS-drop-items "${ASSETS#$ROOT/}/models/item" "items=$dropitems" "$([ "$dropitems" -eq 7 ] && echo PASS || echo FAIL)"

for log in deepslate-resource-compile.log deepslate-resource-publish.log deepslate-machine-publish.log deepslate-nuclear-compile.log deepslate-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
for log in deepslate-server-smoke.log m4-worldgen-test.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'Done (' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "Done (startup)" "$r"
done
wg_err=$(grep -icE 'Failed to parse|invalid feature|Unknown feature|Codec error|Exception.*worldgen' "$LOG/m4-worldgen-test.log" 2>/dev/null || true); wg_err=${wg_err:-0}
row WORLDGEN-ERRORS "hbm_work/logs/n0/m4-worldgen-test.log" "errors=$wg_err" "$([ "$wg_err" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 53 M4 矿物掉落/世界生成/Tag 审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_m4.sh\`；数据源 \`hbm_work/audit/m4.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
