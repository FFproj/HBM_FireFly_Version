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
import org.ffp.hbm1201machine.common.machine.behavior.BreederBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineReactorBreeding} (176x166): rod in (35,35), rod out (125,35). */
public class BreederMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = BreederBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final BreederBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle flux;
    private final MenuDataBuilder.Handle progress;

    public BreederMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public BreederMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.BREEDER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof BreederBehavior breeder ? breeder : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.flux = builder.intValue(() -> behavior == null ? 0 : behavior.flux());
        this.progress = builder.intValue(
            () -> behavior == null ? 0 : behavior.progressPercent());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, BreederBehavior.INPUT, 35, 35));
        addSlot(new OutputSlot(machineInventory, BreederBehavior.OUTPUT, 125, 35));
        addPlayerInventory(inventory, 84, 142);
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
            moved = moveItemStackTo(stack, 0, 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int flux() { return data.get(flux.index()); }
    public int progress() { return data.get(progress.index()); }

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
