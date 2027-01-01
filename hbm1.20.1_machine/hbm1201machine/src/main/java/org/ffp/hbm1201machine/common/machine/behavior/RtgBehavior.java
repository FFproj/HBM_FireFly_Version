package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.RtgPelletItem;
import org.ffp.hbm1201machine.common.menu.RtgMenu;
import org.jetbrains.annotations.NotNull;

/**
 * Radioisotope thermoelectric generator, ported from old {@code TileEntityMachineRTG}
 * (block id {@code machine_rtg_grey}).
 *
 * <ul>
 *   <li>15 slots, all six faces can insert but none can extract (old {@code canExtractItem}
 *       returned false); the player can still take pellets out through the GUI;</li>
 *   <li>heat = sum of the loaded pellets' heat, capped at 200 (old {@code heatMax} without the
 *       decay config);</li>
 *   <li>each heat generates 5 FE/t into a 100k FE buffer (old {@code power += heat * 5});</li>
 *   <li>old RTG pellets decay into depleted pellets; this port's pellets do not decay yet, so the
 *       heat stays constant (see {@code RtgPelletItem}).</li>
 * </ul>
 */
public final class RtgBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_rtg_grey";

    public static final int SLOT_COUNT = 15;
    public static final int MAX_HEAT = 200;
    public static final int FE_PER_HEAT = 5;
    public static final long MAX_POWER = 100_000L;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            // Old isItemValidForSlot returned true for everything; only RTG pellets add heat.
            return true;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(0, SLOT_COUNT - 1)
        .build();

    private int heat;
    private long power;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int heat() {
        return heat;
    }

    public long power() {
        return power;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        int newHeat = 0;
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && stack.getItem() instanceof RtgPelletItem pellet) {
                newHeat += pellet.heat();
            }
        }
        newHeat = Math.min(MAX_HEAT, newHeat);
        if (newHeat != heat) {
            heat = newHeat;
            be.setChanged();
        }

        if (heat > 0) be.addEnergyLong((long) heat * FE_PER_HEAT);
        long stored = be.getEnergyStoredLong();
        if (stored != power) {
            power = stored;
            be.setChanged();
        }
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(net.minecraft.core.Direction side) {
        return sided.forSide(side);
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new RtgMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("heat", heat);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        heat = tag.getInt("heat");
        power = be.getEnergyStoredLong();
    }
}
