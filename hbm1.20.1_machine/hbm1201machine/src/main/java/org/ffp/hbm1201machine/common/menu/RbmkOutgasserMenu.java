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
import org.ffp.hbm1201machine.common.rbmk.RbmkOutgasserBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 176x166 outgasser GUI: input/output slots, tritium tank and flux progress. */
public class RbmkOutgasserMenu extends BaseMenu {

    private final RbmkOutgasserBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle gas;

    public RbmkOutgasserMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkOutgasserBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkOutgasserMenu(int windowId, Inventory inventory,
                             @Nullable RbmkOutgasserBlockEntity be) {
        super(ModMenus.RBMK_OUTGASSER.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> be == null ? 0
            : (int) (be.progress() * 1000.0D / RbmkOutgasserBlockEntity.DURATION));
        this.gas = builder.tank(() -> {
            if (be == null) return null;
            return be.gasTank().getFluidStack();
        }, () -> be == null ? 0 : be.gasTank().getCapacity());
        this.data = builder.build();
        addDataSlots(data);

        if (be != null) {
            addSlot(new SlotItemHandler(be.inventory(), 0, 48, 45));
            addSlot(new SlotItemHandler(be.inventory(), 1, 112, 69));
        }
        addPlayerInventory(inventory, 104, 162);
    }

    @Override
    public boolean stillValid(Player player) {
        return RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < 2) {
            moved = moveItemStackTo(stack, 2, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, 1, false)
                || moveItemStackTo(stack, 1, 2, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() { return data.get(progress.index()); }
    public long gasAmount() { return longAt(data, gas.index()); }
    public long gasCapacity() { return longAt(data, gas.index() + 2); }
    @Nullable public Fluid gasFluid() { return FluidIds.byId(data.get(gas.index() + 4)); }
}
