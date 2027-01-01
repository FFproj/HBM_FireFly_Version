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
import org.ffp.hbm1201machine.common.machine.behavior.CrateBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Shared menu for the four storage crates. Layouts follow the old containers:
 * iron 4x9 (176x186), steel 6x9 (176x222), tungsten 3x9 (176x168), desh 8x13 (248x256).
 */
public class CrateMenu extends BaseMenu {

    private final MachineBlockEntity be;
    @Nullable
    private final CrateBehavior behavior;
    private final CrateBehavior.Kind kind;
    private final IItemHandler machineInventory;

    public CrateMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public CrateMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        this(windowId, inventory, be, kindOf(be));
    }

    private CrateMenu(int windowId, Inventory inventory, MachineBlockEntity be,
                      CrateBehavior.Kind kind) {
        super(ModMenus.CRATE.get(), windowId);
        this.be = be;
        this.kind = kind;
        this.behavior = be.behavior() instanceof CrateBehavior crate ? crate : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(kind.slots());

        int rows = kind.slots() / kind.columns();
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < kind.columns(); col++) {
                addSlot(new SlotItemHandler(machineInventory, col + row * kind.columns(),
                    8 + col * 18, 18 + row * 18));
            }
        }
        switch (kind) {
            case IRON -> addPlayerInventory(inventory, 104);
            case STEEL -> addPlayerInventory(inventory, 140);
            case TUNGSTEN -> addPlayerInventory(inventory, 86);
            case DESH -> addPlayerInventoryAt(inventory, 44, 174);
        }
    }

    private static CrateBehavior.Kind kindOf(MachineBlockEntity be) {
        return be.behavior() instanceof CrateBehavior crate ? crate.kind() : CrateBehavior.Kind.IRON;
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
        if (index < kind.slots()) {
            moved = moveItemStackTo(stack, kind.slots(), slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, kind.slots(), false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public CrateBehavior.Kind kind() { return kind; }
}
