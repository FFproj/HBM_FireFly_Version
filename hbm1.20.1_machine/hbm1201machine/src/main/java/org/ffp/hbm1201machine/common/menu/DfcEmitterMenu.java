package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidIds;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcEmitterBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Old {@code gui_emitter.png}: power bar, cryogel tank, watts bar, +10/-10 and on/off buttons. */
public class DfcEmitterMenu extends BaseMenu {

    public static final int BUTTON_WATTS_UP = 0;
    public static final int BUTTON_TOGGLE = 1;
    public static final int BUTTON_WATTS_DOWN = 2;

    private final DfcEmitterBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle watts;
    private final MenuDataBuilder.Handle on;
    private final MenuDataBuilder.Handle cryogel;

    public DfcEmitterMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (DfcEmitterBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public DfcEmitterMenu(int windowId, Inventory inventory, @Nullable DfcEmitterBlockEntity be) {
        super(ModMenus.DFC_EMITTER.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(() -> be == null ? 0L : be.energyStored());
        this.watts = builder.intValue(() -> be == null ? 0 : be.watts());
        this.on = builder.intValue(() -> be != null && be.isOn() ? 1 : 0);
        this.cryogel = builder.tank(() -> be == null ? null : be.cryogelTank().getFluidStack(),
            () -> be == null ? 0 : be.cryogelTank().getCapacity());
        this.data = builder.build();
        addDataSlots(data);
        addPlayerInventory(inventory, 84, 142);
    }

    @Override
    public boolean stillValid(Player player) {
        if (be == null || be.getLevel() == null) return false;
        return player.distanceToSqr(be.getBlockPos().getX() + 0.5D,
            be.getBlockPos().getY() + 0.5D, be.getBlockPos().getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null) return false;
        if (id == BUTTON_WATTS_UP) {
            be.cycleWatts(1);
            return true;
        }
        if (id == BUTTON_WATTS_DOWN) {
            be.cycleWatts(-1);
            return true;
        }
        if (id == BUTTON_TOGGLE) {
            be.toggleOn();
            return true;
        }
        return false;
    }

    public long power() { return longAt(data, power.index()); }
    public int watts() { return data.get(watts.index()); }
    public boolean on() { return data.get(on.index()) != 0; }
    public long cryogelAmount() { return longAt(data, cryogel.index()); }
    public long cryogelCapacity() { return longAt(data, cryogel.index() + 2); }
    @Nullable public Fluid cryogelFluid() { return FluidIds.byId(data.get(cryogel.index() + 4)); }
}
