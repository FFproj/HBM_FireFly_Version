package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.KeyPinItem;
import org.ffp.hbm1201machine.common.machine.behavior.KeyForgeBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineKeyForge}: three key slots at (44/80/116,36), player 104/162. */
public class KeyForgeMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = KeyForgeBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final KeyForgeBehavior behavior;
    private final IItemHandler machineInventory;

    public KeyForgeMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public KeyForgeMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.KEY_FORGE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof KeyForgeBehavior forge ? forge : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        for (int i = 0; i < MACHINE_SLOTS; i++) {
            addSlot(new SlotItemHandler(machineInventory, i, 44 + i * 36, 36) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof KeyPinItem;
                }
            });
        }
        addPlayerInventory(inventory, 104, 162);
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
            moved = moveItemStackTo(stack, 0, MACHINE_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
