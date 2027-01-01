package org.ffp.hbm1201resource.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201resource.common.init.ModBlockEntities;

/**
 * 1090: old {@code TileEntityDroneWaypoint}. Stores the stand-off height (default 5, clamped
 * 1..15 by right-click/sneak-right-click, as the old block did). The {@code next} link and the
 * drone relay itself await the transport-drone network, which this port has not ported yet.
 */
public class DroneWaypointBlockEntity extends BlockEntity {

    public static final int DEFAULT_HEIGHT = 5;

    private int height = DEFAULT_HEIGHT;

    public DroneWaypointBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRONE_WAYPOINT.get(), pos, state);
    }

    public int height() {
        return height;
    }

    public void addHeight(int delta) {
        int next = Mth.clamp(height + delta, 1, 15);
        if (next != height) {
            height = next;
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("height", height);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        height = tag.contains("height") ? Mth.clamp(tag.getInt("height"), 1, 15)
            : DEFAULT_HEIGHT;
    }
}
