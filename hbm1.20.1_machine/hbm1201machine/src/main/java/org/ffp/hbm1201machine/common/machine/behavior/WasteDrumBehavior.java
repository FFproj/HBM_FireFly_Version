package org.ffp.hbm1201machine.common.machine.behavior;

import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.rbmk.RbmkRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod;
import org.ffp.hbm1201machine.common.item.WasteItem;
import org.ffp.hbm1201machine.common.menu.WasteDrumMenu;
import org.jetbrains.annotations.NotNull;

/**
 * Waste drum, ported from old {@code TileEntityWasteDrum}: a 12-slot dry cask that only works
 * next to water. Water blocks around the drum speed up waste decay and cool stored RBMK fuel rods.
 *
 * <ul>
 *   <li>12 slots, stack limit 1;</li>
 *   <li>each adjacent water block gives one decay roll per tick at {@code 1/(3600/water)};</li>
 *   <li>RBMK rods diffuse heat at 0.025 and radiate hull heat into the 20°C drum;</li>
 *   <li>no energy, no tanks, no GUI bars.</li>
 * </ul>
 */
public final class WasteDrumBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_waste_drum";

    public static final int SLOT_COUNT = 12;
    public static final int WATER_DECAY_TICKS = 3_600;
    public static final double ROD_DIFFUSION = 0.025D;
    public static final double ROD_COLUMN_HEAT = 20.0D;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return true;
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

    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        int water = waterAround(level, be.getBlockPos());
        if (water <= 0) return;

        int chance = Math.max(1, WATER_DECAY_TICKS / water);
        RbmkRules rules = RbmkRules.get(level);
        boolean changed = false;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof ItemRbmkFuelRod) {
                ItemRbmkFuelRod.updateHeat(stack, ROD_DIFFUSION);
                ItemRbmkFuelRod.provideHeat(stack, ROD_COLUMN_HEAT, rules);
                changed = true;
            } else if (level.random.nextInt(chance) == 0 && decay(slot)) {
                changed = true;
            }
        }
        if (changed) be.setChanged();
    }

    /** One decay roll for a slot; exposed for commands/selftests. */
    public boolean decayNow(Level level, int slot) {
        return decay(slot);
    }

    private boolean decay(int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        if (!(stack.getItem() instanceof WasteItem waste) || waste.depleted()) return false;
        ItemStack depleted = depletedOf(waste);
        if (depleted.isEmpty()) return false;
        depleted.setTag(stack.getTag() == null ? new CompoundTag() : stack.getTag().copy());
        inventory.setStackInSlot(slot, depleted);
        return true;
    }

    private static ItemStack depletedOf(WasteItem waste) {
        boolean tiny = waste.tiny();
        return switch (waste.family()) {
            case LONG -> new ItemStack((tiny ? ModItems.NUCLEAR_WASTE_LONG_DEPLETED_TINY
                : ModItems.NUCLEAR_WASTE_LONG_DEPLETED).get());
            case SHORT -> new ItemStack((tiny ? ModItems.NUCLEAR_WASTE_SHORT_DEPLETED_TINY
                : ModItems.NUCLEAR_WASTE_SHORT_DEPLETED).get());
        };
    }

    private static int waterAround(Level level, BlockPos pos) {
        int water = 0;
        for (Direction side : Direction.values()) {
            if (level.getBlockState(pos.relative(side)).is(Blocks.WATER)) water++;
        }
        return water;
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory,
                                            MachineHost be) {
        return new WasteDrumMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
    }
}
