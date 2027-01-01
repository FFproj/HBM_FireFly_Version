package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.FluidTankBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Menu for the fluid tank: no item slots, only the player inventory plus the synced amount and
 * tier (the capacity is a static behaviour value and needs no sync). The amount can exceed the
 * 16-bit data-slot range (256,000 mB), so it is split across two indices; see
 * {@link BaseMenu#longAt}. The tank is generic: the fluid type is synced as a registry id (water
 * by default) and is changed with the fluid identifier while empty.
 */
public class FluidTankMenu extends BaseMenu {

    private final MachineBlockEntity be;
    @Nullable
    private final FluidTankBehavior behavior;
    private final ContainerData data;
    private final MenuDataBuilder.Handle amount;
    private final MenuDataBuilder.Handle tier;
    private final MenuDataBuilder.Handle fluid;
    private final MenuDataBuilder.Handle pressure;

    public FluidTankMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FluidTankMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.FLUID_TANK.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof FluidTankBehavior tank ? tank : null;
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.amount = builder.longValue(
            () -> behavior == null ? 0L : behavior.tank().getAmount());
        this.tier = builder.intValue(
            () -> behavior == null ? 0 : behavior.tank().getTier());
        this.fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.tank().getFluid()));
        this.pressure = builder.intValue(
            () -> behavior == null ? 0 : behavior.tank().getPressure());
        this.data = builder.build();
        addDataSlots(data);
        addPlayerInventory(inventory);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public static final int BUTTON_PRESSURE = 0;

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_PRESSURE || behavior == null) return false;
        boolean ok = behavior.setPressure((behavior.pressure() + 1) % 6);
        if (!ok) {
            player.displayClientMessage(Component.translatable("message.hbm1201machine.fluid_tank.empty_before_pressure"), true);
        }
        return true;
    }

    public int amount() {
        return (int) longAt(data, amount.index());
    }

    /** Static behaviour capacity; the client behaviour instance owns the same tank geometry. */
    public int capacity() {
        return behavior == null ? 0 : behavior.tank().getCapacity();
    }

    public int tier() {
        return data.get(tier.index());
    }

    public int pressure() {
        return data.get(pressure.index());
    }

    /** Synced fluid type; {@code null} means the tank is genuinely empty (no air/water default). */
    public Fluid fluid() {
        return FluidIds.byId(data.get(fluid.index()));
    }

    /** Fill ratio in [0,1] for the screen bar. */
    public double fillRatio() {
        int capacity = capacity();
        return capacity <= 0 ? 0.0 : (double) amount() / (double) capacity;
    }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
