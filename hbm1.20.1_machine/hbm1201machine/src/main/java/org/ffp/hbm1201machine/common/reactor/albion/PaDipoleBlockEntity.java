package org.ffp.hbm1201machine.common.reactor.albion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityPADipole}: bends the beam. Three direction settings (below threshold, upper,
 * redstone override) select the exit face; a straight pass is treated as inline and keeps the
 * distance counter, a turn resets it. Coil speed and side-length minimums scale the power cost.
 */
public class PaDipoleBlockEntity extends PaBlockEntity {

    public static final long USAGE = 100_000L;

    private int dirLower;
    private int dirUpper;
    private int dirRedstone;
    private int threshold;

    public PaDipoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PA_DIPOLE.get(), pos, state, 2_500_000L, 2);
    }

    public int dirLower() {
        return dirLower;
    }

    public int dirUpper() {
        return dirUpper;
    }

    public int dirRedstone() {
        return dirRedstone;
    }

    public int threshold() {
        return threshold;
    }

    public void setDirLower(int dir) {
        this.dirLower = Math.floorMod(dir, 4);
        setChanged();
    }

    public void setDirUpper(int dir) {
        this.dirUpper = Math.floorMod(dir, 4);
        setChanged();
    }

    public void setDirRedstone(int dir) {
        this.dirRedstone = Math.floorMod(dir, 4);
        setChanged();
    }

    public void setThreshold(int threshold) {
        this.threshold = Mth.clamp(threshold, 0, 999_999_999);
        setChanged();
    }

    @Override
    public net.minecraft.world.inventory.MenuType<?> menuType() {
        return org.ffp.hbm1201machine.common.init.ModMenus.PA_DIPOLE.get();
    }

    @Override
    public boolean canParticleEnter(PaParticle particle, Direction dir, BlockPos pos) {
        return dir.getAxis().isHorizontal();
    }

    @Override
    public void onEnter(PaParticle particle, Direction dir) {
        PaCoilItem.Type type = coilType();
        Direction exitDir = getExitDir(particle);
        boolean inline = dir == exitDir;

        int mult = 1;
        if (type != null) {
            if (type.diMin() > particle.momentum) mult *= 10;
            if (type.diDistMin() > particle.distanceTraveled) mult *= 10;
            if (inline) mult = 1;
        }

        if (!isCool()) particle.crash(PaState.CRASH_NOCOOL);
        if (storedEnergy() < USAGE * mult) particle.crash(PaState.CRASH_NOPOWER);
        if (type == null) particle.crash(PaState.CRASH_NOCOIL);
        if (type != null && type.diMax() < particle.momentum && !inline) {
            particle.crash(PaState.CRASH_OVERSPEED);
        }
        if (particle.invalid) return;

        if (inline) {
            particle.addDistance(3);
        } else {
            particle.resetDistance();
        }
        consumeEnergy(USAGE * mult);
    }

    @Override
    public BlockPos getExitPos(PaParticle particle) {
        particle.dir = getExitDir(particle);
        return worldPosition.relative(particle.dir);
    }

    private Direction getExitDir(PaParticle particle) {
        int dit;
        if (particle.momentum < threshold) {
            dit = dirLower;
        } else if (hasRedstone()) {
            dit = dirRedstone;
        } else {
            dit = dirUpper;
        }
        return ditToDirection(dit);
    }

    private boolean hasRedstone() {
        return level != null && level.hasNeighborSignal(worldPosition);
    }

    @Nullable
    public static Direction ditToDirection(int dit) {
        if (dit == 1) return Direction.EAST;
        if (dit == 2) return Direction.SOUTH;
        if (dit == 3) return Direction.WEST;
        return Direction.NORTH;
    }

    public static String dirToName(int dir) {
        if (dir == 1) return "east";
        if (dir == 2) return "south";
        if (dir == 3) return "west";
        return "north";
    }

    public static int nameToDir(String name) {
        if ("north".equals(name)) return 0;
        if ("east".equals(name)) return 1;
        if ("south".equals(name)) return 2;
        if ("west".equals(name)) return 3;
        return -1;
    }

    @Override
    protected void machineTick() {
        sync();
    }

    @Override
    protected void saveMachine(CompoundTag tag) {
        tag.putInt("paDirLower", dirLower);
        tag.putInt("paDirUpper", dirUpper);
        tag.putInt("paDirRedstone", dirRedstone);
        tag.putInt("paThreshold", threshold);
    }

    @Override
    protected void loadMachine(CompoundTag tag) {
        dirLower = tag.getInt("paDirLower");
        dirUpper = tag.getInt("paDirUpper");
        dirRedstone = tag.getInt("paDirRedstone");
        threshold = tag.getInt("paThreshold");
    }

    @Override
    protected void writeClientState(CompoundTag tag) {
        tag.putInt("paDirLower", dirLower);
        tag.putInt("paDirUpper", dirUpper);
        tag.putInt("paDirRedstone", dirRedstone);
        tag.putInt("paThreshold", threshold);
    }
}
