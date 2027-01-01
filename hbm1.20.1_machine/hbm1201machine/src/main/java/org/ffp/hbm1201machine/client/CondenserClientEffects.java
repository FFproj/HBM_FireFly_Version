package org.ffp.hbm1201machine.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.client.render.state.MachineRenderStateCache;

/**
 * Client-only cloud particles for {@code machine_condenser_powered}. Kept out of the behaviour
 * class so dedicated servers never resolve client render classes.
 */
public final class CondenserClientEffects {

    private CondenserClientEffects() {}

    public static void tick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || !level.isClientSide) return;
        if (!MachineRenderStateCache.get(be.getBlockPos()).working()) return;
        if (level.getGameTime() % 4 != 0) return;

        BlockPos pos = be.getBlockPos();
        BlockState state = level.getBlockState(pos);
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 1.5D;
        double z = pos.getZ() + 0.5D;
        double dx = facing.getStepX() * 1.5D;
        double dz = facing.getStepZ() * 1.5D;
        double mx = facing.getStepX() * 0.1D;
        double mz = facing.getStepZ() * 0.1D;

        level.addParticle(ParticleTypes.CLOUD, x + dx, y, z + dz, mx, 0.0D, mz);
        level.addParticle(ParticleTypes.CLOUD, x - dx, y, z - dz, -mx, 0.0D, -mz);
    }
}
