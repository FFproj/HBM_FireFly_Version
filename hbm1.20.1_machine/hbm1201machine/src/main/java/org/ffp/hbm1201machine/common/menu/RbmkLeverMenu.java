package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkLeverBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Config-only two-lever RTTY panel. */
public class RbmkLeverMenu extends BaseMenu {

    private final RbmkLeverBlockEntity be;

    public RbmkLeverMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkLeverBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkLeverMenu(int windowId, Inventory inventory,
                         @Nullable RbmkLeverBlockEntity be) {
        super(ModMenus.RBMK_LEVER.get(), windowId);
        this.be = be;
    }

    public @Nullable RbmkLeverBlockEntity lever() {
        return be;
    }

    public net.minecraft.core.BlockPos position() {
        return be == null ? net.minecraft.core.BlockPos.ZERO : be.getBlockPos();
    }

    @Override
    public boolean stillValid(Player player) {
        return be != null && RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
