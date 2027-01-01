package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadRustedPartBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * One of the eight cells around {@link LaunchPadRustedBlock}. The four corners are full columns;
 * the four edge cells form the raised half-height deck, matching the old dummyable's collision
 * boxes. Unbreakable; the core removes them.
 */
public class LaunchPadRustedPartBlock extends Block implements EntityBlock {

    private static final VoxelShape FULL = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape PLATE = Block.box(0.0D, 8.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    private final boolean corner;

    public LaunchPadRustedPartBlock(boolean corner) {
        super(Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .requiresCorrectToolForDrops()
            .sound(SoundType.METAL)
            .noLootTable()
            .noOcclusion());
        this.corner = corner;
    }

    public boolean isCorner() {
        return corner;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LaunchPadRustedPartBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return corner ? FULL : PLATE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return corner ? FULL : PLATE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            LaunchPadRustedBlockEntity master = findMaster(level, pos);
            if (master != null) {
                NetworkHooks.openScreen(serverPlayer, master, master.getBlockPos());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    public static LaunchPadRustedBlockEntity findMaster(Level level, BlockPos part) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockEntity be = level.getBlockEntity(part.offset(dx, 0, dz));
                if (be instanceof LaunchPadRustedBlockEntity pad) return pad;
            }
        }
        return null;
    }

    /** Breaking any cell dismantles the whole rusted pad, like a sliced machine's shell. */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state,
                                  Player player) {
        if (!level.isClientSide) {
            LaunchPadRustedBlockEntity master = findMaster(level, pos);
            if (master != null) {
                LauncherDismantle.breakFromPart(level, master.getBlockPos(), player);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state,
                                    net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return Collections.emptyList();
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }
}
