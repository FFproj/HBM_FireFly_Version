package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkTerminalBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Text-only 17-line RTTY terminal. */
public class RbmkTerminalMenu extends BaseMenu {

    private final RbmkTerminalBlockEntity be;

    public RbmkTerminalMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkTerminalBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkTerminalMenu(int windowId, Inventory inventory,
                            @Nullable RbmkTerminalBlockEntity be) {
        super(ModMenus.RBMK_TERMINAL.get(), windowId);
        this.be = be;
    }

    public @Nullable RbmkTerminalBlockEntity terminal() {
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
