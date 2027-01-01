package org.ffp.hbm1201nuclear.common.bomb;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Old {@code ExplosionThermo}: the terrain and entity effects of the thermobaric bombs.
 *
 * <p>{@code freeze}/{@code scorch} walk a sphere twice the stated strength (the old callers pass
 * 15, so the terrain radius is 30) and swap blocks along a fixed table. {@code freezer} encases
 * living entities within the radius in ice and applies the old debuffs; {@code ignite} sets them
 * on fire unless they wear the full asbestos suit.</p>
 */
public final class ThermoEffects {

    private ThermoEffects() {}

    // ------------------------------------------------------------------ terrain

    public static void freeze(ServerLevel level, BlockPos center, int strength) {
        int r = strength * 2;
        int r22 = r * r / 2;
        int spread = Math.max(1, r22 / 2);
        for (int dx = -r; dx < r; dx++) {
            for (int dy = -r; dy < r; dy++) {
                for (int dz = -r; dz < r; dz++) {
                    int d2 = dx * dx + dy * dy + dz * dz;
                    if (d2 >= r22 + level.random.nextInt(spread)) continue;
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.hasChunkAt(pos)) continue;
                    freezeDest(level, pos);
                }
            }
        }
    }

    private static void freezeDest(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        var block = state.getBlock();
        if (block == Blocks.WATER) {
            set(level, pos, Blocks.ICE.defaultBlockState());
        } else if (block == Blocks.LAVA) {
            set(level, pos, Blocks.OBSIDIAN.defaultBlockState());
        } else if (block == Blocks.STONE || block == Blocks.COBBLESTONE
            || block == Blocks.STONE_BRICKS) {
            set(level, pos, Blocks.PACKED_ICE.defaultBlockState());
        } else if (block == Blocks.GRASS_BLOCK) {
            set(level, pos, ModBlocks.FROZEN_GRASS.get().defaultBlockState());
        } else if (block == Blocks.DIRT) {
            set(level, pos, ModBlocks.FROZEN_DIRT.get().defaultBlockState());
        } else if (state.is(BlockTags.LOGS) || block == ModBlocks.WASTE_LOG.get()) {
            set(level, pos, ModBlocks.FROZEN_LOG.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, pillarAxis(state)));
        } else if (state.is(BlockTags.PLANKS) || block == ModBlocks.WASTE_PLANKS.get()) {
            set(level, pos, ModBlocks.FROZEN_PLANKS.get().defaultBlockState());
        } else if (state.is(BlockTags.LEAVES)) {
            set(level, pos, Blocks.SNOW.defaultBlockState());
        }
    }

    public static void scorch(ServerLevel level, BlockPos center, int strength) {
        int r = strength * 2;
        int r22 = r * r / 2;
        int spread = Math.max(1, r22 / 2);
        for (int dx = -r; dx < r; dx++) {
            for (int dy = -r; dy < r; dy++) {
                for (int dz = -r; dz < r; dz++) {
                    int d2 = dx * dx + dy * dy + dz * dz;
                    if (d2 >= r22 + level.random.nextInt(spread)) continue;
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.hasChunkAt(pos)) continue;
                    scorchDest(level, pos);
                }
            }
        }
    }

    private static void scorchDest(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        var block = state.getBlock();
        if (block == Blocks.GRASS_BLOCK || block == ModBlocks.FROZEN_GRASS.get()) {
            set(level, pos, Blocks.DIRT.defaultBlockState());
        } else if (block == Blocks.DIRT || block == ModBlocks.FROZEN_DIRT.get()) {
            set(level, pos, Blocks.NETHERRACK.defaultBlockState());
        } else if (block == Blocks.NETHERRACK) {
            set(level, pos, Blocks.LAVA.defaultBlockState());
        } else if (state.is(BlockTags.LOGS) || block == ModBlocks.FROZEN_LOG.get()) {
            set(level, pos, ModBlocks.WASTE_LOG.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, pillarAxis(state)));
        } else if (state.is(BlockTags.PLANKS) || block == ModBlocks.FROZEN_PLANKS.get()) {
            set(level, pos, ModBlocks.WASTE_PLANKS.get().defaultBlockState());
        } else if (block == Blocks.STONE || block == Blocks.COBBLESTONE
            || block == Blocks.STONE_BRICKS || block == Blocks.OBSIDIAN) {
            set(level, pos, Blocks.LAVA.defaultBlockState());
        } else if (state.is(BlockTags.LEAVES) || block == Blocks.WATER
            || block == Blocks.ICE) {
            set(level, pos, Blocks.AIR.defaultBlockState());
        } else if (block == Blocks.PACKED_ICE) {
            set(level, pos, Blocks.WATER.defaultBlockState());
        }
    }

    private static net.minecraft.core.Direction.Axis pillarAxis(BlockState state) {
        return state.hasProperty(BlockStateProperties.AXIS)
            ? state.getValue(BlockStateProperties.AXIS)
            : net.minecraft.core.Direction.Axis.Y;
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }

    // ------------------------------------------------------------------ entities

    /** Old {@code freezer}: ice box plus weakness/slowness/mining fatigue. */
    public static void freezer(ServerLevel level, BlockPos center, int radius) {
        double x = center.getX() + 0.5D;
        double y = center.getY() + 0.5D;
        double z = center.getZ() + 0.5D;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
            new net.minecraft.world.phys.AABB(x - radius, y - radius, z - radius,
                x + radius, y + radius, z + radius))) {
            if (entity instanceof Cat) continue;
            if (entity.distanceToSqr(x, y, z) > radius * radius) continue;
            int ex = entity.getBlockX();
            int ey = entity.getBlockY();
            int ez = entity.getBlockZ();
            for (int a = ex - 2; a < ex + 1; a++) {
                for (int b = ey; b < ey + 3; b++) {
                    for (int c = ez - 1; c < ez + 2; c++) {
                        BlockPos pos = new BlockPos(a, b, c);
                        if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) continue;
                        level.setBlock(pos, Blocks.ICE.defaultBlockState(), 2);
                    }
                }
            }
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 2 * 60 * 20, 4));
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90 * 20, 2));
            entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 3 * 60 * 20, 2));
        }
    }

    /** Old {@code setEntitiesOnFire}: 10 seconds on fire and weakness, asbestos suit immune. */
    public static void ignite(ServerLevel level, BlockPos center, int radius) {
        double x = center.getX() + 0.5D;
        double y = center.getY() + 0.5D;
        double z = center.getZ() + 0.5D;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
            new net.minecraft.world.phys.AABB(x - radius, y - radius, z - radius,
                x + radius, y + radius, z + radius))) {
            if (entity.distanceToSqr(x, y, z) > radius * radius) continue;
            if (entity instanceof Player player && isAsbestos(player)) continue;
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 15 * 20, 4));
            entity.setRemainingFireTicks(200);
        }
    }

    private static boolean isAsbestos(Player player) {
        return player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                .is(ModItems.ASBESTOS_SET.helmet().get())
            && player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
                .is(ModItems.ASBESTOS_SET.chest().get())
            && player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS)
                .is(ModItems.ASBESTOS_SET.legs().get())
            && player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET)
                .is(ModItems.ASBESTOS_SET.boots().get());
    }
}
