package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.material.Fluid;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcPartBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Old {@code gui_receiver.png}: cryogel tank and the joule/power output readout. */
public class DfcReceiverMenu extends BaseMenu {

    private final DfcPartBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle joules;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle cryogel;

    public DfcReceiverMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (DfcPartBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public DfcReceiverMenu(int windowId, Inventory inventory, @Nullable DfcPartBlockEntity be) {
        super(ModMenus.DFC_RECEIVER.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.joules = builder.longValue(() -> be == null ? 0L : be.joules());
        this.power = builder.longValue(() -> be == null ? 0L : be.power());
        this.cryogel = builder.tank(() -> be == null ? null : be.firstTank().getFluidStack(),
            () -> be == null ? 0 : be.firstTank().getCapacity());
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

    public long joules() { return longAt(data, joules.index()); }
    public long power() { return longAt(data, power.index()); }
    public long cryogelAmount() { return longAt(data, cryogel.index()); }
    public long cryogelCapacity() { return longAt(data, cryogel.index() + 2); }
    @Nullable public Fluid cryogelFluid() { return FluidIds.byId(data.get(cryogel.index() + 4)); }
}
