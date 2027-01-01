package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkIndicatorBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Config-only 256x258 RTTY indicator panel. */
public class RbmkIndicatorMenu extends BaseMenu {

    private final RbmkIndicatorBlockEntity be;

    public RbmkIndicatorMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkIndicatorBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkIndicatorMenu(int windowId, Inventory inventory,
                             @Nullable RbmkIndicatorBlockEntity be) {
        super(ModMenus.RBMK_INDICATOR.get(), windowId);
        this.be = be;
    }

    public @Nullable RbmkIndicatorBlockEntity indicator() {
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
