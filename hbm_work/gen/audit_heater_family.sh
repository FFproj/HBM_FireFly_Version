#!/usr/bin/env bash
# Heater family audit. Run from project root:
#   bash hbm_work/gen/audit_heater_family.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
GUI="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/machine"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/heater_family.tsv"; REPORT="$ROOT/分析/91_加热器家族审计.md"
mkdir -p "$OUT"

check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

# --- behaviours ---
check BEHAVIOR-OVEN  "$JAVA/common/machine/behavior/HeaterOvenBehavior.java"  'class HeaterOvenBehavior' PASS
check OVEN-NUM       "$JAVA/common/machine/behavior/HeaterOvenBehavior.java"  'MAX_HEAT = 500_000' PASS
check OVEN-TIMEMULT  "$JAVA/common/machine/behavior/HeaterOvenBehavior.java"  'TIME_MULT = 0.125D' PASS
check OVEN-PULL      "$JAVA/common/machine/behavior/HeaterOvenBehavior.java"  'HEAT_EFF = 0.5D' PASS
check BEHAVIOR-OIL   "$JAVA/common/machine/behavior/HeaterOilburnerBehavior.java" 'class HeaterOilburnerBehavior' PASS
check OIL-TANK       "$JAVA/common/machine/behavior/HeaterOilburnerBehavior.java" 'TANK_CAPACITY = 16_000' PASS
check OIL-CONTAINER  "$JAVA/common/machine/behavior/HeaterOilburnerBehavior.java" 'loadFromContainer' PASS
check OIL-CAP        "$JAVA/common/machine/behavior/HeaterOilburnerBehavior.java" 'ForgeCapabilities.FLUID_HANDLER_ITEM' PASS
check OIL-FULL-NOCOOL "$JAVA/common/machine/behavior/HeaterOilburnerBehavior.java" 'heat < MAX_HEAT' PASS
check BEHAVIOR-HEATEX "$JAVA/common/machine/behavior/HeaterHeatexBehavior.java" 'class HeaterHeatexBehavior' PASS
check HEATEX-TANK    "$JAVA/common/machine/behavior/HeaterHeatexBehavior.java" 'TANK_CAPACITY = 24_000' PASS
check HEATEX-MUG     "$JAVA/common/machine/behavior/HeaterHeatexBehavior.java" 'mug_hot' PASS
check HEATEX-STEAM   "$JAVA/common/machine/behavior/HeaterHeatexBehavior.java" 'ultrahotsteam' PASS
check HEATEX-EFF     "$JAVA/common/machine/behavior/HeaterHeatexBehavior.java" 'efficiency' PASS

# --- menus / screens ---
check MENU-OVEN      "$JAVA/common/menu/HeaterOvenMenu.java" 'class HeaterOvenMenu' PASS
check MENU-OIL       "$JAVA/common/menu/HeaterOilburnerMenu.java" 'class HeaterOilburnerMenu' PASS
check MENU-HEATEX    "$JAVA/common/menu/HeaterHeatexMenu.java" 'class HeaterHeatexMenu' PASS
check SCREEN-OVEN    "$JAVA/client/screen/HeaterOvenScreen.java" 'class HeaterOvenScreen' PASS
check SCREEN-OIL     "$JAVA/client/screen/HeaterOilburnerScreen.java" 'class HeaterOilburnerScreen' PASS
check SCREEN-HEATEX  "$JAVA/client/screen/HeaterHeatexScreen.java" 'class HeaterHeatexScreen' PASS
check MENU-REG-OVEN  "$JAVA/common/init/ModMenus.java" 'HEATER_OVEN' PASS
check MENU-REG-OIL   "$JAVA/common/init/ModMenus.java" 'HEATER_OILBURNER' PASS
check MENU-REG-HEATEX "$JAVA/common/init/ModMenus.java" 'HEATER_HEATEX' PASS
check SCREEN-REG-OVEN "$JAVA/client/ClientSetupEvents.java" 'HEATER_OVEN' PASS
check SCREEN-REG-OIL "$JAVA/client/ClientSetupEvents.java" 'HEATER_OILBURNER' PASS
check SCREEN-REG-HEATEX "$JAVA/client/ClientSetupEvents.java" 'HEATER_HEATEX' PASS
check BEH-REG-OVEN   "$JAVA/common/event/CommonSetupEvents.java" 'HeaterOvenBehavior.MACHINE' PASS
check BEH-REG-OIL    "$JAVA/common/event/CommonSetupEvents.java" 'HeaterOilburnerBehavior.MACHINE' PASS
check BEH-REG-HEATEX "$JAVA/common/event/CommonSetupEvents.java" 'HeaterHeatexBehavior.MACHINE' PASS

