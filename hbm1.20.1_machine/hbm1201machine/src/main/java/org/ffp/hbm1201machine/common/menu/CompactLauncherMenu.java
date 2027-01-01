package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.blockentity.CompactLauncherBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;

/**
 * Old {@code ContainerCompactLauncher}: the launch-table layout without the pad-size controls.
 * Slots, data slots and player inventory are inherited unchanged.
 */
public class CompactLauncherMenu extends LaunchTableMenu {

    public CompactLauncherMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (CompactLauncherBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public CompactLauncherMenu(int windowId, Inventory inventory,
                               CompactLauncherBlockEntity be) {
        super(ModMenus.COMPACT_LAUNCHER.get(), windowId, inventory, be);
    }
}
