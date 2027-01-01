package org.ffp.hbm1201machine.common.reactor.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

import java.util.ArrayList;
import java.util.List;

/** Twenty-tick scan of the old torus layout; converts the shell into {@code fusion_torus}. */
public class FusionStructBlockEntity extends BlockEntity {

    public FusionStructBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUSION_STRUCT.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % 20L != 0L) return;
        scanNow();
    }

    /** Immediate scan, used by the tick and by the smoke selftest. */
    public boolean scanNow() {
        if (level == null || level.isClientSide) return false;

        List<FusionTorusLayout.Cell> cells = FusionTorusLayout.cells();
        List<BlockPos> shells = new ArrayList<>(cells.size());
        List<FusionComponentBlock.Variant> variants = new ArrayList<>(cells.size());
        net.minecraft.world.level.block.Block component =
            org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_COMPONENT.get();
        for (FusionTorusLayout.Cell cell : cells) {
            BlockPos pos = worldPosition.offset(cell.dx(), cell.dy(), cell.dz());
            if (!level.isLoaded(pos)) return false;
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() != component) return false;
            FusionComponentBlock.Variant expected = FusionTorusLayout.variantFor(cell.value());
            if (state.getValue(FusionComponentBlock.VARIANT) != expected) return false;
            shells.add(pos.immutable());
            variants.add(expected);
        }

        net.minecraft.world.level.block.Block torusBlock =
            org.ffp.hbm1201machine.common.init.ModBlocks.FUSION_TORUS.get();
        for (int i = 0; i < shells.size(); i++) {
            BlockPos pos = shells.get(i);
            level.setBlock(pos, torusBlock.defaultBlockState()
                .setValue(FusionTorusBlock.SHELL, true)
                .setValue(FusionTorusBlock.VARIANT, variants.get(i)), 3);
            if (level.getBlockEntity(pos) instanceof FusionShellBlockEntity shell) {
                shell.setCore(worldPosition);
            }
        }
        level.setBlock(worldPosition, torusBlock.defaultBlockState()
            .setValue(FusionTorusBlock.SHELL, false), 3);
        if (level.getBlockEntity(worldPosition) instanceof FusionTorusBlockEntity torus) {
            torus.form(shells);
            return true;
        }
        return false;
    }
}
