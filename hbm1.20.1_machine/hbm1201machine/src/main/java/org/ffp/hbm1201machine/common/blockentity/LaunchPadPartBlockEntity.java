package org.ffp.hbm1201machine.common.blockentity;

import com.fireflytech.core.api.radar.IRadarCommandReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import org.ffp.hbm1201machine.common.block.LaunchPadPartBlock;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Port/plate BE: corner ports forward energy/fluid, all parts forward radar commands. */
public class LaunchPadPartBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity
    implements IRadarCommandReceiver, RadarLinkablePart {

    public LaunchPadPartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAUNCH_PAD_PART.get(), pos, state);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        if (side == null || side == Direction.UP || side == Direction.DOWN) {
            return LazyOptional.empty();
        }
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof LaunchPadPartBlock part) || !part.isPort()) {
            return super.getCapability(cap, side);
        }
        LaunchPadBlockEntity master = master();
        if (master != null) {
            LazyOptional<T> provided = master.getCapability(cap, side);
            if (provided.isPresent()) return provided;
        }
        return super.getCapability(cap, side);
    }

    @Override
    public boolean sendCommandPosition(int x, int y, int z) {
        LaunchPadBlockEntity master = master();
        return master != null && master.sendCommandPosition(x, y, z);
    }

    @Override
    public boolean sendCommandEntity(Entity target) {
        LaunchPadBlockEntity master = master();
        return master != null && master.sendCommandEntity(target);
    }

    @Override
    public @Nullable BlockPos masterPos() {
        LaunchPadBlockEntity master = master();
        return master == null ? null : master.getBlockPos();
    }

    @Nullable
    private LaunchPadBlockEntity master() {
        if (level == null) return null;
        // The 9x9 pad's cells sit up to four blocks out; the block knows which ring to scan.
        if (getBlockState().getBlock() instanceof LaunchPadPartBlock part) {
            return part.findMaster(level, worldPosition);
        }
        return LaunchPadPartBlock.findSmallMaster(level, worldPosition);
    }
}
