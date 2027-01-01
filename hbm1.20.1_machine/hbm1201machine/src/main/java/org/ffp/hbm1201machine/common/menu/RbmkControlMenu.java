package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.api.rbmk.RbmkControlRod;
import com.fireflytech.core.api.rbmk.RbmkReactor;
import com.fireflytech.core.api.rbmk.RbmkReactors;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkControlRodBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Control-rod GUI: old extraction-level/colour layout and the internal insertion readout. */
public class RbmkControlMenu extends BaseMenu {

    public static final int BUTTON_WITHDRAW = 0;
    public static final int BUTTON_QUARTER = 1;
    public static final int BUTTON_HALF = 2;
    public static final int BUTTON_THREE_QUARTER = 3;
    public static final int BUTTON_INSERT = 4;
    public static final int BUTTON_MORE = 5;
    public static final int BUTTON_LESS = 6;
    public static final int BUTTON_SCRAM = 7;
    public static final int BUTTON_ALL_WITHDRAW = 8;
    public static final int BUTTON_COLOR_BASE = 9;

    private final RbmkControlRodBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle insertion;
    private final MenuDataBuilder.Handle target;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle flux;
    private final MenuDataBuilder.Handle color;

    public RbmkControlMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkControlRodBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkControlMenu(int windowId, Inventory inventory,
                           @Nullable RbmkControlRodBlockEntity be) {
        super(ModMenus.RBMK_CONTROL.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.insertion = builder.intValue(() -> be == null ? 0 : (int) (be.insertion() * 1000.0D));
        this.target = builder.intValue(() -> be == null ? 0 : (int) (be.target() * 1000.0D));
        this.heat = builder.intValue(() -> be == null ? 0 : (int) be.heat());
        this.flux = builder.intValue(() -> be == null ? 0
            : (int) Math.min(Integer.MAX_VALUE, be.receivedFlux().quantity() * 100.0D));
        this.color = builder.intValue(() -> be == null ? -1 : be.color());
        this.data = builder.build();
        addDataSlots(data);
        addPlayerInventory(inventory, 104, 162);
    }

    @Override
    public boolean stillValid(Player player) {
        return RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null) return false;
        switch (id) {
            case BUTTON_WITHDRAW -> be.setTarget(0.0D);
            case BUTTON_QUARTER -> be.setTarget(0.25D);
            case BUTTON_HALF -> be.setTarget(0.5D);
            case BUTTON_THREE_QUARTER -> be.setTarget(0.75D);
            case BUTTON_INSERT -> be.setTarget(1.0D);
            case BUTTON_MORE -> be.setTarget(be.target() + 0.05D);
            case BUTTON_LESS -> be.setTarget(be.target() - 0.05D);
            case BUTTON_SCRAM -> setAllTargets(1.0D);
            case BUTTON_ALL_WITHDRAW -> setAllTargets(0.0D);
            default -> {
                if (id < BUTTON_COLOR_BASE || id >= BUTTON_COLOR_BASE + 5) return false;
                be.setColor(id - BUTTON_COLOR_BASE);
            }
        }
        be.setChanged();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    private void setAllTargets(double value) {
        if (be.getLevel() == null) return;
        RbmkReactor reactor = RbmkReactors.find(be.getLevel(), be.getBlockPos());
        if (reactor == null) return;
        for (var column : reactor.view().columns()) {
            if (column instanceof RbmkControlRod rod) rod.setTarget(value);
        }
    }

    public int insertion() { return data.get(insertion.index()); }
    public int target() { return data.get(target.index()); }
    public int heat() { return data.get(heat.index()); }
    public int flux() { return data.get(flux.index()); }
    public int color() { return data.get(color.index()); }
}
