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
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * One of the eighty platform cells in the 9x9 deck around a {@link LaunchTableBlock}. Hidden
 * from the creative tab, no item, no block entity: the mast owns the whole platform. Unbreakable
 * so the platform can only be removed through its mast.
 */
public class LaunchTablePartBlock extends Block implements EntityBlock {

    public LaunchTablePartBlock() {
        super(Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .requiresCorrectToolForDrops()
            .sound(SoundType.METAL)
            .noLootTable());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new org.ffp.hbm1201machine.common.blockentity.LaunchTablePartBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        // The 9x9 deck is drawn by LaunchTableRenderer; keeping the cube model visible made its
        // top/side faces coplanar with launch_table_base.obj, which flickered (z-fighting).
        return RenderShape.INVISIBLE;
    }

    /** Old dummy blocks forward right-clicks to the master; scan the 9x9 deck for its BE. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            LaunchTableBlockEntity master = findMaster(level, pos);
            if (master != null) {
                NetworkHooks.openScreen(serverPlayer, master, master.getBlockPos());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static LaunchTableBlockEntity findMaster(Level level, BlockPos part) {
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockEntity be = level.getBlockEntity(part.offset(dx, 0, dz));
                if (be instanceof LaunchTableBlockEntity table) return table;
            }
        }
        return null;
    }

    /** Breaking any deck cell dismantles the whole launch table. */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state,
                                  Player player) {
        if (!level.isClientSide) {
            LaunchTableBlockEntity master = findMaster(level, pos);
            if (master != null) {
                LauncherDismantle.breakFromPart(level, master.getBlockPos(), player);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return Collections.emptyList();
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }
}
