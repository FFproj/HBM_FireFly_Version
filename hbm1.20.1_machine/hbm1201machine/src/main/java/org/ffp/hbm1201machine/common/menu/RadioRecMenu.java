package org.ffp.hbm1201machine.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.common.menu.BaseMenu;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.RadioRecBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code GUIRadioRec} had no slots — only a 10-character frequency field, a save button and a
 * toggle button. The menu carries no inventory data; the channel/isOn live on the block entity
 * (synced through {@code sendBlockUpdated}), and the buttons send {@code RadioControlPacket}.
 */
public class RadioRecMenu extends BaseMenu {

    @Nullable
    private final MachineHost host;

    public RadioRecMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, resolve(inventory, buf.readBlockPos()));
    }

    public RadioRecMenu(int containerId, Inventory inventory, @Nullable MachineHost host) {
        super(ModMenus.RADIOREC.get(), containerId);
        this.host = host;
    }

    @Nullable
    private static MachineHost resolve(Inventory inventory, BlockPos pos) {
        BlockEntity be = inventory.player.level().getBlockEntity(pos);
        return be instanceof MachineHost machine ? machine : null;
    }

    @Override
    public boolean stillValid(Player player) {
        if (host == null || host.getLevel() == null) return false;
        return stillValid(ContainerLevelAccess.create(host.getLevel(), host.getBlockPos()),
            player, host.getLevel().getBlockState(host.getBlockPos()).getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Nullable
    public RadioRecBehavior behavior() {
        return host != null && host.behavior() instanceof RadioRecBehavior radio ? radio : null;
    }

    public BlockPos pos() {
        return host == null ? BlockPos.ZERO : host.getBlockPos();
    }

    public String channel() {
        RadioRecBehavior radio = behavior();
        return radio == null ? "" : radio.channel();
    }

    public boolean on() {
        RadioRecBehavior radio = behavior();
        return radio != null && radio.on();
    }
}
