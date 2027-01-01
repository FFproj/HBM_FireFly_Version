package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import org.ffp.hbm1201nuclear.common.blockentity.LandmineBlockEntity;
import org.ffp.hbm1201nuclear.common.bomb.LandmineSpec;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Old {@code Landmine}: a thin placed mine that primes itself once nobody is near and detonates
 * when any living entity steps into its trigger box.
 *
 * <p>Disarming uses the old rule: right-click with the defuser item removes the mine safely and
 * drops it, while breaking it by any other means detonates it. The old {@code safeMode} static
 * flag is replaced by removing the block before the blast.</p>
 */
public class LandmineBlock extends BaseEntityBlock implements IBomb {

    private final LandmineSpec spec;

    public LandmineBlock(LandmineSpec spec) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(1.0F, 0.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .noLootTable()
            .isViewBlocking((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false));
        this.spec = spec;
        registerDefaultState(stateDefinition.any());
    }

    public LandmineSpec spec() {
        return spec;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return spec.shape();
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return spec.shape();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LandmineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof LandmineBlockEntity mine) {
                LandmineBlockEntity.tick(tickLevel, pos, tickState, mine);
            }
        };
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        return canSurvive(defaultBlockState(), context.getLevel(), pos)
            ? defaultBlockState() : null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean defuser = held.is(ModItems.DEFUSER.get()) || held.is(ModItems.DEFUSER_DESH.get());
        if (!defuser) return InteractionResult.PASS;
        if (!level.isClientSide) {
            remove(level, pos, player, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide) return;
        if (level.hasNeighborSignal(pos)) {
            explode(level, pos);
            return;
        }
        if (!canSurvive(state, level, pos)) {
            // Old: losing the floor detonates the mine.
            explode(level, pos);
        }
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Old onBlockDestroyedByPlayer: breaking the mine by hand detonates it.
        if (!level.isClientSide) {
            explode(level, pos);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        remove(level, pos, null, false);
        blast(level, pos);
        return BombReturnCode.DETONATED;
    }

    /** Removes the block without re-entering the explosion path and optionally drops the mine. */
    private void remove(Level level, BlockPos pos, Player player, boolean drop) {
        if (player != null) {
            level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.6F);
        }
        level.removeBlock(pos, false);
        if (drop) {
            Block.popResource(level, pos, new ItemStack(this));
        }
    }

    private void blast(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) return;
        ExplosionSpec blastSpec = switch (this.spec.style()) {
            case AP -> ExplosionSpec.builder(ExplosionType.STANDARD)
                .radius(this.spec.blastRadius())
                .crater(false)
                .fire(false)
                .radiation(0.0F)
                .entityDamage(this.spec.entityDamage())
                .build();
            case HE -> ExplosionSpec.builder(ExplosionType.STANDARD)
                .radius(this.spec.blastRadius())
                .crater(true)
                .fire(false)
                .radiation(0.0F)
                .entityDamage(this.spec.entityDamage())
                .build();
            case SHRAP -> ExplosionSpec.builder(ExplosionType.STANDARD)
                .radius(this.spec.blastRadius())
                .crater(false)
                .fire(false)
                .radiation(0.0F)
                .entityDamage(this.spec.entityDamage())
                .build();
            case FAT -> ExplosionSpec.builder(ExplosionType.NUKE)
                .radius(this.spec.blastRadius())
                .radiation(15.0F)
                .entityDamage(this.spec.entityDamage())
                .build();
            case NAVAL -> ExplosionSpec.builder(ExplosionType.STANDARD)
                .radius(this.spec.blastRadius())
                .crater(false)
                .fire(false)
                .radiation(0.0F)
                .entityDamage(this.spec.entityDamage())
                .build();
        };
        // The engine only calls the vanilla explosion (particles + sound) when a crater is
        // carved. AP/shrapnel/naval are damage-only spheres, so they need their own bang.
        if (this.spec.style() == LandmineSpec.Style.AP
            || this.spec.style() == LandmineSpec.Style.SHRAP
            || this.spec.style() == LandmineSpec.Style.NAVAL) {
            explosionEffects(server, pos, this.spec.blastRadius());
        }
        // Old shrapnel mine: 45 shower fragments and 5 radial ones on top of the damage sphere.
        if (this.spec.style() == LandmineSpec.Style.SHRAP) {
            double x = pos.getX() + 0.5D;
            double y = pos.getY() + 0.5D;
            double z = pos.getZ() + 0.5D;
            org.ffp.hbm1201nuclear.common.entity.ShrapnelEntity.shower(server, x, y, z,
                0.0D, 1.0D, 0.0D, 45, 0.2D);
            org.ffp.hbm1201nuclear.common.entity.ShrapnelEntity.burst(server, x, y, z, 5);
        }
        // Old naval mine: the blast only destroys water, never the terrain around it.
        if (this.spec.style() == LandmineSpec.Style.NAVAL) {
            waterBlast(server, pos, this.spec.blastRadius());
        }
        ExplosionEngine.detonateScheduled(server, pos, blastSpec);
    }

    /** Old {@code BlockAllocatorWater}: clear the surrounding water, keep every solid block. */
    private static void waterBlast(ServerLevel server, BlockPos center, float radius) {
        int r = Math.max(1, (int) radius);
        int r2 = r * r;
        int removed = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        outer:
        for (int dx = -r; dx < r; dx++) {
            for (int dy = -r; dy < r; dy++) {
                for (int dz = -r; dz < r; dz++) {
                    if (dx * dx + dy * dy + dz * dz >= r2) continue;
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!server.hasChunkAt(cursor)) continue;
                    var state = server.getBlockState(cursor);
                    if (!state.getFluidState().is(FluidTags.WATER)) continue;
                    server.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                    if (++removed >= 4096) break outer;
                }
            }
        }
        double x = center.getX() + 0.5D;
        double y = center.getY() + 0.5D;
        double z = center.getZ() + 0.5D;
        server.sendParticles(ParticleTypes.SPLASH, x, y + 1.0D, z,
            60, radius * 0.5D, radius * 0.25D, radius * 0.5D, 0.1D);
        // Old spawnFoam only ran when there was water above the mine.
        if (server.getBlockState(center.above()).getFluidState().is(FluidTags.WATER)) {
            server.sendParticles(ParticleTypes.BUBBLE, x, y + 1.5D, z, 40,
                radius * 0.4D, 1.0D, radius * 0.4D, 0.05D);
        }
    }

    private static void explosionEffects(ServerLevel server, BlockPos pos, float radius) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        server.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
            4.0F, 0.9F + server.random.nextFloat() * 0.2F);
        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0.0D, 0.0D, 0.0D,
            0.0D);
        int puffs = Math.max(4, Math.min(24, (int) (radius * 2.0F)));
        for (int i = 0; i < puffs; i++) {
            double dx = (server.random.nextDouble() - 0.5D) * radius;
            double dy = server.random.nextDouble() * radius * 0.5D;
            double dz = (server.random.nextDouble() - 0.5D) * radius;
            server.sendParticles(ParticleTypes.EXPLOSION, x + dx, y + dy, z + dz, 1,
                0.0D, 0.0D, 0.0D, 0.0D);
        }
    }
}
