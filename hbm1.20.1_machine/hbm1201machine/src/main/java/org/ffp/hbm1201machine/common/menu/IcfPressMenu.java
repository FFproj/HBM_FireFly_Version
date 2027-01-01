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
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.reactor.icf.IcfPressBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code gui_icf_press.png} (176x179): 8 slots at the old coordinates (pellet, output, muon,
 * empty capsule, two solid fuels, two fluid identifiers), two 16,000 mB tanks and the muon bar.
 */
public class IcfPressMenu extends BaseMenu {

    private final IcfPressBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle deuterium;
    private final MenuDataBuilder.Handle tritium;
    private final MenuDataBuilder.Handle muon;

    public IcfPressMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (IcfPressBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public IcfPressMenu(int windowId, Inventory inventory, @Nullable IcfPressBlockEntity be) {
        super(ModMenus.ICF_PRESS.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.deuterium = builder.tank(() -> be == null ? null : be.deuteriumTank().getFluidStack(),
            () -> be == null ? 0 : be.deuteriumTank().getCapacity());
        this.tritium = builder.tank(() -> be == null ? null : be.tritiumTank().getFluidStack(),
            () -> be == null ? 0 : be.tritiumTank().getCapacity());
        this.muon = builder.intValue(() -> be == null ? 0 : be.muon());
        this.data = builder.build();
        addDataSlots(data);
        if (be != null) {
            addSlot(new SlotItemHandler(be.inventory(), IcfPressBlockEntity.SLOT_PELLET_EMPTY,
                98, 18));
            addSlot(new SlotItemHandler(be.inventory(), IcfPressBlockEntity.SLOT_OUTPUT, 98, 54));
            addSlot(new SlotItemHandler(be.inventory(), IcfPressBlockEntity.SLOT_MUON, 8, 18));
            addSlot(new SlotItemHandler(be.inventory(), IcfPressBlockEntity.SLOT_MUON_EMPTY,
                8, 54));
            addSlot(new SlotItemHandler(be.inventory(), IcfPressBlockEntity.SLOT_FUEL_A, 62, 54));
            addSlot(new SlotItemHandler(be.inventory(), IcfPressBlockEntity.SLOT_FUEL_B, 134, 54));
            addSlot(new SlotItemHandler(be.inventory(), IcfPressBlockEntity.SLOT_IDENTIFIER_A,
                62, 18));
            addSlot(new SlotItemHandler(be.inventory(), IcfPressBlockEntity.SLOT_IDENTIFIER_B,
                134, 18));
        }
        addPlayerInventory(inventory, 97, 155);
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
        if (index < 8) {
            moved = moveItemStackTo(stack, 8, slots.size(), true);
        } else if (stack.getItem() == ModItems.ICF_PELLET_EMPTY.get()) {
            moved = moveItemStackTo(stack, IcfPressBlockEntity.SLOT_PELLET_EMPTY,
                IcfPressBlockEntity.SLOT_PELLET_EMPTY + 1, false);
        } else if (stack.getItem() == ModItems.PARTICLE_MUON.get()) {
            moved = moveItemStackTo(stack, IcfPressBlockEntity.SLOT_MUON,
                IcfPressBlockEntity.SLOT_MUON + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, IcfPressBlockEntity.SLOT_IDENTIFIER_A,
                IcfPressBlockEntity.SLOT_IDENTIFIER_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, IcfPressBlockEntity.SLOT_FUEL_A,
                IcfPressBlockEntity.SLOT_FUEL_B + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long deuteriumAmount() { return longAt(data, deuterium.index()); }
    public long deuteriumCapacity() { return longAt(data, deuterium.index() + 2); }
    @Nullable public Fluid deuteriumFluid() {
        return FluidIds.byId(data.get(deuterium.index() + 4));
    }
    public long tritiumAmount() { return longAt(data, tritium.index()); }
    public long tritiumCapacity() { return longAt(data, tritium.index() + 2); }
    @Nullable public Fluid tritiumFluid() { return FluidIds.byId(data.get(tritium.index() + 4)); }
    public int muon() { return data.get(muon.index()); }
}
