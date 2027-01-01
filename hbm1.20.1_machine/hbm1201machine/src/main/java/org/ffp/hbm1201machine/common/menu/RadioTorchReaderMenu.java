package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.ror.RadioTorchReaderBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Config-only eight-channel RTTY reader. */
public class RadioTorchReaderMenu extends BaseMenu {

    private final RadioTorchReaderBlockEntity be;

    public RadioTorchReaderMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RadioTorchReaderBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RadioTorchReaderMenu(int windowId, Inventory inventory,
                                @Nullable RadioTorchReaderBlockEntity be) {
        super(ModMenus.RADIO_TORCH_READER.get(), windowId);
        this.be = be;
    }

    public @Nullable RadioTorchReaderBlockEntity reader() {
        return be;
    }

    public BlockPos position() {
        return be == null ? BlockPos.ZERO : be.getBlockPos();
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
