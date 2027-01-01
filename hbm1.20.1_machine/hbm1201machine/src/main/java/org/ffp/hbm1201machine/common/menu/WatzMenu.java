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
import org.ffp.hbm1201machine.common.reactor.watz.WatzBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 176x229 Watz GUI: the old 6x6 ring of 24 pellet slots plus three gauges. */
public class WatzMenu extends BaseMenu {

    public static final int BUTTON_TOGGLE = 0;

    private final WatzBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle coolant;
    private final MenuDataBuilder.Handle hot;
    private final MenuDataBuilder.Handle watz;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle flux;
    private final MenuDataBuilder.Handle on;

    public WatzMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (WatzBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public WatzMenu(int windowId, Inventory inventory, @Nullable WatzBlockEntity be) {
        super(ModMenus.WATZ.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.coolant = builder.tank(() -> be == null ? null : be.coolantTank().getFluidStack(),
            () -> be == null ? 0 : be.coolantTank().getCapacity());
        this.hot = builder.tank(() -> be == null ? null : be.hotTank().getFluidStack(),
            () -> be == null ? 0 : be.hotTank().getCapacity());
        this.watz = builder.tank(() -> be == null ? null : be.watzTank().getFluidStack(),
            () -> be == null ? 0 : be.watzTank().getCapacity());
        this.heat = builder.longValue(() -> be == null ? 0L : (long) be.heat());
        this.flux = builder.longValue(() -> be == null ? 0L : (long) (be.flux() * 10.0D));
        this.on = builder.intValue(() -> be == null ? 0 : (be.running() ? 1 : 0));
        this.data = builder.build();
        addDataSlots(data);

        if (be != null) {
            int index = 0;
            for (int j = 0; j < 6; j++) {
                for (int i = 0; i < 6; i++) {
                    if (i + j > 1 && i + j < 9 && 5 - i + j > 1 && i + 5 - j > 1) {
                        addSlot(new SlotItemHandler(be.inventory(), index++,
                            17 + i * 18, 8 + j * 18));
                    }
                }
            }
        }
        addPlayerInventory(inventory, 147, 205);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null || id != BUTTON_TOGGLE) return false;
        be.setRunning(!be.running());
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        if (be == null || be.getLevel() == null) return false;
        return player.distanceToSqr(be.getBlockPos().getX() + 0.5D,
            be.getBlockPos().getY() + 0.5D, be.getBlockPos().getZ() + 0.5D) <= 256.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < 24) moved = moveItemStackTo(stack, 24, slots.size(), true);
        else moved = moveItemStackTo(stack, 0, 24, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long coolantAmount() { return longAt(data, coolant.index()); }
    public long coolantCapacity() { return longAt(data, coolant.index() + 2); }
    @Nullable public Fluid coolantFluid() { return FluidIds.byId(data.get(coolant.index() + 4)); }
    public long hotAmount() { return longAt(data, hot.index()); }
    public long hotCapacity() { return longAt(data, hot.index() + 2); }
    @Nullable public Fluid hotFluid() { return FluidIds.byId(data.get(hot.index() + 4)); }
    public long watzAmount() { return longAt(data, watz.index()); }
    public long watzCapacity() { return longAt(data, watz.index() + 2); }
    @Nullable public Fluid watzFluid() { return FluidIds.byId(data.get(watz.index() + 4)); }
    public long heat() { return longAt(data, heat.index()); }
    public double flux() { return longAt(data, flux.index()) / 10.0D; }
    public boolean running() { return data.get(on.index()) != 0; }
}
