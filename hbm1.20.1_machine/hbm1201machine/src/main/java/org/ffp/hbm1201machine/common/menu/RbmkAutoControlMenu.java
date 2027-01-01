package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkAutoControlRodBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 176x186 automatic control rod: old heat/level curve fields and interpolation mode. */
public class RbmkAutoControlMenu extends BaseMenu {

    private final RbmkAutoControlRodBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle insertion;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle levelUpper;
    private final MenuDataBuilder.Handle levelLower;
    private final MenuDataBuilder.Handle heatUpper;
    private final MenuDataBuilder.Handle heatLower;
    private final MenuDataBuilder.Handle function;

    public RbmkAutoControlMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkAutoControlRodBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkAutoControlMenu(int windowId, Inventory inventory,
                               @Nullable RbmkAutoControlRodBlockEntity be) {
        super(ModMenus.RBMK_CONTROL_AUTO.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.insertion = builder.intValue(() -> be == null ? 0 : (int) (be.insertion() * 1000.0D));
        this.heat = builder.intValue(() -> be == null ? 0 : (int) be.heat());
        this.levelUpper = builder.intValue(() -> be == null ? 0 : (int) be.levelUpper());
        this.levelLower = builder.intValue(() -> be == null ? 0 : (int) be.levelLower());
        this.heatUpper = builder.intValue(() -> be == null ? 0 : (int) be.heatUpper());
        this.heatLower = builder.intValue(() -> be == null ? 0 : (int) be.heatLower());
        this.function = builder.intValue(() -> be == null ? 0 : be.function().ordinal());
        this.data = builder.build();
        addDataSlots(data);
        addPlayerInventory(inventory, 104, 162);
    }

    /** Auto-control block position, used by the curve packet. */
    public net.minecraft.core.BlockPos position() {
        return be == null ? net.minecraft.core.BlockPos.ZERO : be.getBlockPos();
    }

    @Override
    public boolean stillValid(Player player) {
        return RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public int insertion() { return data.get(insertion.index()); }
    public int heat() { return data.get(heat.index()); }
    public int levelUpper() { return data.get(levelUpper.index()); }
    public int levelLower() { return data.get(levelLower.index()); }
    public int heatUpper() { return data.get(heatUpper.index()); }
    public int heatLower() { return data.get(heatLower.index()); }
    public int function() { return data.get(function.index()); }
}
