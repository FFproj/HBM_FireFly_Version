package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Old {@code gui_injector.png}: two tanks, identifier/container slots on each side. */
public class DfcInjectorMenu extends BaseMenu {

    private final DfcPartBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle first;
    private final MenuDataBuilder.Handle second;

    public DfcInjectorMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (DfcPartBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public DfcInjectorMenu(int windowId, Inventory inventory, @Nullable DfcPartBlockEntity be) {
        super(ModMenus.DFC_INJECTOR.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.first = builder.tank(() -> be == null ? null : be.firstTank().getFluidStack(),
            () -> be == null ? 0 : be.firstTank().getCapacity());
        this.second = builder.tank(() -> be == null ? null : be.secondTank().getFluidStack(),
            () -> be == null ? 0 : be.secondTank().getCapacity());
        this.data = builder.build();
        addDataSlots(data);
        if (be != null) {
            addSlot(new SlotItemHandler(be.inventory(), 0, 26, 17));
            addSlot(new SlotItemHandler(be.inventory(), 1, 26, 53));
            addSlot(new SlotItemHandler(be.inventory(), 2, 134, 17));
            addSlot(new SlotItemHandler(be.inventory(), 3, 134, 53));
        }
        addPlayerInventory(inventory, 84, 142);
    }

    @Override
    public boolean stillValid(Player player) {
        if (be == null || be.getLevel() == null) return false;
        return player.distanceToSqr(be.getBlockPos().getX() + 0.5D,
            be.getBlockPos().getY() + 0.5D, be.getBlockPos().getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < 4) {
            moved = moveItemStackTo(stack, 4, slots.size(), true);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, 0, 1, false)
                || moveItemStackTo(stack, 2, 3, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long firstAmount() { return longAt(data, first.index()); }
    public long firstCapacity() { return longAt(data, first.index() + 2); }
    @Nullable public Fluid firstFluid() { return FluidIds.byId(data.get(first.index() + 4)); }
    public long secondAmount() { return longAt(data, second.index()); }
    public long secondCapacity() { return longAt(data, second.index() + 2); }
    @Nullable public Fluid secondFluid() { return FluidIds.byId(data.get(second.index() + 4)); }
}
