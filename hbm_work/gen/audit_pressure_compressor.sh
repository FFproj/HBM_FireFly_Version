#!/usr/bin/env bash
# Pressure P0/P1 + compressor family audit.
# Run from project root: bash hbm_work/gen/audit_pressure_compressor.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
MAC="$ROOT/hbm1.20.1_machine/hbm1201machine"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/pressure_compressor.tsv"; REPORT="$ROOT/分析/87_压力与压缩机审计.md"
mkdir -p "$OUT"
: > "$TSV"; printf 'id\tfile\texpected\tactual\tresult\n' >> "$TSV"
row(){ printf '%s\t%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" "$5" >> "$TSV"; }
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local n=0; [ -f "$file" ] && n=$(grep -Ec "$pattern" "$file" || true); [ "$n" -gt 0 ] && r=PASS || r=FAIL; row "$id" "${file#$ROOT/}" "$expect" "$n" "$r"; }
check_file(){ local id="$1" file="$2"; local r=FAIL; [ -f "$file" ] && r=PASS; row "$id" "${file#$ROOT/}" 'exists' "$([ -f "$file" ] && echo yes || echo no)" "$r"; }
count_glob(){ local id="$1" dir="$2" pattern="$3" want="$4"; local n; n=$(find "$dir" -maxdepth 1 -type f -name "$pattern" | wc -l); [ "$n" -eq "$want" ] && r=PASS || r=FAIL; row "$id" "${dir#$ROOT/}" "$want ($pattern)" "$n" "$r"; }

# --- pressure model ---
check TANK-PRESSURE "$CORE/api/fluid/HbmFluidTank.java" 'int pressure' 'field'
check TANK-GET "$CORE/api/fluid/HbmFluidTank.java" 'int getPressure\(\)' 'getter'
check TANK-WITH "$CORE/api/fluid/HbmFluidTank.java" 'withPressure' 'setter'
check TANK-NBT "$CORE/api/fluid/HbmFluidTank.java" '"_p"|key \+ "_p"' 'NBT'
check STORAGE-PRESSURE "$CORE/api/fluid/HbmFluidStorage.java" 'getPressure' 'API'
check STORAGE-VIEW "$CORE/api/fluid/HbmFluidStorage.java" 'viewAtPressure' 'API'
check NET-LAYERS "$CORE/common/network/nodes/FluidNetwork.java" 'pressure <= 5' '0..5 layers'
check NET-VIEW "$CORE/common/network/nodes/FluidNetwork.java" 'viewAtPressure' 'pressure view'
check NET-FOREIGN "$CORE/common/network/nodes/FluidNetwork.java" 'pressure == 0 \? raw : null' 'foreign p0'
check TANK-FILL-GATE "$CORE/api/fluid/HbmFluidTank.java" 'if \(pressure != 0\) return 0' 'external p0 fill'
check TANK-DRAIN-GATE "$CORE/api/fluid/HbmFluidTank.java" 'if \(pressure != 0\) return FluidStack.EMPTY' 'external p0 drain'
check TANK-FILL-INTERNAL "$CORE/api/fluid/HbmFluidTank.java" 'fillInternal' 'internal fill'
check TANK-DRAIN-INTERNAL "$CORE/api/fluid/HbmFluidTank.java" 'drainInternal' 'internal drain'
check NET-INTERNAL "$CORE/common/network/nodes/FluidNetwork.java" 'fillForNet|drainForNet' 'net uses internal'

# --- per-side fluid configuration ---
check SIDE-MODE "$CORE/api/fluid/FluidSideMode.java" 'enum FluidSideMode' 'enum'
check SIDE-VIEW "$CORE/api/fluid/FluidSideView.java" 'class FluidSideView' 'view'
check SIDE-INTERNAL "$CORE/api/fluid/InternalFluidHandler.java" 'interface InternalFluidHandler' 'internal API'
check TANK-SIDE-HOOK "$MAC/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FluidTankBehavior.java" 'fluidSideMode|setFluidSideMode' 'tank hook'
check COMP-SIDE-HOOK "$MAC/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/CompressorBehavior.java" 'fluidHandler\(Direction side\)|fluidSideMode' 'compressor hook'
check CONFIG-ITEM "$MAC/src/main/java/org/ffp/hbm1201machine/common/item/FluidConfiguratorItem.java" 'class FluidConfiguratorItem' 'item'
check CONFIG-USE "$MAC/src/main/java/org/ffp/hbm1201machine/common/block/MachineBlock.java" 'FluidConfiguratorItem' 'block use'
check CONFIG-REG "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/ModItems.java" 'fluid_configurator' 'item registration'
check_file CONFIG-TEX "$MAC/src/main/resources/assets/hbm1201machine/textures/item/fluid_configurator.png"

# --- pressure-capable storage tank ---
TANKBH="$MAC/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FluidTankBehavior.java"
check TANK-PRESSURE-SET "$TANKBH" 'setPressure' 'pressure setter'
check TANK-PRESSURE-DIRTY "$TANKBH" 'lastPressure' 'dirty tracking'
check TANK-PRESSURE-HANDLER "$TANKBH" 'return tank;' 'pressure-aware handler'
check TANKMENU-BUTTON "$MAC/src/main/java/org/ffp/hbm1201machine/common/menu/FluidTankMenu.java" 'BUTTON_PRESSURE|clickMenuButton' 'pressure button'
check TANKSCREEN-BUTTON "$MAC/src/main/java/org/ffp/hbm1201machine/client/screen/FluidTankScreen.java" 'PRESSURE_X|BUTTON_PRESSURE' 'pressure UI'

