package org.ffp.hbm1201nuclear.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.fireflytech.core.api.radiation.RadiationSystem;
import org.ffp.hbm1201nuclear.common.entity.SoliniumCloudEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Old {@code EntityNukeExplosionMK3} + {@code ExplosionSolinium}: The Blue Rinse.
 *
 * <p>Unlike every other warhead this is not a crater. The old spiral walked the full sphere and
 * called {@code ExplosionNukeGeneric.solinium} on every block:</p>
 * <ul>
 *   <li>grass/mycelium/waste earth/waste mycelium → dirt;</li>
 *   <li>cactus, coral, leaves, plants, sponge, vine, gourd and wood → air;</li>
 *   <li>everything else, including stone and ore, is untouched.</li>
 * </ul>
 *
 * <p>Damage is pure radiation, applied every tick while the spiral is running:
 * 15000 at the edge of the radius and 250000 at the centre (old
 * {@code ExplosionHurtUtil.doRadiation}). There is no fallout rain and no sellafield.</p>
 *
 * <p>The old entity also spawned {@code EntityCloudSolinium}, a cyan sphere that lived for
 * {@code radius} ticks and summoned lightning 200 blocks above the blast. This port spawns the
 * client-rendered {@link SoliniumCloudEntity} on the first tick; the cloud owns its own lifetime,
 * the sky lightning and the long-lived ground flames, so this class only has to finish the spiral
 * and the radiation.</p>
 */
public final class SoliniumBlast {

    private static final int BLAST_SPEED = 1024; // old BombConfig.blastSpeed
    private static final float RADIATION_EDGE = 15_000.0F;
    private static final float RADIATION_CENTRE = 250_000.0F;

    private final BlockPos centre;
    private final int radius;
    private int n;
    private int lastX;
    private int lastZ;
    private int speed;
    private boolean spiralDone;
    /** Transient: false after a reload, so the first tick respawns the visual cloud. */
    private boolean cloudSpawned;

    public SoliniumBlast(BlockPos centre, int radius) {
        this.centre = centre;
        this.radius = radius;
        this.speed = BLAST_SPEED;
    }

    public BlockPos centre() {
        return centre;
    }

    public int radius() {
        return radius;
    }

    /** Runs one tick; returns true when the spiral is done. The cloud outlives it on its own. */
    public boolean tick(ServerLevel level) {
        if (!cloudSpawned) {
            SoliniumCloudEntity.spawn(level, centre, radius);
            cloudSpawned = true;
        }
        if (!spiralDone) {
            speed++; // old onUpdate: speed += 1, then run that many spiral steps
            int limit = radius * radius * 4;
            for (int i = 0; i < speed; i++) {
                breakColumn(level, lastX, lastZ);
                advanceSpiral();
                if (n > limit) {
                    spiralDone = true;
                    break;
                }
            }
            applyRadiation(level);
        }
        return spiralDone;
    }

    /** Old {@code ExplosionSolinium#breakColumn}: one full vertical column of the sphere. */
    private void breakColumn(ServerLevel level, int dx, int dz) {
        int distSq = radius * radius - (dx * dx + dz * dz);
        if (distSq <= 0) return;
        int dist = (int) Math.sqrt(distSq);
        int x = centre.getX() + dx;
        int z = centre.getZ() + dz;
        // Do not force-generate terrain: the old explosion only touched loaded chunks.
        if (!level.hasChunk(x >> 4, z >> 4)) return;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = dist; y > -dist; y--) {
            pos.set(x, centre.getY() + y, z);
            if (level.isOutsideBuildHeight(pos)) continue;
            applySolinium(level, pos);
        }
    }

    /** Old {@code ExplosionNukeGeneric#solinium}: selective biological damage only. */
    public static void applySolinium(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block == Blocks.GRASS_BLOCK || block == Blocks.MYCELIUM
            || block == ModBlocks.WASTE_EARTH.get() || block == ModBlocks.WASTE_MYCELIUM.get()) {
            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
            return;
        }
        if (isWoodOrVegetation(state)) {
            // Flag 2: thousands of leaves/logs per tick must not cascade neighbour updates.
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /**
     * 1.20 replaced the old {@code Material} enum with tags. This is the tag equivalent of
     * {@code CACTUS/CORAL/LEAVES/PLANT/SPONGE/VINE/VEGETABLE/WOOD}.
     */
    private static boolean isWoodOrVegetation(BlockState state) {
        return state.is(BlockTags.LEAVES)
            || state.is(BlockTags.LOGS)
            || state.is(BlockTags.PLANKS)
            || state.is(BlockTags.SAPLINGS)
            || state.is(BlockTags.FLOWERS)
            || state.is(BlockTags.CROPS)
            || state.is(Blocks.CACTUS)
            || state.is(BlockTags.CORAL_PLANTS)
            || state.is(BlockTags.CORAL_BLOCKS)
            || state.is(BlockTags.WALL_CORALS)
            || state.is(BlockTags.REPLACEABLE_BY_TREES)
            || state.is(BlockTags.MINEABLE_WITH_AXE)
            || state.is(BlockTags.MINEABLE_WITH_HOE)
            || state.is(Blocks.VINE)
            || state.is(Blocks.SPONGE)
            || state.is(Blocks.WET_SPONGE)
            || state.is(Blocks.MELON)
            || state.is(Blocks.PUMPKIN)
            || state.is(Blocks.CARVED_PUMPKIN)
            || state.is(Blocks.JACK_O_LANTERN)
            || state.is(Blocks.BAMBOO)
            || state.is(Blocks.SUGAR_CANE)
            || state.is(Blocks.KELP)
            || state.is(Blocks.KELP_PLANT)
            || state.is(Blocks.SEAGRASS)
            || state.is(Blocks.TALL_SEAGRASS)
            || state.is(Blocks.LILY_PAD)
            || state.is(Blocks.MOSS_CARPET);
    }

    /** Old {@code ExplosionHurtUtil#doRadiation}: edge 15000, centre 250000, every tick. */
    private void applyRadiation(ServerLevel level) {
        double cx = centre.getX() + 0.5D;
        double cy = centre.getY() + 0.5D;
        double cz = centre.getZ() + 0.5D;
        AABB box = new AABB(cx - radius, cy - radius, cz - radius,
            cx + radius, cy + radius, cz + radius);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
            double dx = cx - entity.getX();
            double dy = cy - entity.getY();
            double dz = cz - entity.getZ();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist > radius) continue;
            double interpolation = 1.0D - dist / radius;
            RadiationSystem.addDose(entity,
                RADIATION_EDGE + (RADIATION_CENTRE - RADIATION_EDGE) * interpolation);
        }
    }

    /** Old {@code ExplosionSolinium#update} square spiral; copied verbatim. */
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
        tag.putInt("n", n);
        tag.putInt("lastX", lastX);
        tag.putInt("lastZ", lastZ);
        tag.putInt("speed", speed);
        tag.putBoolean("spiralDone", spiralDone);
        return tag;
    }

    public static SoliniumBlast load(CompoundTag tag) {
        SoliniumBlast blast = new SoliniumBlast(
            new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")),
            tag.getInt("radius"));
        blast.n = tag.getInt("n");
        blast.lastX = tag.getInt("lastX");
        blast.lastZ = tag.getInt("lastZ");
        blast.speed = Math.max(BLAST_SPEED, tag.getInt("speed"));
        blast.spiralDone = tag.getBoolean("spiralDone");
        return blast;
    }
}
