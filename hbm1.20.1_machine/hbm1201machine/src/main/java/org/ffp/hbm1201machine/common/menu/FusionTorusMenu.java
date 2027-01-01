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
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.reactor.fusion.FusionTorusBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 230x244 fusion torus GUI: three fuel/plasma tanks, one output tank and the ignition status. */
public class FusionTorusMenu extends BaseMenu {

    private final FusionTorusBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle tank0;
    private final MenuDataBuilder.Handle tank1;
    private final MenuDataBuilder.Handle tank2;
    private final MenuDataBuilder.Handle tank3;
    private final MenuDataBuilder.Handle ignited;
    private final MenuDataBuilder.Handle plasma;
    private final MenuDataBuilder.Handle klystron;
    private final MenuDataBuilder.Handle flux;
    private final MenuDataBuilder.Handle cold;
    private final MenuDataBuilder.Handle hot;
    private final MenuDataBuilder.Handle temperature;

    public FusionTorusMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (FusionTorusBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FusionTorusMenu(int windowId, Inventory inventory, @Nullable FusionTorusBlockEntity be) {
        super(ModMenus.FUSION_TORUS.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.tank0 = builder.tank(() -> be == null ? null : be.tank(0).getFluidStack(),
            () -> be == null ? 0 : be.tank(0).getCapacity());
        this.tank1 = builder.tank(() -> be == null ? null : be.tank(1).getFluidStack(),
            () -> be == null ? 0 : be.tank(1).getCapacity());
        this.tank2 = builder.tank(() -> be == null ? null : be.tank(2).getFluidStack(),
            () -> be == null ? 0 : be.tank(2).getCapacity());
        this.tank3 = builder.tank(() -> be == null ? null : be.tank(3).getFluidStack(),
            () -> be == null ? 0 : be.tank(3).getCapacity());
        this.ignited = builder.intValue(() -> be == null ? 0 : (be.ignited() ? 1 : 0));
        this.plasma = builder.longValue(() -> be == null ? 0L : be.plasmaEnergy());
        this.klystron = builder.longValue(() -> be == null ? 0L : be.klystronEnergy());
        this.flux = builder.longValue(() -> be == null ? 0L : (long) (be.neutronFlux() * 10.0D));
        this.cold = builder.tank(() -> be == null ? null : be.tank(4).getFluidStack(),
            () -> be == null ? 0 : be.tank(4).getCapacity());
        this.hot = builder.tank(() -> be == null ? null : be.tank(5).getFluidStack(),
            () -> be == null ? 0 : be.tank(5).getCapacity());
        this.temperature = builder.intValue(
            () -> be == null ? 0 : (int) be.temperature());
        this.data = builder.build();
        addDataSlots(data);
        addPlayerSlots(inventory, 35, 162);
    }

    private void addPlayerSlots(Inventory inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, x + col * 18, y + 58));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        if (be == null || be.getLevel() == null) return false;
        return player.distanceToSqr(be.getBlockPos().getX() + 0.5D,
            be.getBlockPos().getY() + 0.5D, be.getBlockPos().getZ() + 0.5D) <= 256.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public boolean ignited() { return data.get(ignited.index()) != 0; }
    public long plasma() { return longAt(data, plasma.index()); }
    public long klystron() { return longAt(data, klystron.index()); }
    public double flux() { return longAt(data, flux.index()) / 10.0D; }

    public long amount(int tank) { return longAt(data, handle(tank).index()); }
    public long capacity(int tank) { return longAt(data, handle(tank).index() + 2); }
    @Nullable public Fluid fluid(int tank) { return FluidIds.byId(data.get(handle(tank).index() + 4)); }

    public long coldAmount() { return longAt(data, cold.index()); }
    public long coldCapacity() { return longAt(data, cold.index() + 2); }
    @Nullable public Fluid coldFluid() { return FluidIds.byId(data.get(cold.index() + 4)); }
    public long hotAmount() { return longAt(data, hot.index()); }
    public long hotCapacity() { return longAt(data, hot.index() + 2); }
    @Nullable public Fluid hotFluid() { return FluidIds.byId(data.get(hot.index() + 4)); }
    public int temperature() { return data.get(temperature.index()); }

    private MenuDataBuilder.Handle handle(int tank) {
        if (tank == 0) return tank0;
        if (tank == 1) return tank1;
        if (tank == 2) return tank2;
        return tank3;
    }
}
