package org.ffp.hbm1201nuclear.common.bomb;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import org.ffp.hbm1201nuclear.common.explosion.WasteConversion;

/**
 * Old {@code BombMulti.igniteTestBomb}: one conventional blast plus whatever the two modifier
 * slots add.
 *
 * <pre>{@code
 * explosionValue = 8 + (slot2 bonus) + (slot5 bonus)
 * }</pre>
 *
 * <p>Modifier slots: gunpowder +1 power, TNT +4 power, explosive pellets +50 cluster
 * submunitions, red phosphorus +10 fire radius, poison powder +15 waste radius and the poison gas
 * cartridge +50 gas clouds. Each modifier only counts once per slot, and the two slots stack.</p>
 */
public final class MultiBombBlast {

    /** Old {@code BombMulti.explosionBaseValue}. */
    public static final float BASE_POWER = 8.0F;

    private MultiBombBlast() {}

    /** Old modifier ids, one per slot type. */
    public static final int NONE = 0;
    public static final int GUNPOWDER = 1;
    public static final int TNT = 2;
    public static final int CLUSTER = 3;
    public static final int FIRE = 4;
    public static final int POISON = 5;
    public static final int GAS = 6;

    /** Old {@code igniteTestBomb}; the caller has already validated the four TNT charges. */
    public static void explode(ServerLevel level, BlockPos pos, int type2, int type5) {
        float power = BASE_POWER;
        int cluster = 0;
        int fireRadius = 0;
        int poisonRadius = 0;
        int gasCloud = 0;

        switch (type2) {
            case GUNPOWDER -> power += 1.0F;
            case TNT -> power += 4.0F;
            case CLUSTER -> cluster += 50;
            case FIRE -> fireRadius += 10;
            case POISON -> poisonRadius += 15;
            case GAS -> gasCloud += 50;
            default -> { }
        }
        switch (type5) {
            case GUNPOWDER -> power += 1.0F;
            case TNT -> power += 4.0F;
            case CLUSTER -> cluster += 50;
            case FIRE -> fireRadius += 10;
            case POISON -> poisonRadius += 15;
            case GAS -> gasCloud += 50;
            default -> { }
        }

        // Old ExplosionLarge.explode(world, x, y, z, power, true, true, true): the vanilla
        // explosion itself already sets fire (isFlaming = true).
        ExplosionEngine.detonateScheduled(level, pos, ExplosionSpec.builder(ExplosionType.STANDARD)
            .radius(power)
            .crater(true)
            .fire(true)
            .radiation(0.0F)
            .build());

        if (cluster > 0) {
            MultiBombScheduler.cluster(level, pos, cluster);
        }
        if (fireRadius > 0) {
            igniteAllBlocks(level, pos, fireRadius);
        }
        if (poisonRadius > 0) {
            // Old ExplosionNukeGeneric.wasteNoSchrab: the waste pass without the schrabidium roll.
            WasteConversion.waste(level, pos, poisonRadius, false);
        }
        if (gasCloud > 0) {
            MultiBombScheduler.gas(level, pos, gasCloud);
        }
    }

    /**
     * Old {@code ExplosionChaos.igniteAllBlocks}: a sphere of fire on top of every solid block,
     * with roughly the same half-radius sphere test the old loop used.
     */
    public static void igniteAllBlocks(ServerLevel level, BlockPos pos, int radius) {
        int r2 = radius * radius;
        int limit = r2 / 2;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx < radius; dx++) {
            for (int dy = -radius; dy < radius; dy++) {
                for (int dz = -radius; dz < radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz >= limit) continue;
                    cursor.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    BlockState state = level.getBlockState(cursor);
                    if (state.isAir()) continue;
                    BlockPos above = cursor.above();
                    BlockState aboveState = level.getBlockState(above);
                    if (!aboveState.isAir() && !aboveState.is(Blocks.SNOW)) continue;
                    level.setBlockAndUpdate(above, Blocks.FIRE.defaultBlockState());
                }
            }
        }
    }
}
