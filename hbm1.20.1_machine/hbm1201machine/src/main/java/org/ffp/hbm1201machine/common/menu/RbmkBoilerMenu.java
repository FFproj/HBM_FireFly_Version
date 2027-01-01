package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkBoilerBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 176x186 boiler GUI: water/steam gauges, column heat and compressor stage. */
public class RbmkBoilerMenu extends BaseMenu {

    public static final int BUTTON_COMPRESSOR = 0;

    private final RbmkBoilerBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle water;
    private final MenuDataBuilder.Handle steam;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle compression;

    public RbmkBoilerMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkBoilerBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkBoilerMenu(int windowId, Inventory inventory,
                          @Nullable RbmkBoilerBlockEntity be) {
        super(ModMenus.RBMK_BOILER.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.water = builder.tank(() -> {
            if (be == null) return null;
            return be.feedTank().getFluidStack();
        }, () -> be == null ? 0 : be.feedTank().getCapacity());
        this.steam = builder.tank(() -> {
            if (be == null) return null;
            return be.productTank().getFluidStack();
        }, () -> be == null ? 0 : be.productTank().getCapacity());
        this.heat = builder.intValue(() -> be == null ? 0 : (int) be.heat());
        this.compression = builder.intValue(() -> be == null ? 0 : be.compression());
        this.data = builder.build();
        addDataSlots(data);
        addPlayerInventory(inventory, 104, 162);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null || id != BUTTON_COMPRESSOR) return false;
        be.cycleCompressor();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public long waterAmount() { return longAt(data, water.index()); }
    public long waterCapacity() { return longAt(data, water.index() + 2); }
    @Nullable public Fluid waterFluid() { return FluidIds.byId(data.get(water.index() + 4)); }

    public long steamAmount() { return longAt(data, steam.index()); }
    public long steamCapacity() { return longAt(data, steam.index() + 2); }
    @Nullable public Fluid steamFluid() { return FluidIds.byId(data.get(steam.index() + 4)); }

    public int heat() { return data.get(heat.index()); }
    public int compression() { return data.get(compression.index()); }
}
