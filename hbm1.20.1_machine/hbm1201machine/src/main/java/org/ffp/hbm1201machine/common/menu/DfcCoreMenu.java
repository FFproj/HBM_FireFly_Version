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
import org.ffp.hbm1201machine.common.reactor.dfc.AmsCatalystItem;
import org.ffp.hbm1201machine.common.reactor.dfc.AmsCoreItem;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcCoreBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code gui_core.png} (176x166): catalyst / AMS core / catalyst slots, fuel tanks and the
 * restriction-field / heat-saturation bars.
 */
public class DfcCoreMenu extends BaseMenu {

    private final DfcCoreBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle firstTank;
    private final MenuDataBuilder.Handle secondTank;
    private final MenuDataBuilder.Handle field;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle color;

    public DfcCoreMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (DfcCoreBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public DfcCoreMenu(int windowId, Inventory inventory, @Nullable DfcCoreBlockEntity be) {
        super(ModMenus.DFC_CORE.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.firstTank = builder.tank(() -> be == null ? null : be.deuteriumTank().getFluidStack(),
            () -> be == null ? 0 : be.deuteriumTank().getCapacity());
        this.secondTank = builder.tank(() -> be == null ? null : be.tritiumTank().getFluidStack(),
            () -> be == null ? 0 : be.tritiumTank().getCapacity());
        this.field = builder.longValue(() -> be == null ? 0L : be.field());
        this.heat = builder.longValue(() -> be == null ? 0L : be.heat());
        this.color = builder.intValue(() -> be == null ? 0 : be.color());
        this.data = builder.build();
        addDataSlots(data);
        if (be != null) {
            addSlot(new SlotItemHandler(be.inventory(), DfcCoreBlockEntity.SLOT_CATALYST_LEFT,
                62, 53));
            addSlot(new SlotItemHandler(be.inventory(), DfcCoreBlockEntity.SLOT_CORE, 80, 53));
            addSlot(new SlotItemHandler(be.inventory(), DfcCoreBlockEntity.SLOT_CATALYST_RIGHT,
                98, 53));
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
        if (index < 3) {
            moved = moveItemStackTo(stack, 3, slots.size(), true);
        } else if (stack.getItem() instanceof AmsCoreItem) {
            moved = moveItemStackTo(stack, DfcCoreBlockEntity.SLOT_CORE,
                DfcCoreBlockEntity.SLOT_CORE + 1, false);
        } else if (stack.getItem() instanceof AmsCatalystItem) {
            moved = moveItemStackTo(stack, DfcCoreBlockEntity.SLOT_CATALYST_LEFT,
                DfcCoreBlockEntity.SLOT_CATALYST_LEFT + 1, false)
                || moveItemStackTo(stack, DfcCoreBlockEntity.SLOT_CATALYST_RIGHT,
                DfcCoreBlockEntity.SLOT_CATALYST_RIGHT + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long firstAmount() { return longAt(data, firstTank.index()); }
    public long firstCapacity() { return longAt(data, firstTank.index() + 2); }
    @Nullable public Fluid firstFluid() { return FluidIds.byId(data.get(firstTank.index() + 4)); }
    public long secondAmount() { return longAt(data, secondTank.index()); }
    public long secondCapacity() { return longAt(data, secondTank.index() + 2); }
    @Nullable public Fluid secondFluid() { return FluidIds.byId(data.get(secondTank.index() + 4)); }
    public long field() { return longAt(data, field.index()); }
    public long heat() { return longAt(data, heat.index()); }
    public int color() { return data.get(color.index()); }
}
