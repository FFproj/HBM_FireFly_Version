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
import org.ffp.hbm1201machine.common.reactor.icf.IcfBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code gui_icf.png} (248x222): five inputs + active + five outputs + coolant identifier,
 * three tanks and the laser/heat display. Player inventory starts at x=44 like the old GUI.
 */
public class IcfMenu extends BaseMenu {

    private final IcfBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle sodium;
    private final MenuDataBuilder.Handle sodiumHot;
    private final MenuDataBuilder.Handle flux;
    private final MenuDataBuilder.Handle laser;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle heatup;

    public IcfMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (IcfBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public IcfMenu(int windowId, Inventory inventory, @Nullable IcfBlockEntity be) {
        super(ModMenus.ICF.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.sodium = builder.tank(() -> be == null ? null : be.sodiumTank().getFluidStack(),
            () -> be == null ? 0 : be.sodiumTank().getCapacity());
        this.sodiumHot = builder.tank(() -> be == null ? null : be.sodiumHotTank().getFluidStack(),
            () -> be == null ? 0 : be.sodiumHotTank().getCapacity());
        this.flux = builder.tank(() -> be == null ? null : be.fluxTank().getFluidStack(),
            () -> be == null ? 0 : be.fluxTank().getCapacity());
        this.laser = builder.longValue(() -> be == null ? 0L : be.laser());
        this.heat = builder.longValue(() -> be == null ? 0L : (long) be.heat());
        this.heatup = builder.longValue(() -> be == null ? 0L : be.heatup());
        this.data = builder.build();
        addDataSlots(data);
        if (be != null) {
            for (int i = 0; i < 5; i++) {
                addSlot(new SlotItemHandler(be.inventory(), IcfBlockEntity.SLOT_INPUT_FIRST + i,
                    80 + i * 18, 18));
            }
            addSlot(new SlotItemHandler(be.inventory(), IcfBlockEntity.SLOT_PELLET, 116, 54));
            for (int i = 0; i < 5; i++) {
                addSlot(new SlotItemHandler(be.inventory(), IcfBlockEntity.SLOT_OUTPUT_FIRST + i,
                    80 + i * 18, 90));
            }
            addSlot(new SlotItemHandler(be.inventory(), IcfBlockEntity.SLOT_IDENTIFIER, 44, 90));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 44 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 44 + col * 18, 198));
        }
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
        if (index < 12) {
            moved = moveItemStackTo(stack, 12, slots.size(), true);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, IcfBlockEntity.SLOT_IDENTIFIER,
                IcfBlockEntity.SLOT_IDENTIFIER + 1, false);
        } else {
            moved = moveItemStackTo(stack, IcfBlockEntity.SLOT_INPUT_FIRST,
                IcfBlockEntity.SLOT_PELLET + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long sodiumAmount() { return longAt(data, sodium.index()); }
    public long sodiumCapacity() { return longAt(data, sodium.index() + 2); }
    @Nullable public Fluid sodiumFluid() { return FluidIds.byId(data.get(sodium.index() + 4)); }
    public long hotAmount() { return longAt(data, sodiumHot.index()); }
    public long hotCapacity() { return longAt(data, sodiumHot.index() + 2); }
    @Nullable public Fluid hotFluid() { return FluidIds.byId(data.get(sodiumHot.index() + 4)); }
    public long fluxAmount() { return longAt(data, flux.index()); }
    public long fluxCapacity() { return longAt(data, flux.index() + 2); }
    @Nullable public Fluid fluxFluid() { return FluidIds.byId(data.get(flux.index() + 4)); }
    public long laser() { return longAt(data, laser.index()); }
    public long heat() { return longAt(data, heat.index()); }
    public long heatup() { return longAt(data, heatup.index()); }
}
