package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.fireflytech.core.api.heat.IHeatSource;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import org.ffp.hbm1201machine.common.menu.HeaterElectricMenu;

/**
 * Electric heater, ported from the old {@code TileEntityHeaterElectric}:
 * <ul>
 *   <li>setting 0..10, cycled like the old screwdriver toggle;</li>
 *   <li>consumption {@code setting^1.4 * 200} HE/t (mapped 1:1 to FE/t);</li>
 *   <li>heat generation {@code setting * 100} TU/t;</li>
 *   <li>heat decays by 0.1% per tick and is pulled from an adjacent {@link IHeatSource} below
 *       (85% transfer), exactly like {@code tryPullHeat()};</li>
 *   <li>capacity {@code 20 * max consumption} = 100,460 FE (old {@code getMaxPower()} at
 *       setting 10).</li>
 * </ul>
 * The heater itself is an {@link IHeatSource}; consumers (boilers/furnaces) pull from it later.
 */
public final class HeaterElectricBehavior implements MachineBehavior, IHeatSource {

    public static final String MACHINE = "heater_electric";
    public static final int MAX_SETTING = 10;
    /** Old values 1:1 (HE -> FE). */
    public static final long CAPACITY = 100_460L;
    public static final long TRANSFER = 10_000L;
    /** Heat is pulled from the block below at this fraction (old tryPullHeat). */
    private static final double PULL_FRACTION = 0.85D;
    /** Heat decay per tick (old {@code heatEnergy *= 0.999}). */
    private static final double HEAT_DECAY = 0.999D;

    private int heatEnergy;
    private int setting;
    private boolean on;

    /** Old {@code getConsumption()}: {@code setting^1.4 * 200} FE/t. */
    public long consumption() {
        return setting <= 0 ? 0L : (long) (Math.pow(setting, 1.4D) * 200.0D);
    }

    /** Old {@code getHeatGen()}: {@code setting * 100} TU/t. */
    public int heatGen() {
        return setting * 100;
    }

    public int getSetting() {
        return setting;
    }

    public void cycleSetting() {
        setting = (setting + 1) % (MAX_SETTING + 1);
    }

    /** GUI right-click path (old screwdriver could also step back). */
    public void cycleSettingBack() {
        setting = (setting + MAX_SETTING) % (MAX_SETTING + 1);
    }

    public boolean isOn() {
        return on;
    }

    @Override
    public int getHeatStored() {
        return heatEnergy;
    }

    @Override
    public void useUpHeat(int heat) {
        heatEnergy = Math.max(0, heatEnergy - heat);
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        // Same order as the old updateEntity: decay, pull from below, then consume FE for heat.
        heatEnergy = (int) (heatEnergy * HEAT_DECAY);
        pullHeat(level, be.getBlockPos());

        on = false;
        long consumption = consumption();
        if (setting > 0 && consumption > 0 && be.getEnergyStoredLong() >= consumption) {
            be.extractEnergyLong(consumption);
            long next = (long) heatEnergy + heatGen();
            heatEnergy = (int) Math.min(Integer.MAX_VALUE, next);
            on = true;
        }
        be.setChanged(); // heat decays every tick, so the saved state changes
    }

    private void pullHeat(Level level, BlockPos pos) {
        BlockPos below = pos.below();
        if (!level.isLoaded(below)) return;
        BlockEntity neighbour = level.getBlockEntity(below);
        if (neighbour instanceof IHeatSource source) {
            int stored = source.getHeatStored();
            int moved = (int) (stored * PULL_FRACTION);
            if (moved > 0) {
                source.useUpHeat(moved);
                long next = (long) heatEnergy + moved;
                heatEnergy = (int) Math.min(Integer.MAX_VALUE, next);
            }
        }
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new HeaterElectricMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.putInt("heat", heatEnergy);
        tag.putInt("setting", setting);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        heatEnergy = Math.max(0, tag.getInt("heat"));
        setting = Math.max(0, Math.min(MAX_SETTING, tag.getInt("setting")));
    }

    /** Stage-1 tool entry point: screwdriver steps the setting, sneak + screwdriver steps back. */
    @Override
    public boolean onToolUse(MachineHost be, Player player,
                             net.minecraft.world.InteractionHand hand,
                             com.fireflytech.core.api.machine.MachineToolType tool,
                             net.minecraft.core.Direction side) {
        if (be.getLevel() == null || be.getLevel().isClientSide) return false;
        if (tool != com.fireflytech.core.api.machine.MachineToolType.SCREWDRIVER) return false;
        if (player.isShiftKeyDown()) {
            cycleSettingBack();
        } else {
            cycleSetting();
        }
        be.setChanged();
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
            "message.hbm1201machine.heater.setting", setting), true);
        return true;
    }
}
