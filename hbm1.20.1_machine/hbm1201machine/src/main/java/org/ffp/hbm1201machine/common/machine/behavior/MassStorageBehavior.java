package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import org.ffp.hbm1201machine.common.block.MassStorageBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.MassStorageMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityMassStorage}: a single-item stockpile.
 *
 * <ul>
 *   <li>slot 0 = input buffer (consumed into the counter while the type matches);</li>
 *   <li>slot 1 = type sample (also the "provide" source);</li>
 *   <li>slot 2 = output slot (filled while {@code output} is on);</li>
 *   <li>capacity comes from the block variant (wood 100 / iron 10k / steel 1M / desh 100k);</li>
 *   <li>redstone output = stockpile * 15 / capacity.</li>
 * </ul>
 */
public final class MassStorageBehavior implements MachineBehavior {

    public static final String MACHINE = "mass_storage";
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_TYPE = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_COUNT = 3;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == SLOT_INPUT) {
                return canInsert(stack);
            }
            if (slot == SLOT_OUTPUT) {
                return false;
            }
            return true;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(SLOT_INPUT)
        .extractAllSides(SLOT_OUTPUT)
        .build();

    private int stock;
    private int capacity = 10_000;
    private boolean output;
    private int redstone;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int stockpile() {
        return stock;
    }

    public int capacity() {
        return capacity;
    }

    public boolean outputOn() {
        return output;
    }

    public void toggleOutput() {
        output = !output;
        dirty = true;
    }

    @Nullable
    public ItemStack type() {
        ItemStack sample = inventory.getStackInSlot(SLOT_TYPE);
        return sample.isEmpty() ? null : sample.copy();
    }

    public boolean canInsert(ItemStack stack) {
        ItemStack sample = type();
        return sample != null && stock < capacity && !stack.isEmpty()
            && ItemStack.isSameItemSameTags(stack, sample);
    }

    /** Moves up to {@code amount} items from the stockpile into the output slot. */
    public void provide(int amount) {
        ItemStack sample = type();
        if (sample == null || stock <= 0 || amount <= 0) {
            return;
        }
        ItemStack out = inventory.getStackInSlot(SLOT_OUTPUT);
        if (out.isEmpty()) {
            int move = Math.min(Math.min(amount, stock), sample.getMaxStackSize());
            ItemStack copy = sample.copy();
            copy.setCount(move);
            inventory.setStackInSlot(SLOT_OUTPUT, copy);
            stock -= move;
            dirty = true;
        } else if (ItemStack.isSameItemSameTags(out, sample)) {
            int space = out.getMaxStackSize() - out.getCount();
            int move = Math.min(Math.min(amount, stock), space);
            if (move > 0) {
                out.grow(move);
                inventory.setStackInSlot(SLOT_OUTPUT, out);
                stock -= move;
                dirty = true;
            }
        }
    }

    @Override
    public void serverTick(MachineHost be) {
        if (!(be.getLevel() instanceof ServerLevel level)) {
            return;
        }
        capacity = capacityOf(level.getBlockState(be.getBlockPos()));
        boolean changed = false;

        ItemStack input = inventory.getStackInSlot(SLOT_INPUT);
        if (!input.isEmpty() && canInsert(input)) {
            int move = Math.min(capacity - stock, input.getCount());
            if (move > 0) {
                stock += move;
                input.shrink(move);
                if (input.isEmpty()) {
                    inventory.setStackInSlot(SLOT_INPUT, ItemStack.EMPTY);
                }
                changed = true;
            }
        }

        if (output) {
            ItemStack sample = type();
            ItemStack out = inventory.getStackInSlot(SLOT_OUTPUT);
            if (sample != null && stock > 0
                && (out.isEmpty() || ItemStack.isSameItemSameTags(out, sample))) {
                int amount = Math.min(stock, sample.getMaxStackSize());
                if (out.isEmpty()) {
                    ItemStack copy = sample.copy();
                    copy.setCount(amount);
                    inventory.setStackInSlot(SLOT_OUTPUT, copy);
                    stock -= amount;
                    changed = true;
                } else {
                    int move = Math.min(amount, out.getMaxStackSize() - out.getCount());
                    if (move > 0) {
                        out.grow(move);
                        inventory.setStackInSlot(SLOT_OUTPUT, out);
                        stock -= move;
                        changed = true;
                    }
                }
            }
        }

        int signal = capacity <= 0 ? 0 : (int) ((long) stock * 15 / capacity);
        if (signal != redstone) {
            redstone = signal;
            level.updateNeighborsAt(be.getBlockPos(), level.getBlockState(be.getBlockPos()).getBlock());
            changed = true;
        }
        if (changed || dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    @Override
    public int analogOutputSignal(MachineHost be) {
        return redstone;
    }

    private static int capacityOf(BlockState state) {
        if (state.getBlock() instanceof MassStorageBlock
            && state.hasProperty(MassStorageBlock.VARIANT)) {
            return state.getValue(MassStorageBlock.VARIANT).capacity();
        }
        return 10_000;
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
        return new MassStorageMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("stock", stock);
        tag.putBoolean("output", output);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        stock = Math.max(0, tag.getInt("stock"));
        output = tag.getBoolean("output");
    }
}
