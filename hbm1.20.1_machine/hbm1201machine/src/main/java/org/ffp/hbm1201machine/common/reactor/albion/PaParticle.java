package org.ffp.hbm1201machine.common.reactor.albion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/**
 * Old {@code TileEntityPASource.Particle}: the virtual particle that walks the accelerator line.
 * It is not an entity; the source advances it one component at a time each tick.
 */
public final class PaParticle {

    public static final int MAX_DEFOCUS = 1000;

    private final PaSourceBlockEntity source;
    public BlockPos pos;
    public Direction dir;
    public int momentum;
    public int defocus;
    public int distanceTraveled;
    public boolean invalid;
    public ItemStack input1;
    public ItemStack input2;

    public PaParticle(PaSourceBlockEntity source, BlockPos pos, Direction dir,
                      ItemStack input1, ItemStack input2) {
        this.source = source;
        this.pos = pos;
        this.dir = dir;
        this.input1 = input1;
        this.input2 = input2;
    }

    public void crash(PaState state) {
        this.invalid = true;
        this.source.updateState(state);
    }

    public void move(BlockPos pos) {
        this.pos = pos;
        this.source.lastSpeed = this.momentum;
    }

    public void addDistance(int dist) {
        this.distanceTraveled += dist;
    }

    public void resetDistance() {
        this.distanceTraveled = 0;
    }

    public void defocus(int amount) {
        this.defocus += amount;
        if (this.defocus > MAX_DEFOCUS) crash(PaState.CRASH_DEFOCUS);
    }

    public void focus(int amount) {
        this.defocus -= amount;
        if (this.defocus < 0) this.defocus = 0;
    }
}
