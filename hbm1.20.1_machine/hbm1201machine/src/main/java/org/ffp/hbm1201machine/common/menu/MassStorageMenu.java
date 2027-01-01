package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.MassStorageBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMassStorage}: three slots at (61,17/53/89), 176x221 panel. */
public class MassStorageMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = MassStorageBehavior.SLOT_COUNT;
    public static final int BUTTON_PROVIDE_ONE = 0;
    public static final int BUTTON_PROVIDE_STACK = 1;
    public static final int BUTTON_TOGGLE_OUTPUT = 2;

    private final MachineBlockEntity be;
    @Nullable
    private final MassStorageBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;

    public MassStorageMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public MassStorageMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.MASS_STORAGE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof MassStorageBehavior storage ? storage : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(MassStorageBehavior.SLOT_COUNT);
        addSlot(new SlotItemHandler(machineInventory, MassStorageBehavior.SLOT_INPUT, 61, 17));
        addSlot(new SlotItemHandler(machineInventory, MassStorageBehavior.SLOT_TYPE, 61, 53));
        addSlot(new OutputSlot(machineInventory, MassStorageBehavior.SLOT_OUTPUT, 61, 89));
        addPlayerInventory(inventory, 139, 197);
        this.data = new ContainerData() {
            @Override
            public int getCount() {
                return 5;
            }

            @Override
            public int get(int index) {
                long stock = behavior != null ? behavior.stockpile() : 0L;
                long capacity = behavior != null ? behavior.capacity() : 0L;
                return switch (index) {
                    case 0 -> longLow(stock);
                    case 1 -> longHigh(stock);
                    case 2 -> longLow(capacity);
                    case 3 -> longHigh(capacity);
                    case 4 -> behavior != null && behavior.outputOn() ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }
        };
        this.addDataSlots(this.data);
    }

    public long stockpile() {
        return longAt(this.data, 0);
    }

    public long capacity() {
        return longAt(this.data, 2);
    }

    public boolean outputOn() {
        return this.data.get(4) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) {
            return false;
        }
        switch (id) {
            case BUTTON_PROVIDE_ONE -> behavior.provide(1);
            case BUTTON_PROVIDE_STACK -> behavior.provide(64);
            case BUTTON_TOGGLE_OUTPUT -> behavior.toggleOutput();
            default -> {
                return false;
            }
        }
        be.setChanged();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(stack, 0, MACHINE_SLOTS, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    private static final class OutputSlot extends SlotItemHandler {
        private OutputSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
