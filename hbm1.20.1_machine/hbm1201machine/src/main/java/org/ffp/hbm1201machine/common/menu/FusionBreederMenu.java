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
import org.ffp.hbm1201machine.common.reactor.fusion.FusionBreederBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 176x200 breeder GUI: identifier/input/output slots, two tanks and the flux progress bar. */
public class FusionBreederMenu extends BaseMenu {

    private final FusionBreederBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle input;
    private final MenuDataBuilder.Handle output;
    private final MenuDataBuilder.Handle progress;

    public FusionBreederMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (FusionBreederBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FusionBreederMenu(int windowId, Inventory inventory, @Nullable FusionBreederBlockEntity be) {
        super(ModMenus.FUSION_BREEDER.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.input = builder.tank(() -> be == null ? null : be.inputTank().getFluidStack(),
            () -> be == null ? 0 : be.inputTank().getCapacity());
        this.output = builder.tank(() -> be == null ? null : be.outputTank().getFluidStack(),
            () -> be == null ? 0 : be.outputTank().getCapacity());
        this.progress = builder.intValue(() -> be == null ? 0
            : (int) Math.min(100.0D, be.progress() * 100.0D / FusionBreederBlockEntity.CAPACITY));
        this.data = builder.build();
        addDataSlots(data);
        if (be != null) {
            addSlot(new SlotItemHandler(be.inventory(), FusionBreederBlockEntity.SLOT_IDENTIFIER,
                26, 72));
            addSlot(new SlotItemHandler(be.inventory(), FusionBreederBlockEntity.SLOT_INPUT,
                48, 45));
            addSlot(new SlotItemHandler(be.inventory(), FusionBreederBlockEntity.SLOT_OUTPUT,
                112, 45));
        }
        addPlayerInventory(inventory, 118, 176);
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
        if (index < 3) moved = moveItemStackTo(stack, 3, slots.size(), true);
        else moved = moveItemStackTo(stack, 0, 3, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long inputAmount() { return longAt(data, input.index()); }
    public long inputCapacity() { return longAt(data, input.index() + 2); }
    @Nullable public Fluid inputFluid() { return FluidIds.byId(data.get(input.index() + 4)); }
    public long outputAmount() { return longAt(data, output.index()); }
    public long outputCapacity() { return longAt(data, output.index() + 2); }
    @Nullable public Fluid outputFluid() { return FluidIds.byId(data.get(output.index() + 4)); }
    public int progress() { return data.get(progress.index()); }
}
