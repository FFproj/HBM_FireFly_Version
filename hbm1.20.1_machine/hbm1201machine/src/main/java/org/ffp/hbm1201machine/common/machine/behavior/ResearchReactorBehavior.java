package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.ResearchReactorMenu;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * Small research reactor, ported from {@code TileEntityReactorResearch}.
 *
 * <ul>
 *   <li>twelve plate-fuel slots in a diamond; the flux graph matches the old
 *       {@code getNeighboringSlots} adjacency;</li>
 *   <li>five fuel functions (log/sqrt/negative-quadratic/linear/passive) with the old life
 *       times and reactivities; depleted plates turn into the matching waste plate;</li>
 *   <li>control rods move from 0 to 1 at 0.04/tick;</li>
 *   <li>sides must be submerged in water to cool; heat above 50,000 melts down.</li>
 * </ul>
 *
 * <p>Radiation release is not wired to the nuclear module yet; the meltdown is a plain
 * explosion plus block removal.
 */
public final class ResearchReactorBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_reactor_small";
    public static final int SLOT_COUNT = 12;
    public static final int MAX_HEAT = 50_000;
    public static final double SPEED = 0.04D;

    private enum Function { LOGARITHM, SQUARE_ROOT, NEGATIVE_QUADRATIC, LINEAR, PASSIVE }

    private record FuelConfig(int life, Function function, int reactivity, String waste) {}

    private static final Map<String, FuelConfig> FUELS = Map.of(
        "plate_fuel_u233", new FuelConfig(2_200_000, Function.SQUARE_ROOT, 50, "waste_plate_u233"),
        "plate_fuel_u235", new FuelConfig(2_200_000, Function.SQUARE_ROOT, 40, "waste_plate_u235"),
        "plate_fuel_mox", new FuelConfig(2_400_000, Function.LOGARITHM, 50, "waste_plate_mox"),
        "plate_fuel_pu239", new FuelConfig(2_000_000, Function.NEGATIVE_QUADRATIC, 50, "waste_plate_pu239"),
        "plate_fuel_sa326", new FuelConfig(2_000_000, Function.LINEAR, 80, "waste_plate_sa326"),
        "plate_fuel_ra226be", new FuelConfig(1_300_000, Function.PASSIVE, 30, "waste_plate_ra226be"),
        "plate_fuel_pu238be", new FuelConfig(1_000_000, Function.PASSIVE, 50, "waste_plate_pu238be"));

    private static final int[][] NEIGHBORS = {
        {1, 5}, {0, 6}, {3, 7}, {2, 4, 8}, {3, 9}, {0, 6, 10},
        {1, 5, 11}, {2, 8}, {3, 7, 9}, {4, 8}, {5, 11}, {6, 10}
    };

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return fuelConfig(stack) != null;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(0, SLOT_COUNT - 1)
        .extractAllSides(0, SLOT_COUNT - 1)
        .build();

    private final int[] slotFlux = new int[SLOT_COUNT];
    private final int[] slotLife = new int[SLOT_COUNT];
    private final String[] slotType = new String[SLOT_COUNT];

    private double level;
    private double targetLevel;
    private int heat;
    private int totalFlux;
    private byte water;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public double level() { return level; }
    public double targetLevel() { return targetLevel; }
    public int heat() { return heat; }
    public int totalFlux() { return totalFlux; }
    public int water() { return water; }

    public void setTarget(double target) {
        targetLevel = Math.max(0.0D, Math.min(1.0D, target));
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        rodControl();
        totalFlux = 0;
        if (this.level > 0.0D) reaction(level, be.getBlockPos());

        if (heat > 0) {
            water = countWater(level, be.getBlockPos());
            if (water > 0) {
                heat -= (int) (heat * 0.07F * water / 12.0F);
            } else {
                heat -= 1;
            }
            if (heat < 0) heat = 0;
        }

        if (heat > MAX_HEAT) {
            explode(level, be.getBlockPos());
            return;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void rodControl() {
        if (level < targetLevel) {
            level = Math.min(targetLevel, level + SPEED);
        } else if (level > targetLevel) {
            level = Math.max(targetLevel, level - SPEED);
        }
    }

    private void reaction(Level world, BlockPos pos) {
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            FuelConfig config = fuelConfig(stack);
            if (config == null) {
                slotFlux[i] = 0;
                slotType[i] = null;
                continue;
            }
            String id = itemId(stack);
            if (!id.equals(slotType[i])) {
                slotType[i] = id;
                // Life is persisted per slot; do not wipe an already-used plate that was moved in.
                if (slotLife[i] < 0) slotLife[i] = 0;
            }

            int incoming = slotFlux[i];
            int outFlux = react(config, slotLife[i], incoming);
            heat += outFlux * 2;
            slotFlux[i] = 0;
            totalFlux += outFlux;

            if (config.function == Function.PASSIVE) {
                slotLife[i] += config.reactivity;
            } else {
                slotLife[i] += incoming;
            }
            if (slotLife[i] > config.life) {
                inventory.setStackInSlot(i, wasteStack(config.waste));
                slotLife[i] = 0;
                slotType[i] = null;
                continue;
            }
            for (int neighbor : NEIGHBORS[i]) {
                slotFlux[neighbor] += (int) (outFlux * this.level);
            }
            dirty = true;
        }
    }

    private static int react(FuelConfig config, int life, int flux) {
        return switch (config.function) {
            case LOGARITHM -> (int) (Math.log10(flux + 1) * 0.5D * config.reactivity);
            case SQUARE_ROOT -> (int) (Math.sqrt(flux) * config.reactivity / 10.0D);
            case NEGATIVE_QUADRATIC -> (int) Math.max(
                (flux - (flux * flux / 10_000.0D)) / 100.0D * config.reactivity, 0);
            case LINEAR -> (int) (flux / 100.0D * config.reactivity);
            case PASSIVE -> config.reactivity;
        };
    }

    private byte countWater(Level world, BlockPos pos) {
        byte count = 0;
        for (int d = 0; d < 6; d++) {
            Direction dir = Direction.from3DDataValue(d);
            if (d < 2) {
                BlockPos check = pos.offset(0, 1 + dir.getStepY() * 2, 0);
                if (isWater(world, check)) count++;
            } else {
                for (int i = 0; i < 3; i++) {
                    BlockPos check = pos.offset(dir.getStepX(), i, dir.getStepZ());
                    if (isWater(world, check)) count++;
                }
            }
        }
        return count;
    }

    private static boolean isWater(Level world, BlockPos pos) {
        return world.getFluidState(pos).is(Fluids.WATER);
    }

    private void explode(Level world, BlockPos pos) {
        for (int i = 0; i < SLOT_COUNT; i++) inventory.setStackInSlot(i, ItemStack.EMPTY);
        world.removeBlock(pos, false);
        world.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
            18.0F, Level.ExplosionInteraction.BLOCK);
    }

    private static FuelConfig fuelConfig(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return FUELS.get(itemId(stack));
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    private static ItemStack wasteStack(String id) {
        var item = BuiltInRegistries.ITEM.get(
            new net.minecraft.resources.ResourceLocation("hbm1201resource", id));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    @Override
    public IItemHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new ResearchReactorMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Flux: §f" + totalFlux,
            "§7Heat: §f" + heat + " / " + MAX_HEAT,
            "§7Control: §f" + Math.round(level * 100.0D) + "%",
            "§7Water: §f" + water);
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(totalFlux > 0 ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putDouble("level", level);
        tag.putDouble("targetLevel", targetLevel);
        tag.putInt("heat", heat);
        tag.putIntArray("slotLife", slotLife);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        level = tag.getDouble("level");
        targetLevel = tag.getDouble("targetLevel");
        heat = tag.getInt("heat");
        int[] life = tag.getIntArray("slotLife");
        for (int i = 0; i < Math.min(life.length, slotLife.length); i++) slotLife[i] = life[i];
    }
}
