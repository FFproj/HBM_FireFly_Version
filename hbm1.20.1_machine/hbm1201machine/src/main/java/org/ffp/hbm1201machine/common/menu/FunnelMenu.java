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
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.FunnelBehavior;
import org.jetbrains.annotations.Nullable;

/** Combinator funnel menu (old {@code ContainerFunnel}: 9 input + 9 output, 176x168 GUI). */
public class FunnelMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = FunnelBehavior.SLOT_COUNT;
    public static final int BUTTON_TOGGLE_MODE = 0;

    private final MachineBlockEntity be;
    @Nullable
    private final FunnelBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle mode;

    public FunnelMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FunnelMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.FUNNEL.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof FunnelBehavior funnel ? funnel : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(FunnelBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.mode = builder.intValue(() -> behavior == null ? 0 : behavior.mode());
        this.data = builder.build();
        addDataSlots(data);

        for (int i = 0; i < FunnelBehavior.INPUT_SLOTS; i++) {
            addSlot(new SlotItemHandler(machineInventory, FunnelBehavior.INPUT_START + i,
                8 + 18 * i, 18));
        }
        for (int i = 0; i < FunnelBehavior.INPUT_SLOTS; i++) {
            addSlot(new OutputSlot(machineInventory, FunnelBehavior.OUTPUT_START + i,
                8 + 18 * i, 54));
        }
        addPlayerInventory(inventory, 86);
    }

    public int mode() {
        return data.get(mode.index());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_TOGGLE_MODE || behavior == null) return false;
        behavior.cycleMode();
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
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, FunnelBehavior.INPUT_START,
                FunnelBehavior.INPUT_START + FunnelBehavior.INPUT_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Old {@code SlotCraftingOutput}: compaction output cannot be placed by hand. */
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
