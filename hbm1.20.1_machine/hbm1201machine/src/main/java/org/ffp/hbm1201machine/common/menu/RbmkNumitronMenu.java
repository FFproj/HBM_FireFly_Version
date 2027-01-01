package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkNumitronBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Config-only two-line numitron panel. */
public class RbmkNumitronMenu extends BaseMenu {

    private final RbmkNumitronBlockEntity be;

    public RbmkNumitronMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkNumitronBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkNumitronMenu(int windowId, Inventory inventory,
                            @Nullable RbmkNumitronBlockEntity be) {
        super(ModMenus.RBMK_NUMITRON.get(), windowId);
        this.be = be;
    }

    public @Nullable RbmkNumitronBlockEntity display() {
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