# --- compressor ports ---
PORTS="$MAC/src/main/java/org/ffp/hbm1201machine/common/init/MachinePorts.java"
check PORT-COMP "$PORTS" 'machine_compressor.*BlockPos\(1, 0, 0\).*BlockPos\(-1, 0, 0\)' '3 cells'
check PORT-COMPACT "$PORTS" 'machine_compressor_compact.*BlockPos\(3, 1, 0\)' '6 cells'
check PORT-DIR-COMP "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/MachinePortDirections.java" 'machine_compressor.*1,0,0=EAST' 'dirs'
check PORT-DIR-COMPACT "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/MachinePortDirections.java" 'machine_compressor_compact.*3,1,0=EAST' 'dirs'

# --- compressor recipe/type ---
check RECIPE "$MAC/src/main/java/org/ffp/hbm1201machine/common/recipe/CompressorRecipe.java" 'class CompressorRecipe' 'class'
check RECIPE-TYPE "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/ModRecipeTypes.java" 'COMPRESSOR_SERIALIZER|"compressor"' 'type'
count_glob RECIPE-JSON "$MAC/src/main/resources/data/hbm1201machine/recipes" 'compressor_*.json' 5

# --- compressor behaviour/registry ---
BEH="$MAC/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/CompressorBehavior.java"
check BEHAVIOR "$BEH" 'class CompressorBehavior' 'class'
check BEHAVIOR-COMPRESSION "$BEH" 'setCompression' 'selector'
check BEHAVIOR-TANKS "$BEH" 'viewAtPressure' 'pressure view'
check BEHAVIOR-RECIPE "$BEH" 'CompressorRecipe.find' 'recipe lookup'
check BEHAVIOR-GENERIC "$BEH" '1_000' 'generic boost'
check BEHAVIOR-UPGRADES "$BEH" 'upgradeLevel' 'upgrades'
check BEHAVIOR-REG "$MAC/src/main/java/org/ffp/hbm1201machine/common/event/CommonSetupEvents.java" 'CompressorBehavior.MACHINES' 'registration'
REG="$MAC/src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java"
check DEF-COMP "$REG" 'machine_compressor", MachineRole\.CONSUMER, 100_000L' '100k'
check DEF-COMPACT "$REG" 'machine_compressor_compact", MachineRole\.CONSUMER, 100_000L' '100k'

# --- menu/screen ---
MENU="$MAC/src/main/java/org/ffp/hbm1201machine/common/menu/CompressorMenu.java"
SCREEN="$MAC/src/main/java/org/ffp/hbm1201machine/client/screen/CompressorScreen.java"
check MENU "$MENU" 'class CompressorMenu' 'class'
check MENU-SLOTS "$MENU" '17, 72|152, 72|52, 72|70, 72|122, 180' 'slots/player'
check MENU-BUTTON "$MENU" 'clickMenuButton' 'compression button'
check MENU-REG "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/ModMenus.java" 'CompressorMenu.*COMPRESSOR' 'menu type'
check SCREEN "$SCREEN" 'class CompressorScreen' 'class'
check SCREEN-SIZE "$SCREEN" 'imageHeight = 204' '204 px'
check SCREEN-TANKS "$SCREEN" 'IN_X = 17|OUT_X = 107|TANK_H = 52' 'tank gauges'
check SCREEN-SELECTOR "$SCREEN" 'compression\(\) \* 11' 'pressure selector'
check SCREEN-REG "$MAC/src/main/java/org/ffp/hbm1201machine/client/ClientSetupEvents.java" 'CompressorScreen::new' 'screen'
check_file GUI-TEX "$MAC/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_compressor.png"

# --- docs ---
check_file DIFF-COMP "$ROOT/分析/机器差异/machine_compressor.md"
check_file DIFF-COMPACT "$ROOT/分析/机器差异/machine_compressor_compact.md"
check_file FAMILY "$ROOT/分析/家族批次/压缩机家族.md"
check_file DESIGN "$ROOT/分析/84_流体压力系统架构与显示.md"

# --- logs ---
for log in pressure-core-compile.log pressure-core-publish.log pressure-machine-compile.log pressure-machine-publish.log pressure-nuclear-compile.log pressure-client-smoke.log; do
  p="$LOG/$log"; r=FAIL; [ -f "$p" ] && grep -q 'BUILD SUCCESSFUL' "$p" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" 'BUILD SUCCESSFUL' '-' "$r"
done
p="$LOG/pressure-server-smoke.log"; r=FAIL; [ -f "$p" ] && grep -q 'Done (' "$p" && r=PASS
row LOG-server-smoke "hbm_work/logs/n0/pressure-server-smoke.log" 'Done (startup)' '-' "$r"
missing=$(grep -aicE 'missing texture|unable to load model.*hbm1201(resource|machine)' "$LOG/pressure-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/pressure-client-smoke.log" 'resource_missing=0' "$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"
profile="$(cygpath -w "$MAC/run/devmonitor-profile.json")"
metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length,Object.values(d.eventHandlers||{}).filter(v=>v&&v.neverFired).length,(d.threadConfusion||[]).filter(v=>v&&v.suspicious).length].join(','))" "$profile" 2>/dev/null || echo '?,?,?,?')
row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" '0,0,0,0' "$metrics" "$([ "$metrics" = '0,0,0,0' ] && echo PASS || echo FAIL)"

{
 echo "# 87 压力系统与压缩机审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_pressure_compressor.sh\`；数据源 \`hbm_work/audit/pressure_compressor.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望 | 实际 | 结果 |'; echo '|---|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file expected actual result; do echo "| $id | \`$file\` | $expected | $actual | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$5=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$5=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
