package org.ffp.hbm1201machine.common.blockentity;

import com.fireflytech.core.api.radar.IRadarCommandReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Deck cell of the launch table. The master sits in the middle of a 9x9 solid platform, so its
 * own block faces are all covered by platform cells; cables/pipes can only reach the deck edge.
 * This proxy forwards ENERGY/FLUID capabilities from any deck cell to the master, which is what
 * the old 32 {@code PortDef}s around the pad did. Radar links clicked on a deck cell resolve to
 * the core and commands are forwarded there.
 */
public class LaunchTablePartBlockEntity extends BlockEntity
    implements IRadarCommandReceiver, RadarLinkablePart {

    public LaunchTablePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAUNCH_TABLE_PART.get(), pos, state);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        LaunchTableBlockEntity master = findMaster();
        if (master != null) {
            LazyOptional<T> provided = master.getCapability(cap, side);
            if (provided.isPresent()) return provided;
        }
        return super.getCapability(cap, side);
    }

    @Override
    public boolean sendCommandPosition(int x, int y, int z) {
        LaunchTableBlockEntity master = findMaster();
        return master != null && master.sendCommandPosition(x, y, z);
    }

    @Override
    public boolean sendCommandEntity(Entity target) {
        LaunchTableBlockEntity master = findMaster();
        return master != null && master.sendCommandEntity(target);
    }

    @Override
    public @Nullable BlockPos masterPos() {
        LaunchTableBlockEntity master = findMaster();
        return master == null ? null : master.getBlockPos();
    }

    @Nullable
    private LaunchTableBlockEntity findMaster() {
        if (level == null) return null;
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockEntity be = level.getBlockEntity(worldPosition.offset(dx, 0, dz));
                if (be instanceof LaunchTableBlockEntity table) return table;
            }
        }
        return null;
    }
}
