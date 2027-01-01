package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.SoyuzCapsuleBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerSoyuzCapsule}: 18 cargo slots (6x3) + module slot, 176x168. */
public class SoyuzCapsuleMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = 19;

    private final MachineBlockEntity be;
    @Nullable
    private final SoyuzCapsuleBehavior behavior;
    private final IItemHandler machineInventory;

    public SoyuzCapsuleMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public SoyuzCapsuleMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.SOYUZ_CAPSULE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof SoyuzCapsuleBehavior capsule ? capsule : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(SoyuzCapsuleBehavior.SLOT_COUNT);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 6; col++) {
                addSlot(new SlotItemHandler(machineInventory, col + row * 6,
                    44 + col * 18, 17 + row * 18));
            }
        }
        addSlot(new SlotItemHandler(machineInventory, 18, 8, 35));
        addPlayerInventory(inventory);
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
}
