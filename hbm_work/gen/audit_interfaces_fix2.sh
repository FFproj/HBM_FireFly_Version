#!/usr/bin/env bash
# Interface round 2 audit: sided fluid + prototype item capabilities.
# Run from project root: bash hbm_work/gen/audit_interfaces_fix2.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
BEH="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior"
BE="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/blockentity"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/interfaces_fix2.tsv"; REPORT="$ROOT/分析/75_机器接口整改二期审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

# --- core: sided fluid ---
check FLUID-SIDED-CLASS "$CORE/api/fluid/SidedFluidHandler.java" 'class SidedFluidHandler' PASS
check FLUID-FOR-SIDE "$CORE/api/fluid/SidedFluidHandler.java" 'forSide' PASS
check FLUID-BUILDER-FILL "$CORE/api/fluid/SidedFluidHandler.java" 'fillAllSides' PASS
check FLUID-BUILDER-DRAIN "$CORE/api/fluid/SidedFluidHandler.java" 'drainAllSides' PASS
check BEHAVIOR-FLUID-HOOK "$CORE/api/machine/MachineBehavior.java" 'fluidHandler\(@Nullable Direction side\)' PASS
check FLUID-PROVIDER-SIDED "$CORE/common/capability/FluidStorageProvider.java" 'Function<Direction, IFluidHandler>' PASS
check FLUID-PROVIDER-WIRING "$CORE/common/machine/AbstractMachineBlockEntity.java" 'behavior::fluidHandler' PASS

# --- internal energy consumption (CONSUMER maxExtract = 0) ---
check ENERGY-CONSUME "$CORE/api/energy/EnergyStorage64.java" 'consumeEnergyInternal' PASS
check HOST-CONSUME "$CORE/common/machine/AbstractMachineBlockEntity.java" 'consumeEnergyInternal' PASS
check HOST-DOC "$CORE/api/machine/MachineHost.java" 'bypasses the external' PASS
check ARC-FE "$BEH/ArcFurnaceBehavior.java" 'extractEnergyLong\(energyPerTick\)' PASS

# --- machine behaviours ---
check PUMP-FLUID-SIDED "$BEH/PumpElectricBehavior.java" 'fluidHandler\(Direction side\)' PASS
check PUMP-DRAIN-ONLY "$BEH/PumpElectricBehavior.java" 'drainAllSides' PASS
check TANK-FLUID-SIDED "$BEH/FluidTankBehavior.java" 'fluidHandler\(Direction side\)' PASS
check TANK-FILL "$BEH/FluidTankBehavior.java" 'fillAllSides' PASS
check TANK-DRAIN "$BEH/FluidTankBehavior.java" 'drainAllSides' PASS

# --- old ISidedInventory semantics: slot rules are side-agnostic -----------------------------
check IRON-INSERT "$BEH/FurnaceIronBehavior.java" 'insertAllSides\(INPUT, FUEL_A, FUEL_B\)' PASS
check IRON-OUTPUT "$BEH/FurnaceIronBehavior.java" 'extractAllSides\(OUTPUT\)' PASS
check STEEL-INSERT "$BEH/FurnaceSteelBehavior.java" 'insertAllSides\(0, 1, 2\)' PASS
check STEEL-OUTPUT "$BEH/FurnaceSteelBehavior.java" 'extractAllSides\(3, 4, 5\)' PASS
check FIREBOX-ALLSIDES "$BEH/HeaterFireboxBehavior.java" 'insertAllSides\(0, 1\)' PASS
check WOOD-FUEL "$BEH/WoodBurnerBehavior.java" 'insertAllSides\(FUEL\)' PASS
check WOOD-ASH "$BEH/WoodBurnerBehavior.java" 'extractAllSides\(ASH_OUT\)' PASS
check ARC-INPUTS "$BEH/ArcFurnaceBehavior.java" 'insertRange\(side, INPUT_START' PASS
check ARC-OUTPUT "$BEH/ArcFurnaceBehavior.java" 'extractRange\(side, OUTPUT_START' PASS

# Old dummy cells carried inventory proxies: item capability on every shell cell.
check PART-ITEM-ALL "$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/capability/PartCapabilityProvider.java" 'ForgeCapabilities.ITEM_HANDLER' PASS
check PART-ITEM-DELEGATE "$CORE/common/blockentity/MachinePartBlockEntity.java" 'ForgeCapabilities.ITEM_HANDLER' PASS

# Old port cells (block getAllPorts is authoritative).
check WOOD-PORT-2 "$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachinePorts.java" 'machine_wood_burner.*BlockPos\(1, 0, -1\)' PASS
check ARC-PORT-6 "$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachinePorts.java" 'machine_arc_furnace.*BlockPos\(2, 0, 1\)' PASS
check ARC-PORT-DIR "$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachinePortDirections.java" 'machine_arc_furnace' PASS
check WOOD-PORT-DIR "$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachinePortDirections.java" 'machine_wood_burner' PASS

# --- prototypes: item capabilities ---
for f in GeneratorBlockEntity CrusherBlockEntity ElectricFurnaceBlockEntity; do
  check "$f-SIDED" "$BE/$f.java" 'SidedItemHandler' PASS
  check "$f-PROVIDER" "$BE/$f.java" 'ItemHandlerProvider' PASS
  check "$f-CAP" "$BE/$f.java" 'getCapability' PASS
  check "$f-INVALIDATE" "$BE/$f.java" 'itemProvider.invalidate' PASS
done
check GENERATOR-INSERT "$BE/GeneratorBlockEntity.java" 'insertAllSides\(FUEL_SLOT\)' PASS
check CRUSHER-INPUT "$BE/CrusherBlockEntity.java" 'insert\(Direction.UP, INPUT\)' PASS
check CRUSHER-OUTPUT "$BE/CrusherBlockEntity.java" 'extract\(Direction.DOWN, OUTPUT\)' PASS
check FURNACE-INPUT "$BE/ElectricFurnaceBlockEntity.java" 'insert\(Direction.UP, INPUT\)' PASS
check FURNACE-OUTPUT "$BE/ElectricFurnaceBlockEntity.java" 'extract\(Direction.DOWN, OUTPUT\)' PASS
check CRUSHER-NO-DROP "$BE/CrusherBlockEntity.java" 'Containers.dropItemStack' EXPECT_ABSENT
check FURNACE-NO-DROP "$BE/ElectricFurnaceBlockEntity.java" 'Containers.dropItemStack' EXPECT_ABSENT

# --- prototype blocks: inventory drops on break ---
BLK="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/block"
check GENERATOR-DROP "$BLK/GeneratorBlock.java" 'ItemDrops.dropAll' PASS
check CRUSHER-DROP "$BLK/CrusherBlock.java" 'ItemDrops.dropAll' PASS
check FURNACE-DROP "$BLK/ElectricFurnaceBlock.java" 'ItemDrops.dropAll' PASS
check DROP-UTIL "$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/util/ItemDrops.java" 'class ItemDrops' PASS

# --- build / smoke evidence ---
for log in interface2-core-compile.log interface2-core-publish.log interface2-machine-compile.log interface2-machine-publish.log interface2-nuclear-compile.log interface2-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/interface2-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/interface2-server-smoke.log" "Done (startup)" "$sr"
missing=$(grep -aicE 'missing texture|unable to load model.*hbm1201resource' "$LOG/interface2-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/interface2-client-smoke.log" "resource_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 75 机器接口整改二期审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_interfaces_fix2.sh\`；数据源 \`hbm_work/audit/interfaces_fix2.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
