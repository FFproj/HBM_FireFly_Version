package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.network.Network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * RBMK console menu. The old GUI is a 244x172 full-screen panel with a 15x15 column grid, six
 * status screens and a flux graph, so the menu has no item slots. The server pushes the console
 * picture with {@link org.ffp.hbm1201machine.common.network.RbmkConsolePacket} every ten ticks.
 */
public class RbmkConsoleMenu extends BaseMenu {

    private final RbmkConsoleBlockEntity be;
    private final ServerPlayer serverPlayer;
    private int syncTicks;

    public RbmkConsoleMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkConsoleBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkConsoleMenu(int windowId, Inventory inventory,
                           @Nullable RbmkConsoleBlockEntity be) {
        super(ModMenus.RBMK_CONSOLE.get(), windowId);
        this.be = be;
        ServerPlayer player = null;
        if (inventory.player instanceof ServerPlayer serverPlayer) player = serverPlayer;
        this.serverPlayer = player;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (serverPlayer == null || be == null || be.getLevel() == null
            || be.getLevel().isClientSide) {
            return;
        }
        // Old console packed every ten ticks; syncTicks == 0 sends immediately on open.
        if (syncTicks++ % 10 != 0) return;
        Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
            be.buildPacket(containerId));
    }

    /** Console position, used by the screen's C2S actions. */
    public net.minecraft.core.BlockPos position() {
        return be == null ? net.minecraft.core.BlockPos.ZERO : be.getBlockPos();
    }

    @Override
    public boolean stillValid(Player player) {
        if (be == null || be.getLevel() == null) return false;
        // Old console hasPermission used a 20-block radius, not the vanilla 8-block reach.
        return player.distanceToSqr(be.getBlockPos().getX() + 0.5D,
            be.getBlockPos().getY() + 0.5D, be.getBlockPos().getZ() + 0.5D)
            <= 20.0D * 20.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
