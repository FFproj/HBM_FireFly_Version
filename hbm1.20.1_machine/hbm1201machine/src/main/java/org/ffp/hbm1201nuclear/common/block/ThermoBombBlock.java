package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.ffp.hbm1201nuclear.common.bomb.ThermoEffects;

/**
 * Old {@code BombThermo}: the endothermic/exothermic pair.
 *
 * <p>Both detonate with a 5-power vanilla blast. {@code therm_endo} then freezes the terrain
 * around it and encases nearby living entities in ice; {@code therm_exo} scorches the terrain and
 * sets everything on fire. A redstone pulse or a detonator fires either one.</p>
 */
public class ThermoBombBlock extends Block implements IBomb {

    private final boolean hot;

    public ThermoBombBlock(boolean hot) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 200.0F)
            .sound(SoundType.METAL));
        this.hot = hot;
    }

    public boolean hot() {
        return hot;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide || !level.hasNeighborSignal(pos)) return;
        explode(level, pos);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        level.removeBlock(pos, false);
        if (level instanceof ServerLevel server) {
            level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                5.0F, Level.ExplosionInteraction.TNT);
            if (hot) {
                ThermoEffects.scorch(server, pos, 15);
                ThermoEffects.ignite(server, pos, 20);
            } else {
                ThermoEffects.freeze(server, pos, 15);
                ThermoEffects.freezer(server, pos, 20);
            }
        }
        return BombReturnCode.DETONATED;
    }
}
