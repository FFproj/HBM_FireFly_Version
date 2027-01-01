package org.ffp.hbm1201machine.common.turret;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.ror.IRORInfo;
import org.ffp.hbm1201machine.common.ror.IRORInteractive;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * Old {@code TileEntityTurretBaseArtillery}: long-range turrets that may skip the line-of-sight
 * test and accept queued map coordinates. Without LOS the reference only checked that the target
 * stands above the terrain surface ({@code worldHeight < posY + height}), which is what lets a
 * 5000-block HIMARS engage anything on the surface.
 *
 * <p>The coordinate queue mirrors {@code targetQueue}/{@code enqueueTarget}; in the reference the
 * queue was only consumed in manual mode and cleared in the automatic modes.</p>
 */
public abstract class AbstractArtilleryTurretBlockEntity extends AbstractTurretBlockEntity {

    /** Old {@code targetQueue}; transient like the reference (not saved to NBT). */
    private final Deque<Vec3> targetQueue = new ArrayDeque<>();
    private static final int MAX_QUEUED = 16;

    protected AbstractArtilleryTurretBlockEntity(BlockEntityType<?> type, BlockPos pos,
                                                 BlockState state, int energyCapacity,
                                                 int energyReceive) {
        super(type, pos, state, energyCapacity, energyReceive);
    }

    /** Old {@code doLOSCheck}; false means "bombard anything above the surface". */
    protected boolean doLOSCheck() {
        return true;
    }

    /** Whether the turret is in manual (queued-coordinate) mode. */
    protected boolean manualMode() {
        return false;
    }

    /** Old {@code enqueueTarget}: accepts a surface coordinate within the detector range. */
    @Override
    public boolean sendCommandPosition(int x, int y, int z) {
        if (this.level == null) return false;
        Vec3 point = new Vec3(x + 0.5D, y, z + 0.5D);
        if (point.distanceToSqr(turretPos()) > range() * range()) return false;
        if (this.targetQueue.size() >= MAX_QUEUED) {
            this.targetQueue.pollFirst();
        }
        this.targetQueue.addLast(point);
        return true;
    }

    /** Entity commands are ignored in manual mode; the queue is the only source there. */
    @Override
    public boolean sendCommandEntity(Entity entity) {
        if (manualMode()) return false;
        return super.sendCommandEntity(entity);
    }

    @Nullable
    protected Vec3 queuedPoint() {
        return this.targetQueue.peekFirst();
    }

    protected void popQueuedPoint() {
        this.targetQueue.pollFirst();
    }

    protected void clearQueue() {
        this.targetQueue.clear();
    }

    protected int queuedCount() {
        return this.targetQueue.size();
    }

    @Override
    protected boolean hasLineOfSight(Vec3 aim) {
        if (doLOSCheck()) return super.hasLineOfSight(aim);
        if (this.level == null) return false;
        BlockPos pos = BlockPos.containing(aim.x, aim.y, aim.z);
        int surface = this.level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ());
        return surface < pos.getY() + 1;
    }

    @Override
    public String[] getFunctionInfo() {
        String[] base = super.getFunctionInfo();
        String[] all = Arrays.copyOf(base, base.length + 2);
        all[base.length] = IRORInfo.PREFIX_FUNCTION + "enqueue" + IRORInteractive.NAME_SEPARATOR
            + "x" + IRORInteractive.PARAM_SEPARATOR + "y" + IRORInteractive.PARAM_SEPARATOR + "z";
        all[base.length + 1] = IRORInfo.PREFIX_VALUE + "queued";
        return all;
    }

    @Override
    public @Nullable String provideRORValue(String name) {
        if ((IRORInfo.PREFIX_VALUE + "queued").equals(name)) {
            return Integer.toString(targetQueue.size());
        }
        return super.provideRORValue(name);
    }

    /** Old {@code TileEntityTurretBaseArtillery.runRORFunction}: enqueue x!y!z (colon-separated). */
    @Override
    public @Nullable String runRORFunction(String name, String[] params) {
        super.runRORFunction(name, params);
        if ((IRORInfo.PREFIX_FUNCTION + "enqueue").equals(name) && params.length > 2) {
            int x = IRORInteractive.parseInt(params[0]);
            int y = IRORInteractive.parseInt(params[1]);
            int z = IRORInteractive.parseInt(params[2]);
            sendCommandPosition(x, y, z);
        }
        return null;
    }

    @Override
    public String debug() {
        return super.debug() + " queued=" + targetQueue.size() + " manual=" + manualMode();
    }
}
