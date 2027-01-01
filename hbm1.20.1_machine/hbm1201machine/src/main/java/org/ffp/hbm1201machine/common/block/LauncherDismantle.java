package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared "break any cell, dismantle the whole launcher" rule, mirroring
 * {@code MachineBlock.onPartBroken}. Removing the master runs its {@code onRemove}, which clears
 * every part cell and drops the stored inventory; the master item is then popped once.
 */
public final class LauncherDismantle {

    private LauncherDismantle() {
    }

    public static void breakFromPart(Level level, BlockPos masterPos, Player player) {
        if (level.isClientSide) return;
        BlockState state = level.getBlockState(masterPos);
        if (!isLauncherCore(state.getBlock())) return;
        level.removeBlock(masterPos, false);
        Block.popResource(level, masterPos, new ItemStack(state.getBlock()));
    }

    private static boolean isLauncherCore(Block block) {
        return block instanceof LaunchPadBlock
            || block instanceof LaunchPadLargeBlock
            || block instanceof LaunchPadRustedBlock
            || block instanceof LaunchTableBlock
            || block instanceof CompactLauncherBlock;
    }
}
