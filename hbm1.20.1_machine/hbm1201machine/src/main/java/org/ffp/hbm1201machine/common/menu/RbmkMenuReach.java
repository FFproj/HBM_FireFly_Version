package org.ffp.hbm1201machine.common.menu;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** Old RBMK GUIs used a 20-block interaction radius instead of vanilla's 8. */
final class RbmkMenuReach {

    private RbmkMenuReach() {}

    static boolean stillValid(Player player, @Nullable BlockEntity be) {
        if (be == null || be.getLevel() == null) return false;
        return player.distanceToSqr(be.getBlockPos().getX() + 0.5D,
            be.getBlockPos().getY() + 0.5D, be.getBlockPos().getZ() + 0.5D)
            <= 20.0D * 20.0D;
    }
}
