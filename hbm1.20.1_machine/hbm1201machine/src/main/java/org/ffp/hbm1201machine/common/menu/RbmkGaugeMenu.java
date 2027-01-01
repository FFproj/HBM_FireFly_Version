package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.api.rbmk.RbmkReactorSnapshot;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkGaugeBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Compact 176x110 gauge readout. */
public class RbmkGaugeMenu extends BaseMenu {

    private final RbmkGaugeBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle totalFlux;
    private final MenuDataBuilder.Handle totalHeat;
    private final MenuDataBuilder.Handle maxHeat;
    private final MenuDataBuilder.Handle status;

    public RbmkGaugeMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkGaugeBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkGaugeMenu(int windowId, Inventory inventory,
                         @Nullable RbmkGaugeBlockEntity be) {
        super(ModMenus.RBMK_GAUGE.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.totalFlux = builder.intValue(() -> snapshot() == null ? 0
            : (int) Math.min(Integer.MAX_VALUE, snapshot().totalFlux() * 100.0D));
        this.totalHeat = builder.intValue(() -> snapshot() == null ? 0
            : (int) Math.min(Integer.MAX_VALUE, snapshot().totalHeat()));
        this.maxHeat = builder.intValue(() -> snapshot() == null ? 0
            : (int) Math.min(Integer.MAX_VALUE, snapshot().maxHeat()));
        this.status = builder.intValue(() -> snapshot() == null ? 0
            : snapshot().status().ordinal());
        this.data = builder.build();
        addDataSlots(data);
    }

    private @Nullable RbmkReactorSnapshot snapshot() {
        return be == null ? null : be.snapshot();
    }

    public @Nullable RbmkGaugeBlockEntity gauge() {
        return be;
    }

    public net.minecraft.core.BlockPos position() {
        return be == null ? net.minecraft.core.BlockPos.ZERO : be.getBlockPos();
    }

    @Override
    public boolean stillValid(Player player) {
        return be != null && stillValid(
            ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()), player,
            be.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public int totalFlux() { return data.get(totalFlux.index()); }
    public int totalHeat() { return data.get(totalHeat.index()); }
    public int maxHeat() { return data.get(maxHeat.index()); }
    public int status() { return data.get(status.index()); }
}
