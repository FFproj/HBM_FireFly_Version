#!/usr/bin/env bash
# Press family audit. Run from project root: bash hbm_work/gen/audit_press_family.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
RES="$ROOT/hbm1.20.1_machine/hbm1201machine"
MAC="$ROOT/hbm1.20.1_machine/hbm1201machine"
BD="$RES/src/main/resources/assets/hbm1201resource"
MD="$MAC/src/main/resources/assets/hbm1201machine"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/press_family.tsv"; REPORT="$ROOT/分析/81_冲压家族审计.md"
mkdir -p "$OUT"
: > "$TSV"; printf 'id\tfile\texpected\tactual\tresult\n' >> "$TSV"
row(){ printf '%s\t%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" "$5" >> "$TSV"; }
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local n=0; [ -f "$file" ] && n=$(grep -Ec "$pattern" "$file" || true); [ "$n" -gt 0 ] && r=PASS || r=FAIL; row "$id" "${file#$ROOT/}" "$expect" "$n" "$r"; }
count_eq(){ local id="$1" file="$2" pattern="$3" want="$4"; local n; n=$(grep -Ec "$pattern" "$file" 2>/dev/null || true); [ "$n" -eq "$want" ] && r=PASS || r=FAIL; row "$id" "${file#$ROOT/}" "$want" "$n" "$r"; }
count_glob(){ local id="$1" dir="$2" pattern="$3" want="$4"; local n; n=$(find "$dir" -maxdepth 1 -type f -name "$pattern" | wc -l); [ "$n" -eq "$want" ] && r=PASS || r=FAIL; row "$id" "${dir#$ROOT/}" "$want ($pattern)" "$n" "$r"; }
check_file(){ local id="$1" file="$2"; local r=FAIL; [ -f "$file" ] && r=PASS; row "$id" "${file#$ROOT/}" 'exists' "$([ -f "$file" ] && echo yes || echo no)" "$r"; }

# --- stamps ---
check STAMP-DATA "$RES/src/main/java/org/ffp/hbm1201resource/common/item/LegacyStampData.java" 'new Info\(' 'record entries'
count_eq STAMP-RECORDS "$RES/src/main/java/org/ffp/hbm1201resource/common/item/LegacyStampData.java" 'new Info\(' 32
check STAMP-ENUM "$RES/src/main/java/org/ffp/hbm1201resource/common/item/StampType.java" 'PLATE|C9|PRINTING8' 'enum values'
check STAMP-ITEM "$RES/src/main/java/org/ffp/hbm1201resource/common/item/LegacyStampItem.java" 'class LegacyStampItem' 'class'
check STAMP-WEAR "$RES/src/main/java/org/ffp/hbm1201resource/common/item/LegacyStampItem.java" 'static boolean wear' 'wear helper'
check STAMP-REG "$RES/src/main/java/org/ffp/hbm1201resource/common/init/ModItems.java" 'LEGACY_STAMP_ITEMS' 'registration map'
count_glob STAMP-MODELS "$BD/models/item" 'stamp_*.json' 32
count_glob STAMP-TEXTURES "$BD/textures/item" 'stamp_*.png' 32
count_eq STAMP-LANG-EN "$BD/lang/en_us.json" 'item\.hbm1201resource\.stamp_' 32
count_eq STAMP-LANG-ZH "$BD/lang/zh_cn.json" 'item\.hbm1201resource\.stamp_' 32

# --- recipe type / JSON ---
check PRESS-RECIPE "$MAC/src/main/java/org/ffp/hbm1201machine/common/recipe/PressRecipe.java" 'class PressRecipe' 'class'
check PRESS-TYPE "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/ModRecipeTypes.java" 'PRESS_SERIALIZER|"press"' 'type registration'
count_glob PRESS-JSON "$MAC/src/main/resources/data/hbm1201machine/recipes" 'press_*.json' 24

# --- machines ---
check PRESS-SOLID "$MAC/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/MachinePressBehavior.java" 'class MachinePressBehavior' 'class'
check PRESS-SOLID-ROLE "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java" 'machine_press", MachineRole\.PASSIVE' 'PASSIVE'
check PRESS-ELECTRIC "$MAC/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/ElectricPressBehavior.java" 'class ElectricPressBehavior' 'class'
check PRESS-ELECTRIC-ROLE "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java" 'machine_epress", MachineRole\.CONSUMER, 50_000L' '50k CONSUMER'
check PRESS-BEHAVIOR-REG "$MAC/src/main/java/org/ffp/hbm1201machine/common/event/CommonSetupEvents.java" 'MachinePressBehavior|ElectricPressBehavior' 'registered'
check PRESS-MENUS "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/ModMenus.java" 'MACHINE_PRESS|ELECTRIC_PRESS' 'menus'
check PRESS-SCREENS "$MAC/src/main/java/org/ffp/hbm1201machine/client/ClientSetupEvents.java" 'MachinePressScreen|ElectricPressScreen' 'screens'

