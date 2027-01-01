package org.ffp.hbm1201machine.common.blockentity;

import com.fireflytech.core.api.radar.IRadarCommandReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.block.LaunchPadRustedPartBlock;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

/**
 * Radar-facing half of a rusted-pad cell. The pad has no power/fluid ports, so this BE only
 * forwards commands and resolves the radar linker to the core.
 */
public class LaunchPadRustedPartBlockEntity
    extends net.minecraft.world.level.block.entity.BlockEntity
    implements IRadarCommandReceiver, RadarLinkablePart {

    public LaunchPadRustedPartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAUNCH_PAD_RUSTED_PART.get(), pos, state);
    }

    @Override
    public boolean sendCommandPosition(int x, int y, int z) {
        LaunchPadRustedBlockEntity master = master();
        return master != null && master.sendCommandPosition(x, y, z);
    }

    @Override
    public boolean sendCommandEntity(Entity target) {
        LaunchPadRustedBlockEntity master = master();
        return master != null && master.sendCommandEntity(target);
    }

    @Override
    public @Nullable BlockPos masterPos() {
        LaunchPadRustedBlockEntity master = master();
        return master == null ? null : master.getBlockPos();
    }

    @Nullable
    private LaunchPadRustedBlockEntity master() {
        if (level == null) return null;
        return LaunchPadRustedPartBlock.findMaster(level, worldPosition);
    }
}
