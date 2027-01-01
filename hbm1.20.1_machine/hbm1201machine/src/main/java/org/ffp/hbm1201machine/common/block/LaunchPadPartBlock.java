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
import org.ffp.hbm1201machine.common.blockentity.LaunchPadBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadPartBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/** Corner port / edge plate of the 3x3 silo pad. Unbreakable; the core removes them. */
public class LaunchPadPartBlock extends Block implements EntityBlock {

    private static final VoxelShape FULL = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape PLATE = Block.box(0.0D, 8.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    private final boolean port;
    /** True for the 9x9 large pad's cells, which sit up to four blocks away from the core. */
    private final boolean large;

    public LaunchPadPartBlock(boolean port) {
        this(port, false);
    }

    public LaunchPadPartBlock(boolean port, boolean large) {
        super(Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .requiresCorrectToolForDrops()
            .sound(SoundType.METAL)
            .noLootTable()
            .noOcclusion());
        this.port = port;
        this.large = large;
    }

    public boolean isPort() {
        return port;
    }

    public boolean isLarge() {
        return large;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LaunchPadPartBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return port || large ? FULL : PLATE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return port || large ? FULL : PLATE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            LaunchPadBlockEntity master = findMaster(level, pos);
            if (master != null) {
                NetworkHooks.openScreen(serverPlayer, master, master.getBlockPos());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Instance dispatch: large cells scan the 9x9 deck, small cells their 3x3 ring. */
    @Nullable
    public LaunchPadBlockEntity findMaster(Level level, BlockPos part) {
        return findMaster(level, part, large ? 4 : 1, large);
    }

    /** Small-pad cells: only the 3x3 ring, and never the 9x9 pad's core. */
    @Nullable
    public static LaunchPadBlockEntity findSmallMaster(Level level, BlockPos part) {
        return findMaster(level, part, 1, false);
    }

    /** Large-pad cells: up to four blocks out, and only a 9x9 pad's core. */
    @Nullable
    public static LaunchPadBlockEntity findLargeMaster(Level level, BlockPos part) {
        return findMaster(level, part, 4, true);
    }

    @Nullable
    private static LaunchPadBlockEntity findMaster(Level level, BlockPos part, int radius,
                                                   boolean large) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockEntity be = level.getBlockEntity(part.offset(dx, 0, dz));
                if (large) {
                    if (be instanceof org.ffp.hbm1201machine.common.blockentity
                        .LaunchPadLargeBlockEntity pad) {
                        return pad;
                    }
                } else if (be instanceof LaunchPadBlockEntity pad
                    && !(be instanceof org.ffp.hbm1201machine.common.blockentity
                        .LaunchPadLargeBlockEntity)) {
                    return pad;
                }
            }
        }
        return null;
    }

    /** Breaking any cell dismantles the whole pad, like a sliced machine's shell. */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state,
                                  Player player) {
        if (!level.isClientSide) {
            LaunchPadBlockEntity master = findMaster(level, pos);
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
