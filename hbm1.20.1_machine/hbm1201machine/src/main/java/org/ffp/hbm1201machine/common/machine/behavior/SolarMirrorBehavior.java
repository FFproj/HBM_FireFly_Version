package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Heliostat mirror, ported from {@code TileEntitySolarMirror}. The mirror tool stores a target
 * (the boiler master + 1 in Y, as in 1.7.10). Every tick the mirror computes the sky light at its
 * top face; if it is daytime, the skylight is at least 12 and the target is a solar boiler, it
 * pushes {@code light - 11} heat into that boiler.
 *
 * <p>The old client-side beam rendering and mirror tilt are not ported; the static block model is
 * drawn in its default orientation.
 */
public final class SolarMirrorBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "solar_mirror";

    private int targetX;
    private int targetY;
    private int targetZ;
    private boolean on;
    private boolean dirty;
    private int cacheTimer;
    private int cachedSun;

    public boolean isOn() { return on; }

    public boolean hasTarget() {
        return targetX != 0 || targetY != 0 || targetZ != 0;
    }

    public void setTarget(int x, int y, int z) {
        targetX = x;
        targetY = y;
        targetZ = z;
        cacheTimer = 0;
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        BlockPos pos = be.getBlockPos();

        if (!hasTarget() || targetY < pos.getY()) {
            on = false;
            return;
        }

        if (cacheTimer-- <= 0) {
            cachedSun = computeSun(level, pos);
            cacheTimer = 10;
        }
        on = cachedSun > 0;
        if (!on) return;

        BlockPos target = new BlockPos(targetX, targetY - 1, targetZ);
        if (!level.isLoaded(target)) return;
        if (level.getBlockEntity(target) instanceof MachineBlockEntity boiler
            && boiler.behavior() instanceof SolarBoilerBehavior solar) {
            solar.addHeat(cachedSun);
        }
    }

    /** Old {@code savedLightValue(SKY) - skylightSubtracted - 11}, day/weather approximated. */
    private static int computeSun(Level level, BlockPos pos) {
        BlockPos top = pos.above();
        if (!level.canSeeSky(top)) return 0;
        if (!level.isDay()) return 0;
        int light = level.getBrightness(LightLayer.SKY, top);
        if (level.isRainingAt(top)) light -= 4;
        return Math.max(0, light - 11);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        String target = hasTarget()
            ? targetX + ", " + targetY + ", " + targetZ : "none";
        return List.of(
            "§7Target: §f" + target,
            "§7Sun: " + (on ? "§a" + cachedSun : "§8none"),
            "§7State: " + (on ? "§aReflecting" : "§8Idle"));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        if (on) return MachineStatusLine.of(MachineStatus.WORKING);
        return MachineStatusLine.of(hasTarget()
            ? MachineStatus.IDLE : MachineStatus.NO_INPUT);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.putInt("targetX", targetX);
        tag.putInt("targetY", targetY);
        tag.putInt("targetZ", targetZ);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        targetX = tag.getInt("targetX");
        targetY = tag.getInt("targetY");
        targetZ = tag.getInt("targetZ");
    }

    @Nullable
    public BlockPos target() {
        return hasTarget() ? new BlockPos(targetX, targetY, targetZ) : null;
    }
}
