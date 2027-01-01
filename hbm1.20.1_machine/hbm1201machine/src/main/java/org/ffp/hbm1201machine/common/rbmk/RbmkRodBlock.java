package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import com.fireflytech.core.api.rbmk.RbmkMeltdownCause;
import com.fireflytech.core.api.rbmk.RbmkReactor;
import com.fireflytech.core.api.rbmk.RbmkReactorStatus;
import com.fireflytech.core.api.rbmk.RbmkReactors;
import com.fireflytech.core.api.rbmk.RbmkRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/** Fuel channel: one fuel-rod slot and the rod burn state. */
public class RbmkRodBlock extends RbmkColumnBlock {

    /** Old {@code RBMKRod#moderated}: the channel contains its own graphite. */
    private final boolean moderated;
    /** Old {@code RBMKRodReaSim}: eight-direction 0.75x flux spread at ReaSim range. */
    private final boolean reaSim;

    public RbmkRodBlock() {
        this(false, false);
    }

    public RbmkRodBlock(boolean moderated) {
        this(moderated, false);
    }

    public RbmkRodBlock(boolean moderated, boolean reaSim) {
        super(RbmkColumnKind.FUEL);
        this.moderated = moderated;
        this.reaSim = reaSim;
    }

    public boolean moderated() {
        return moderated;
    }

    public boolean reaSim() {
        return reaSim;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkFuelRodBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (tryToggleLid(level, pos, player, hand)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
            && level.getBlockEntity(pos) instanceof RbmkFuelRodBlockEntity rod) {
            NetworkHooks.openScreen(serverPlayer, rod,
                buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide
            && level.getBlockEntity(pos) instanceof RbmkFuelRodBlockEntity rod) {
            // Old TileEntityRBMKRod#invalidate: a hull at 1,500°C or above melts down when the
            // channel is broken instead of dropping a still-hot rod.
            if (tryMeltdownOnBreak(level, pos, rod)) return;
            rod.dropContents();
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * Runs the old "break a hot channel" meltdown. Returns true when the meltdown actually
     * applied; a disabled or cancelled meltdown leaves the caller to drop the rod normally.
     */
    public static boolean tryMeltdownOnBreak(Level level, BlockPos pos,
                                             RbmkFuelRodBlockEntity rod) {
        if (rod.hullHeat() < 1_500.0D) return false;
        if (RbmkRules.get(level).meltdownsDisabled()) return false;
        RbmkReactor reactor = RbmkReactors.find(level, pos);
        if (reactor == null) return false;
        reactor.meltdown(RbmkMeltdownCause.OVERHEAT);
        return reactor.view().status() == RbmkReactorStatus.MELTDOWN;
    }
}
