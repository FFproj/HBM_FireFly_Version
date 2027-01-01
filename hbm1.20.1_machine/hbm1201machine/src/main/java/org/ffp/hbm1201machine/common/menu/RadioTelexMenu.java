package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.ror.RadioTelexBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Config/terminal screen for the RTTY telex. */
public class RadioTelexMenu extends BaseMenu {

    private final RadioTelexBlockEntity be;

    public RadioTelexMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RadioTelexBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RadioTelexMenu(int windowId, Inventory inventory,
                          @Nullable RadioTelexBlockEntity be) {
        super(ModMenus.RADIO_TELEX.get(), windowId);
        this.be = be;
    }

    public @Nullable RadioTelexBlockEntity telex() { return be; }

    public BlockPos position() { return be == null ? BlockPos.ZERO : be.getBlockPos(); }

    @Override
    public boolean stillValid(Player player) {
        return be != null && RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
