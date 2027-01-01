package org.ffp.hbm1201machine.common.reactor.albion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/**
 * Old {@code TileEntityPASource}: consumes a particle pair plus 100k FE, then walks a virtual
 * particle down the accelerator line. The step count scales with its current momentum.
 */
public class PaSourceBlockEntity extends PaBlockEntity {

    public static final long USAGE = 100_000L;
    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_INPUT_A = 1;
    public static final int SLOT_INPUT_B = 2;
    public static final int SLOT_CONTAINER_A = 3;
    public static final int SLOT_CONTAINER_B = 4;

    public PaParticle particle;
    public PaState state = PaState.IDLE;
    public int lastSpeed;
    public int debugSpeed;

    public PaSourceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PA_SOURCE.get(), pos, state, 10_000_000L, 5);
    }

    public void updateState(PaState state) {
        this.state = state;
    }

    @Override
    public net.minecraft.world.inventory.MenuType<?> menuType() {
        return org.ffp.hbm1201machine.common.init.ModMenus.PA_SOURCE.get();
    }

    @Override
    protected void machineTick() {
        int steps = 1;
        if (this.particle != null) {
            steps = 1 + Mth.clamp(this.particle.momentum / 1_000, 0, 9);
        }

        for (int i = 0; i < steps; i++) {
            if (particle != null) {
                this.state = PaState.RUNNING;
                steppy();
                this.debugSpeed = particle.momentum;
                if (particle.invalid) this.particle = null;
            } else if (storedEnergy() >= USAGE
                && !inventory().getStackInSlot(SLOT_INPUT_A).isEmpty()
                && !inventory().getStackInSlot(SLOT_INPUT_B).isEmpty()) {
                tryRun();
                break;
            }
        }
        sync();
    }

    private void steppy() {
        Level level = this.level;
        if (level == null) return;
        if (!level.isLoaded(particle.pos)) {
            this.state = PaState.PAUSE_UNLOADED;
            return;
        }
        BlockEntity be = level.getBlockEntity(particle.pos);
        if (!(be instanceof PaMachine machine)) {
            particle.crash(PaState.CRASH_DERAIL);
            return;
        }
        if (machine.canParticleEnter(particle, particle.dir, particle.pos)) {
            machine.onEnter(particle, particle.dir);
            BlockPos exit = machine.getExitPos(particle);
            if (exit != null) particle.move(exit);
        } else {
            particle.crash(PaState.CRASH_CANNOT_ENTER);
        }
    }

    private void tryRun() {
        if (!isCool()) return;
        ItemStack inputA = inventory().getStackInSlot(SLOT_INPUT_A);
        ItemStack inputB = inventory().getStackInSlot(SLOT_INPUT_B);

        ItemStack containerA = inputA.getCraftingRemainingItem();
        ItemStack containerB = inputB.getCraftingRemainingItem();
        if (!containerA.isEmpty() && !inventory().getStackInSlot(SLOT_CONTAINER_A).isEmpty()) return;
        if (!containerB.isEmpty() && !inventory().getStackInSlot(SLOT_CONTAINER_B).isEmpty()) return;
        if (!containerA.isEmpty()) {
            inventory().setStackInSlot(SLOT_CONTAINER_A, containerA.copy());
        }
        if (!containerB.isEmpty()) {
            inventory().setStackInSlot(SLOT_CONTAINER_B, containerB.copy());
        }

        consumeEnergy(USAGE);
        Direction dir = beamDir();
        this.particle = new PaParticle(this, worldPosition.relative(dir), dir,
            inputA.copy(), inputB.copy());
        inventory().setStackInSlot(SLOT_INPUT_A, ItemStack.EMPTY);
        inventory().setStackInSlot(SLOT_INPUT_B, ItemStack.EMPTY);
        setChanged();
    }

    @Override
    public boolean canParticleEnter(PaParticle particle, Direction dir, BlockPos pos) {
        return false;
    }

    @Override
    public void onEnter(PaParticle particle, Direction dir) {
    }

    @Override
    public BlockPos getExitPos(PaParticle particle) {
        return null;
    }

    // --- persistence ---------------------------------------------------------------------------

    @Override
    protected void saveMachine(CompoundTag tag) {
        tag.putByte("paState", (byte) state.ordinal());
        tag.putInt("paLastSpeed", lastSpeed);
        if (particle != null) {
            CompoundTag particleTag = new CompoundTag();
            particleTag.putLong("pos", particle.pos.asLong());
            particleTag.putString("dir", particle.dir.getName());
            particleTag.putInt("momentum", particle.momentum);
            particleTag.putInt("defocus", particle.defocus);
            particleTag.putInt("dist", particle.distanceTraveled);
            particleTag.put("input1", particle.input1.save(new CompoundTag()));
            particleTag.put("input2", particle.input2.save(new CompoundTag()));
            tag.put("paParticle", particleTag);
        }
    }

    @Override
    protected void loadMachine(CompoundTag tag) {
        if (tag.contains("paState")) {
            int ordinal = tag.getByte("paState");
            PaState[] values = PaState.values();
            if (ordinal >= 0 && ordinal < values.length) state = values[ordinal];
        }
        lastSpeed = tag.getInt("paLastSpeed");
        if (!tag.contains("paParticle")) {
            particle = null;
            return;
        }
        CompoundTag particleTag = tag.getCompound("paParticle");
        Direction dir = Direction.byName(particleTag.getString("dir"));
        if (dir == null) dir = Direction.NORTH;
        ItemStack input1 = ItemStack.of(particleTag.getCompound("input1"));
        ItemStack input2 = ItemStack.of(particleTag.getCompound("input2"));
        this.particle = new PaParticle(this, BlockPos.of(particleTag.getLong("pos")), dir,
            input1, input2);
        this.particle.momentum = particleTag.getInt("momentum");
        this.particle.defocus = particleTag.getInt("defocus");
        this.particle.distanceTraveled = particleTag.getInt("dist");
    }

    @Override
    protected void writeClientState(CompoundTag tag) {
        tag.putByte("paState", (byte) state.ordinal());
        tag.putInt("paLastSpeed", lastSpeed);
        tag.putInt("paDebugSpeed", debugSpeed);
        if (particle != null) {
            tag.putInt("paDefocus", particle.defocus);
        }
    }
}