# --- roles ---
check ROLE-OVEN      "$JAVA/common/init/MachineRegistry.java" 'new MachineDef\("heater_oven", MachineRole.PASSIVE\)' PASS
check ROLE-OIL       "$JAVA/common/init/MachineRegistry.java" 'new MachineDef\("heater_oilburner", MachineRole.PASSIVE\)' PASS
check ROLE-HEATEX    "$JAVA/common/init/MachineRegistry.java" 'new MachineDef\("heater_heatex", MachineRole.PASSIVE\)' PASS
check SHAPE-CLAMP    "$JAVA/common/init/MachineShapes.java" 'Math\.max\(box\[0\], -1\.0\)' PASS
check SHAPE-ZCLAMP   "$JAVA/common/init/MachineShapes.java" 'Math\.min\(box\[5\], 1\.0\)' PASS
check SHAPE-DIRECT   "$JAVA/common/init/MachineShapes.java" 'boolean directPlace' PASS
check CLICK-FALLTHRU "$JAVA/common/block/MachineBlock.java" 'fluidContainer && !be\.hasMenu\(\)' PASS
check CLICK-SNEAK    "$JAVA/common/block/MachineBlock.java" 'player\.isShiftKeyDown\(\)' PASS
check CLICK-CONTAINER "$JAVA/common/block/MachineBlock.java" 'boolean fluidContainer' PASS
check SLICED-FALLTHRU "$JAVA/common/block/SlicedMachinePartBlock.java" 'fluidContainer && !be\.hasMenu\(\)' PASS
check SLICED-SNEAK    "$JAVA/common/block/SlicedMachinePartBlock.java" 'player\.isShiftKeyDown\(\)' PASS
check MANUAL-SLICE  "$JAVA/common/init/SliceManifests.java" 'ManualSliceManifests\.addTo' PASS
check MANUAL-OIL    "$JAVA/common/init/ManualSliceManifests.java" 'heater_oilburner' PASS
check MANUAL-HEATEX "$JAVA/common/init/ManualSliceManifests.java" 'heater_heatex' PASS
check MANUAL-2LAYER "$JAVA/common/init/ManualSliceManifests.java" 'BLOCK_3X3X2' PASS
check MANUAL-BUILD2 "$JAVA/common/init/ManualSliceManifests.java" 'build3x3\(2\)' PASS
check SLICE-MIGRATE "$JAVA/common/blockentity/MachineBlockEntity.java" 'SliceMultiblock\.place\(level, worldPosition' PASS
for asset in blockstates/machine_part_heater_oilburner.json models/block/machine_part_heater_oilburner.json models/item/machine_part_heater_oilburner.json blockstates/machine_part_heater_heatex.json models/block/machine_part_heater_heatex.json models/item/machine_part_heater_heatex.json; do
  p="$MACH/src/main/resources/assets/hbm1201machine/$asset"
  row "ASSET-$asset" "hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/$asset" "exists" "$([ -f "$p" ] && echo PASS || echo FAIL)"
done
row SHAPE-PROBE "hbm_work/audit/heater_shape_probe.txt" "oilburner_master_full_cube" "$([ -f "$ROOT/hbm_work/audit/heater_shape_probe.txt" ] && grep -q 'heater_oilburner south \[AABB\[0.0, 0.0, 0.0\] -> \[1.0, 1.0, 1.0\]\]' "$ROOT/hbm_work/audit/heater_shape_probe.txt" && echo PASS || echo FAIL)"

