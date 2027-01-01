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
import org.ffp.hbm1201machine.common.rbmk.RbmkHeaterBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 176x186 heat-exchanger GUI: input/output tanks and column heat. */
public class RbmkHeaterMenu extends BaseMenu {

    private final RbmkHeaterBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle feed;
    private final MenuDataBuilder.Handle product;
    private final MenuDataBuilder.Handle heat;

    public RbmkHeaterMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkHeaterBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkHeaterMenu(int windowId, Inventory inventory,
                          @Nullable RbmkHeaterBlockEntity be) {
        super(ModMenus.RBMK_HEATER.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.feed = builder.tank(() -> be == null ? null
            : be.feedTank().getFluidStack(), () -> be == null ? 0
            : be.feedTank().getCapacity());
        this.product = builder.tank(() -> be == null ? null
            : be.productTank().getFluidStack(), () -> be == null ? 0
            : be.productTank().getCapacity());
        this.heat = builder.intValue(() -> be == null ? 0 : (int) be.heat());
        this.data = builder.build();
        addDataSlots(data);
        addPlayerInventory(inventory, 104, 162);
    }

    @Override
    public boolean stillValid(Player player) {
        return RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public long feedAmount() { return longAt(data, feed.index()); }
    public long feedCapacity() { return longAt(data, feed.index() + 2); }
    @Nullable public Fluid feedFluid() { return FluidIds.byId(data.get(feed.index() + 4)); }

    public long productAmount() { return longAt(data, product.index()); }
    public long productCapacity() { return longAt(data, product.index() + 2); }
    @Nullable public Fluid productFluid() {
        return FluidIds.byId(data.get(product.index() + 4));
    }

    public int heat() { return data.get(heat.index()); }
}
