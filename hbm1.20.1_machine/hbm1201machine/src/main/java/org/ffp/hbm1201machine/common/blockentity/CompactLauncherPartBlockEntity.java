package org.ffp.hbm1201machine.common.blockentity;

import com.fireflytech.core.api.radar.IRadarCommandReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import org.ffp.hbm1201machine.common.block.CompactLauncherPartBlock;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Dummy BE of the compact launcher. Corner ports forward ENERGY/FLUID to the core (except from
 * the top); both port and plate dummies accept radar linkers and forward commands to the core.
 */
public class CompactLauncherPartBlockEntity extends BlockEntity
    implements IRadarCommandReceiver, RadarLinkablePart {

    public CompactLauncherPartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPACT_LAUNCHER_PART.get(), pos, state);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        // Null is the cable/pipe unsided fallback; keep it empty so the top-face rule holds.
        if (side == null || side == Direction.UP) return LazyOptional.empty();
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof CompactLauncherPartBlock part) || !part.isPort()) {
            return super.getCapability(cap, side);
        }
        CompactLauncherBlockEntity master = master();
        if (master != null) {
            LazyOptional<T> provided = master.getCapability(cap, side);
            if (provided.isPresent()) return provided;
        }
        return super.getCapability(cap, side);
    }

    @Override
    public boolean sendCommandPosition(int x, int y, int z) {
        CompactLauncherBlockEntity master = master();
        return master != null && master.sendCommandPosition(x, y, z);
    }

    @Override
    public boolean sendCommandEntity(Entity target) {
        CompactLauncherBlockEntity master = master();
        return master != null && master.sendCommandEntity(target);
    }

    @Override
    public @Nullable BlockPos masterPos() {
        CompactLauncherBlockEntity master = master();
        return master == null ? null : master.getBlockPos();
    }

    @Nullable
    private CompactLauncherBlockEntity master() {
        if (level == null) return null;
        return CompactLauncherPartBlock.findMaster(level, worldPosition);
    }
}
