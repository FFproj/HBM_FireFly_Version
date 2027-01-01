package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.ReactorControlMenu;
import org.ffp.hbm1201machine.common.item.ReactorSensorItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Reactor controller, ported from {@code TileEntityReactorControl}.
 *
 * <p>One sensor slot. The sensor item stores a research-reactor position; every tick the
 * controller reads that reactor's heat/level/flux and applies a rod target from the configured
 * function and heat/level bounds (old LINEAR / QUAD / LOG curves).
 */
public final class ReactorControlBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_controller";
    public static final int SENSOR_SLOT = 0;
    public static final int SLOT_COUNT = 1;

    public enum RodFunction { LINEAR, QUAD, LOG }

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getItem() instanceof ReactorSensorItem;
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
        .insertAllSides(SENSOR_SLOT)
        .extractAllSides(SENSOR_SLOT)
        .build();

    private RodFunction function = RodFunction.LINEAR;
    private double levelLower;
    private double levelUpper = 100.0D;
    private double heatLower;
    private double heatUpper;
    private boolean linked;
    private int heat;
    private int flux;
    private double level;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public RodFunction function() { return function; }
    public double levelLower() { return levelLower; }
    public double levelUpper() { return levelUpper; }
    public double heatLower() { return heatLower; }
    public double heatUpper() { return heatUpper; }
    public boolean linked() { return linked; }
    public int heat() { return heat; }
    public int flux() { return flux; }
    public double level() { return level; }

    public void setFunction(int ordinal) {
        RodFunction[] values = RodFunction.values();
        function = values[Math.max(0, Math.min(values.length - 1, ordinal))];
        dirty = true;
    }

    public void setParams(double levelUpper, double levelLower, double heatUpper, double heatLower) {
        this.levelUpper = clamp(levelUpper, 0.0D, 100.0D);
        this.levelLower = clamp(levelLower, 0.0D, 100.0D);
        this.heatUpper = clamp(heatUpper, 0.0D, 50_000.0D);
        this.heatLower = clamp(heatLower, 0.0D, 50_000.0D);
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level world = be.getLevel();
        if (world == null || world.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        linked = establishLink(world);
        if (!linked) return;

        double target = targetLevel(function, heat);
        double level = clamp(target * 0.01D, 0.0D, 1.0D);
        ResearchReactorBehavior reactor = linkedReactor(world);
        if (reactor != null && Math.abs(level - this.level) > 1.0E-4D) {
            reactor.setTarget(level);
        }
    }

    private boolean establishLink(Level world) {
        ResearchReactorBehavior reactor = linkedReactor(world);
        if (reactor == null) return false;
        heat = reactor.heat();
        flux = reactor.totalFlux();
        level = reactor.level();
        return true;
    }

    @Nullable
    private ResearchReactorBehavior linkedReactor(Level world) {
        ItemStack sensor = inventory.getStackInSlot(SENSOR_SLOT);
        if (sensor.isEmpty() || !sensor.hasTag() || !sensor.getTag().contains("x")) return null;
        CompoundTag tag = sensor.getTag();
        BlockPos pos = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        if (!world.isLoaded(pos)) return null;
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof MachineBlockEntity machine
                && machine.behavior() instanceof ResearchReactorBehavior reactor) {
            return reactor;
        }
        return null;
    }

    public double targetLevel(RodFunction mode, int heat) {
        return targetLevel(mode, (double) heat, levelUpper, levelLower, heatUpper, heatLower);
    }

    /** Stateless curve value, shared with the client-side GUI preview. */
    public static double targetLevel(RodFunction mode, double heat, double levelUpper,
                                     double levelLower, double heatUpper, double heatLower) {
        return switch (mode) {
            case LINEAR -> (heat - heatLower) * ratio(levelUpper - levelLower, heatUpper - heatLower)
                + levelLower;
            case LOG -> Math.pow(ratio(heat - heatUpper, heatLower - heatUpper), 2.0D)
                * (levelLower - levelUpper) + levelUpper;
            case QUAD -> Math.pow(ratio(heat - heatLower, heatUpper - heatLower), 2.0D)
                * (levelUpper - levelLower) + levelLower;
        };
    }

    private static double ratio(double numerator, double denominator) {
        if (denominator == 0.0D) return 0.0D;
        return numerator / denominator;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public IItemHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(net.minecraft.core.Direction side) { return sided.forSide(side); }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new ReactorControlMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Linked: §f" + linked,
            "§7Heat: §f" + heat,
            "§7Level: §f" + Math.round(level * 100.0D) + "%");
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(linked ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("function", function.ordinal());
        tag.putDouble("levelLower", levelLower);
        tag.putDouble("levelUpper", levelUpper);
        tag.putDouble("heatLower", heatLower);
        tag.putDouble("heatUpper", heatUpper);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        function = RodFunction.values()[Math.max(0, Math.min(2, tag.getInt("function")))];
        levelLower = tag.getDouble("levelLower");
        levelUpper = tag.contains("levelUpper") ? tag.getDouble("levelUpper") : 100.0D;
        heatLower = tag.getDouble("heatLower");
        heatUpper = tag.getDouble("heatUpper");
    }
}
