package org.ffp.hbm1201nuclear.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.explosion.NukeDamage;
import org.ffp.hbm1201nuclear.common.entity.FleijaCloudEntity;

/**
 * Old {@code EntityNukeExplosionMK3} + {@code ExplosionFleija}: the F.L.E.I.J.A. warhead.
 *
 * <p>Unlike every other warhead this is a <b>perfect sphere</b>, not a crater. The old square
 * spiral walked every {@code (x, z)} inside the radius and, for each column, set every block from
 * {@code +sqrt(R²-x²-z²)} down to {@code -sqrt(R²-x²-z²)} to air:</p>
 *
 * <pre>{@code
 * int dist = radius2 - (x * x + z * z);
 * if (dist > 0) {
 *     dist = (int) Math.sqrt(dist);
 *     for (int y = dist; y > -dist; y--) world.setBlock(..., air);
 * }
 * }</pre>
 *
 * <p>Faithful details kept from 1.7.10:</p>
 * <ul>
 *   <li>{@code nlimit = 4R²} spiral steps;</li>
 *   <li>no hardness, resistance or blast-resistance check — bedrock is destroyed as well;</li>
 *   <li>the only old exemption was {@code DecoBlockAlt} (the undef statue), which the port has
 *       not implemented;</li>
 *   <li>{@code waste = false}: no fire, no sellafield, no radiation, no fallout;</li>
 *   <li>pacing from {@code EntityNukeExplosionMK3}: {@code speed} starts at
 *       {@code BombConfig.blastSpeed = 1024}, grows by one every tick and runs that many columns
 *       per tick. The port caps each tick at {@code nuke.msPerTick} (50 ms by default) so the
 *       ~523k block writes at R=50 cannot freeze the server; the sphere still finishes in a few
 *       ticks instead of the old ten.</li>
 * </ul>
 *
 * <p>Damage is the old {@code ExplosionNukeGeneric.dealDamage(2R)} every running tick, shared with
 * the scheduled crater through {@link NukeDamage}. The old cyan cloud, sky flash and per-tick
 * thunder are restored separately.</p>
 */
public final class FleijaBlast {

    /** Old {@code BombConfig.blastSpeed}. */
    private static final int BLAST_SPEED = 1024;

    private final BlockPos centre;
    private final int radius;
    private final int radiusSq;
    private final int nlimit;
    private final double entityDamage;

    private int n = 1;
    private int lastX;
    private int lastZ;
    private int speed = BLAST_SPEED;
    private boolean done;
    /** Transient: false after a reload, so the first tick respawns the visual cloud. */
    private boolean cloudSpawned;

    public FleijaBlast(BlockPos centre, int radius, double entityDamage) {
        this.centre = centre;
        this.radius = radius;
        this.radiusSq = radius * radius;
        this.nlimit = this.radiusSq * 4;
        this.entityDamage = entityDamage;
    }

    public BlockPos centre() {
        return centre;
    }

    public int radius() {
        return radius;
    }

    /** Runs one tick of the spiral; returns true when the sphere is complete. */
    public boolean tick(ServerLevel level) {
        if (done) return true;

        // Old NukeFleija spawned EntityCloudFleija in the same tick as the blast entity. The
        // cloud owns its own (shorter) lifetime; this flag is transient so a reload respawns it.
        if (!cloudSpawned) {
            FleijaCloudEntity.spawn(level, centre, radius);
            cloudSpawned = true;
        }

        long deadline = System.nanoTime() + Config.explosionMsPerTick * 1_000_000L;
        speed++; // old onUpdate: speed += 1, then run that many spiral steps
        for (int i = 0; i < speed; i++) {
            breakColumn(level, lastX, lastZ);
            advanceSpiral();
            if (n > nlimit) {
                done = true;
                break;
            }
            // The old entity had no budget. Cap the tick so a full-size sphere keeps its frame;
            // breaking only defers the remaining columns to the next tick, none are skipped.
            if (System.nanoTime() >= deadline) break;
        }

        if (!done) {
            // Old MK3: dealDamage(range * 2) after each running tick.
            NukeDamage.deal(level,
                centre.getX() + 0.5D, centre.getY() + 0.5D, centre.getZ() + 0.5D,
                radius * 2.0D, entityDamage);
        }
        return done;
    }

    /** Old {@code ExplosionFleija#breakColumn}: one full vertical column of the sphere. */
    private void breakColumn(ServerLevel level, int dx, int dz) {
        int distSq = radiusSq - (dx * dx + dz * dz);
        if (distSq <= 0) return;
        int dist = (int) Math.sqrt(distSq);

        int x = centre.getX() + dx;
        int z = centre.getZ() + dz;
        // Do not force-generate terrain: the old entity only had a chunk loader at the centre.
        if (!level.hasChunk(x >> 4, z >> 4)) return;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // Old loop: y = +dist down to > -dist (the bottom layer -dist is excluded).
        for (int y = dist; y > -dist; y--) {
            int worldY = centre.getY() + y;
            if (level.isOutsideBuildHeight(worldY)) continue;
            pos.set(x, worldY, z);
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            // Old setBlock(..., air): ignores hardness, resistance and block entities.
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /** Old {@code ExplosionFleija#update} square spiral; copied verbatim. */
    private void advanceSpiral() {
        int shell = (int) Math.floor((Math.sqrt(n) + 1) / 2);
        int shell2 = Math.max(shell * 2, 1);
        int leg = (int) Math.floor((n - (shell2 - 1) * (shell2 - 1)) / (double) shell2);
        int element = (n - (shell2 - 1) * (shell2 - 1)) - shell2 * leg - shell + 1;
        lastX = leg == 0 ? shell : leg == 1 ? -element : leg == 2 ? -shell : element;
        lastZ = leg == 0 ? element : leg == 1 ? shell : leg == 2 ? -element : -shell;
        n++;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", centre.getX());
        tag.putInt("y", centre.getY());
        tag.putInt("z", centre.getZ());
        tag.putInt("radius", radius);
        tag.putDouble("entityDamage", entityDamage);
        tag.putInt("n", n);
        tag.putInt("lastX", lastX);
        tag.putInt("lastZ", lastZ);
        tag.putInt("speed", speed);
        tag.putBoolean("done", done);
        return tag;
    }

    public static FleijaBlast load(CompoundTag tag) {
        FleijaBlast blast = new FleijaBlast(
            new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")),
            tag.getInt("radius"), tag.getDouble("entityDamage"));
        blast.n = tag.getInt("n");
        blast.lastX = tag.getInt("lastX");
        blast.lastZ = tag.getInt("lastZ");
        blast.speed = Math.max(BLAST_SPEED, tag.getInt("speed"));
        blast.done = tag.getBoolean("done");
        return blast;
    }
}
