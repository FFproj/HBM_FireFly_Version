package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.satellite.ISatChip;
import com.fireflytech.core.common.satellite.SatelliteManager;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.SatLinkerMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityMachineSatLinker}:
 * <ul>
 *   <li>slot 0 chip frequency is continuously copied to slot 1;</li>
 *   <li>slot 2 chip gets a random unused frequency in {@code [0, 100000)} every tick;</li>
 *   <li>automation cannot insert; extraction is top=0, bottom=1, four sides=2.</li>
 * </ul>
 */
public final class SatLinkerBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_satlinker";
    public static final int SLOT_COUNT = 3;
    public static final int FREQ_BOUND = 100_000;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .extract(Direction.UP, 0)
        .extract(Direction.DOWN, 1)
        .extract(Direction.NORTH, 2)
        .extract(Direction.SOUTH, 2)
        .extract(Direction.WEST, 2)
        .extract(Direction.EAST, 2)
        .build();

    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    @Override
    public void serverTick(MachineHost be) {
        if (!(be.getLevel() instanceof ServerLevel level)) {
            return;
        }
        boolean changed = false;

        ItemStack source = inventory.getStackInSlot(0);
        ItemStack target = inventory.getStackInSlot(1);
        if (!source.isEmpty() && !target.isEmpty()
            && source.getItem() instanceof ISatChip && target.getItem() instanceof ISatChip) {
            int freq = ISatChip.getFreqS(source);
            if (ISatChip.getFreqS(target) != freq) {
                ISatChip.setFreqS(target, freq);
                changed = true;
            }
        }

        ItemStack randomSlot = inventory.getStackInSlot(2);
        if (!randomSlot.isEmpty() && randomSlot.getItem() instanceof ISatChip) {
            int freq = level.getRandom().nextInt(FREQ_BOUND);
            if (!SatelliteManager.isFreqTaken(level, freq)
                && ISatChip.getFreqS(randomSlot) != freq) {
                ISatChip.setFreqS(randomSlot, freq);
                changed = true;
            }
        }

        if (changed || dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new SatLinkerMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
    }

    /** True when the stack can act as a satellite chip (used by the menu slot validator). */
    public static boolean isChip(@NotNull ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ISatChip;
    }
}
