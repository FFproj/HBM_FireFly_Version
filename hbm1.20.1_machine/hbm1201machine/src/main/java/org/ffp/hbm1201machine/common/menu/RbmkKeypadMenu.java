package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkKeypadBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Config-only four-key RTTY keypad. */
public class RbmkKeypadMenu extends BaseMenu {

    private final RbmkKeypadBlockEntity be;

    public RbmkKeypadMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkKeypadBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkKeypadMenu(int windowId, Inventory inventory,
                          @Nullable RbmkKeypadBlockEntity be) {
        super(ModMenus.RBMK_KEYPAD.get(), windowId);
        this.be = be;
    }

    public @Nullable RbmkKeypadBlockEntity keypad() {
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
