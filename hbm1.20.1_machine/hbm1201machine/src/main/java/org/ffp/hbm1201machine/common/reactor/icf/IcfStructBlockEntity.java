package org.ffp.hbm1201machine.common.reactor.icf;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Old {@code TileEntityICFStruct} adapted to the single-block ICF core: checks the hollow
 * 17x7x5 chamber (walls of {@code icf_component}, air inside) and converts the struct block into
 * the core at the front-face centre.
 */
public class IcfStructBlockEntity extends BlockEntity {

    public static final int LENGTH = 17;
    public static final int HALF_LENGTH = 8;
    public static final int WIDTH = 5;
    public static final int HALF_WIDTH = 2;
    public static final int HEIGHT = 7;
    public static final int HALF_HEIGHT = 3;

    public record Validation(int missing, int obstructed) {
        public boolean valid() {
            return missing <= 0 && obstructed <= 0;
        }
    }

    public IcfStructBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICF_STRUCT.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % 20L != 0L) return;
        if (validate().valid()) assemble();
    }

    /** Walks the chamber; the struct block occupies the front-face centre. */
    public Validation validate() {
        if (level == null) return new Validation(1, 0);
        BlockState state = getBlockState();
        if (!state.hasProperty(IcfStructBlock.FACING)) return new Validation(1, 0);
        Direction facing = state.getValue(IcfStructBlock.FACING);
        Direction back = facing.getOpposite();
        Direction right = facing.getClockWise();
        int missing = 0;
        int obstructed = 0;
        for (int depth = 0; depth < LENGTH; depth++) {
            for (int side = -HALF_WIDTH; side <= HALF_WIDTH; side++) {
                for (int height = -HALF_HEIGHT; height <= HALF_HEIGHT; height++) {
                    if (depth == 0 && side == 0 && height == 0) continue;
                    boolean wall = depth == 0 || depth == LENGTH - 1
                        || Math.abs(side) == HALF_WIDTH || Math.abs(height) == HALF_HEIGHT;
                    BlockPos pos = worldPosition.relative(back, depth)
                        .relative(right, side).above(height);
                    if (!level.isLoaded(pos)) {
                        if (wall) missing++;
                        continue;
                    }
                    BlockState at = level.getBlockState(pos);
                    if (wall) {
                        if (!isComponent(at.getBlock())) missing++;
                    } else if (!at.isAir()) {
                        obstructed++;
                    }
                }
            }
        }
        return new Validation(missing, obstructed);
    }

    private static boolean isComponent(net.minecraft.world.level.block.Block block) {
        return block == ModBlocks.ICF_COMPONENT.get()
            || block == ModBlocks.ICF_COMPONENT_VESSEL.get()
            || block == ModBlocks.ICF_COMPONENT_VESSEL_WELDED.get()
            || block == ModBlocks.ICF_COMPONENT_STRUCTURE.get()
            || block == ModBlocks.ICF_COMPONENT_STRUCTURE_BOLTED.get();
    }

    /** Replaces this block with the ICF core and fills the 17x7x5 body solid. */
    public boolean assemble() {
        if (level == null || level.isClientSide) return false;
        if (!validate().valid()) return false;
        BlockState state = getBlockState();
        if (!state.hasProperty(IcfStructBlock.FACING)) return false;
        Direction facing = state.getValue(IcfStructBlock.FACING);
        level.setBlockAndUpdate(worldPosition, ModBlocks.ICF.get().defaultBlockState());
        if (level.getBlockEntity(worldPosition) instanceof IcfBlockEntity core) {
            core.setChamber(worldPosition, facing);
        }
        Direction back = facing.getOpposite();
        Direction right = facing.getClockWise();
        for (int depth = 0; depth < LENGTH; depth++) {
            for (int side = -HALF_WIDTH; side <= HALF_WIDTH; side++) {
                for (int height = -HALF_HEIGHT; height <= HALF_HEIGHT; height++) {
                    if (depth == 0 && side == 0 && height == 0) continue;
                    BlockPos pos = worldPosition.relative(back, depth)
                        .relative(right, side).above(height);
                    level.setBlock(pos, ModBlocks.ICF_FILL.get().defaultBlockState(), 2);
                }
            }
        }
        return true;
    }
}
