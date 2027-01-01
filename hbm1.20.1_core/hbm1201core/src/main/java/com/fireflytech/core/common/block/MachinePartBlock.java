package com.fireflytech.core.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import com.fireflytech.core.api.world.MultiblockOwner;
import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * A visible, player-placed structure block for a machine multiblock. Once the master
 * {@link MultiblockOwner} forms, this block's entity remembers the master position; breaking
 * a formed part deforms the whole machine through {@link MultiblockOwner#onPartBroken}. An
 * unformed part is an ordinary block that drops itself.
 */
public class MachinePartBlock extends BaseEntityBlock {

    public MachinePartBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(3.5F)
            .pushReaction(PushReaction.BLOCK) // pistons must not move a machine's footprint
            .noOcclusion()); // hollow-shell slice model must not hide the face of the block below/behind it
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachinePartBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        // Light-transparent, matching the old HBM BlockDummyable (isOpaqueCube() = false; old
        // machines rendered lit). An opaque part makes the light engine store 0 at its position;
        // every model face pointing at another machine cell then samples that 0
        // (ModelBlockRenderer samples pos.relative(quadDirection)) and renders as the "black veil".
        // Keep it 0 so the machine's own cells stay lit. Trade-off: no light shadow (old HBM had
        // none either). See 分析/07.
        return 0;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof MachinePartBlockEntity part && part.getMasterPos() != null) {
                BlockPos master = part.getMasterPos();
                if (level.isLoaded(master) && level.getBlockState(master).getBlock() instanceof MultiblockOwner owner) {
                    owner.onPartBroken(level, master, pos);
                }
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