parts=$(grep -c 'POS .*sliced_machine_part' "$ROOT/hbm_work/audit/heater_world_parts_2tall.tsv" 2>/dev/null || true); parts=${parts:-0}
row WORLD-PARTS "hbm_work/audit/heater_world_parts_2tall.tsv" "migrated_parts=$parts" "$([ "$parts" -ge 34 ] && echo PASS || echo FAIL)"
y1=$(grep -c 'POS .*,-59,' "$ROOT/hbm_work/audit/heater_world_parts_2tall.tsv" 2>/dev/null || true); y1=${y1:-0}
row WORLD-Y1 "hbm_work/audit/heater_world_parts_2tall.tsv" "upper_layer_parts=$y1" "$([ "$y1" -ge 18 ] && echo PASS || echo FAIL)"
formed=0
for p in "x=69 y=-60 z=29" "x=85 y=-60 z=28"; do
  grep -q "$p nbt=.*\"formed\":1" "$ROOT/hbm_work/audit/heater_world_bes_2tall.tsv" 2>/dev/null && formed=$((formed+1))
done
row WORLD-FORMED "hbm_work/audit/heater_world_bes_2tall.tsv" "formed_oilburners=$formed/2" "$([ "$formed" -eq 2 ] && echo PASS || echo FAIL)"

# --- assets ---
row GUI-HEATING-OVEN "${GUI#$ROOT/}/gui_heating_oven.png" "exists=$([ -f "$GUI/gui_heating_oven.png" ] && echo 1 || echo 0)" "$([ -f "$GUI/gui_heating_oven.png" ] && echo PASS || echo FAIL)"
row GUI-OILBURNER    "${GUI#$ROOT/}/gui_oilburner.png"    "exists=$([ -f "$GUI/gui_oilburner.png" ] && echo 1 || echo 0)" "$([ -f "$GUI/gui_oilburner.png" ] && echo PASS || echo FAIL)"
row GUI-HEATEX       "${GUI#$ROOT/}/gui_heatex.png"       "exists=$([ -f "$GUI/gui_heatex.png" ] && echo 1 || echo 0)" "$([ -f "$GUI/gui_heatex.png" ] && echo PASS || echo FAIL)"

cool=$(grep -c 'new CoolInfo(' "$JAVA/common/machine/behavior/HeaterHeatexBehavior.java")
row COUNT-coolable "${JAVA#$ROOT/}/common/machine/behavior/HeaterHeatexBehavior.java" "entries=$cool" "$([ "$cool" -ge 16 ] && echo PASS || echo FAIL)"

JAR="$ROOT/maven/org/ffp/hbm1201machine/0.1.0/hbm1201machine-0.1.0.jar"
for cls in HeaterOvenMenu HeaterOilburnerMenu HeaterHeatexMenu HeaterHeatexScreen; do
  hits=FAIL; [ -f "$JAR" ] && unzip -l "$JAR" 2>/dev/null | grep -q "org/ffp/hbm1201machine/.*/$cls.class" && hits=PASS
  row "JAR-$cls" "maven/org/ffp/hbm1201machine/0.1.0/hbm1201machine-0.1.0.jar" "$cls.class" "$hits"
done

# --- build / smoke logs ---
for log in heater-2tall-compile.log heater-2tall-machine-publish.log heater-2tall-nuclear-compile.log heater-2tall-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/heater-2tall-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/heater-2tall-server-smoke.log" "Done (startup)" "$sr"

parse=$(grep -icE 'Failed to parse recipe|Parsing error' "$sl" 2>/dev/null || true); parse=${parse:-0}
row LOG-recipe-parse "hbm_work/logs/n0/heater-2tall-server-smoke.log" "parse_errors=$parse" "$([ "$parse" -eq 0 ] && echo PASS || echo FAIL)"

missing=$(grep -icE 'missing texture|Unable to load model.*hbm1201machine' "$LOG/heater-2tall-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/heater-2tall-client-smoke.log" "heater_asset_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

profile="$(cygpath -m "$MACH/run/devmonitor-profile.json")"
metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length,Object.values(d.eventHandlers||{}).filter(v=>v&&v.neverFired).length,(d.threadConfusion||[]).filter(v=>v&&v.suspicious).length].join(','))" "$profile" 2>/dev/null || echo '?,?,?,?')
row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" '0,0,0,0' "$([ "$metrics" = '0,0,0,0' ] && echo PASS || echo FAIL)"

{
 echo "# 91 加热器家族审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_heater_family.sh\`；数据源 \`hbm_work/audit/heater_family.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