# --- GUI alignment (asset-matched old container coords) ---
check PRESS-GUI-COORDS "$MAC/src/main/java/org/ffp/hbm1201machine/common/menu/MachinePressMenu.java" '26, 53|80, 17|80, 53|140, 35|120, 178' 'slots/player'
check PRESS-GUI-ROW "$MAC/src/main/java/org/ffp/hbm1201machine/common/menu/MachinePressMenu.java" '8 \+ \(i - 4\) \* 18, 84' 'unused 9-slot row'
check PRESS-GUI-SIZE "$MAC/src/main/java/org/ffp/hbm1201machine/client/screen/MachinePressScreen.java" 'imageHeight = 202' '202 px'
check EPRESS-GUI-COORDS "$MAC/src/main/java/org/ffp/hbm1201machine/common/menu/ElectricPressMenu.java" '44, 53|80, 17|80, 53|140, 35|44, 21|84, 142' 'slots/player'
check EPRESS-GUI-SIZE "$MAC/src/main/java/org/ffp/hbm1201machine/client/screen/ElectricPressScreen.java" 'imageHeight = 166' '166 px'
check EPRESS-ENERGY-BAR "$MAC/src/main/java/org/ffp/hbm1201machine/client/screen/ElectricPressScreen.java" 'ENERGY_X = 17|ENERGY_BOTTOM = 69|ENERGY_H = 52' 'bar 17/69/52'

# --- conveyor press belt rendering ---
check BELT-MTL "$MAC/src/main/resources/assets/hbm1201machine/models/machines/machine_conveyor_press.mtl" 'newmtl belt' 'belt material'
check BELT-USEMTL "$MAC/src/main/resources/assets/hbm1201machine/models/machines/machine_conveyor_press.obj" '^usemtl belt' 'belt group material'
check_file BELT-TEX "$MD/textures/block/machine_conveyor_press_belt.png"

# --- preheater ---
check PREHEATER-BLOCK "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/ModBlocks.java" 'PRESS_PREHEATER' 'block'
check PREHEATER-ITEM "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/ModItems.java" 'PRESS_PREHEATER' 'item'
check PREHEATER-STATE "$MD/blockstates/press_preheater.json" 'model' 'blockstate'
check PREHEATER-MODEL "$MD/models/block/press_preheater.json" 'cube_all' 'model'
check_file PREHEATER-TEX "$MD/textures/block/press_preheater.png"
check PREHEATER-LOOT "$MD/loot_tables/blocks/press_preheater.json" 'minecraft:item' 'loot'

# --- per-machine diff docs ---
check DIFF-PRESS "$ROOT/分析/机器差异/machine_press.md" 'machine_press' 'doc'
check DIFF-EPRESS "$ROOT/分析/机器差异/machine_epress.md" 'machine_epress' 'doc'

# --- logs ---
for log in press-resource-publish.log press-machine-compile.log press-machine-publish.log press-nuclear-compile.log press-client-smoke.log; do
  p="$LOG/$log"; r=FAIL; [ -f "$p" ] && grep -q 'BUILD SUCCESSFUL' "$p" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" 'BUILD SUCCESSFUL' '-' "$r"
done
p="$LOG/press-server-smoke.log"; r=FAIL; [ -f "$p" ] && grep -q 'Done (' "$p" && r=PASS
row LOG-server-smoke "hbm_work/logs/n0/press-server-smoke.log" 'Done (startup)' '-' "$r"
missing=$(grep -aicE 'missing texture|unable to load model.*hbm1201(resource|machine)' "$LOG/press-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/press-client-smoke.log" 'resource_missing=0' "$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"
profile="$(cygpath -w "$MAC/run/devmonitor-profile.json")"
metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length,Object.values(d.eventHandlers||{}).filter(v=>v&&v.neverFired).length,(d.threadConfusion||[]).filter(v=>v&&v.suspicious).length].join(','))" "$profile" 2>/dev/null || echo '?,?,?,?')
row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" 'byException,findings,neverFired,suspicious=0' "$metrics" "$([ "$metrics" = '0,0,0,0' ] && echo PASS || echo FAIL)"

{
 echo "# 81 冲压家族审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_press_family.sh\`；数据源 \`hbm_work/audit/press_family.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望 | 实际 | 结果 |'; echo '|---|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file expected actual result; do echo "| $id | \`$file\` | $expected | $actual | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$5=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$5=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
