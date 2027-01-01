package org.ffp.hbm1201machine.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.common.machine.AbstractMachineBlock;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Old {@code SoyuzLauncher.onBlockPlacedBy}: placing the launcher item builds the launch-pad
 * structure around the clicked base and leaves a struct core that converts into the launcher at
 * y+4 after its 20-tick validation. The ported launcher item uses this instead of the generic
 * 1179-cell slice placement check (which refused placement because the legs sit at the clicked
 * base and the full tower volume must be clear).
 */
public final class SoyuzLauncherStructure {

    private static final int[][] COMPONENT_BOXES = {
        {-6, 6, 3, 4, -6, 6},     // 13x2x13 component pad
        {-1, 1, 3, 4, -8, -7},    // front extension
        {-2, 2, 3, 4, 7, 9},      // back extension
        {-2, 2, 51, 51, 5, 9},    // high platform
        {-1, 1, 38, 38, -8, -6}   // second high platform
    };

    private static final int[][] CONCRETE_BOXES = {
        {3, 6, 0, 2, 3, 6},
        {-6, -3, 0, 2, 3, 6},
        {-6, -3, 0, 2, -6, -3},
        {3, 6, 0, 2, -6, -3}
    };

    private static final int[][] SMOOTH_BOXES = {
        {-1, 1, 0, 2, -8, -6},
        {-2, 2, 0, 2, 5, 9}
    };

    private static final int[][] SCAFFOLD_BOXES = {
        {-1, 1, 5, 50, 6, 8},
        {0, 0, 5, 37, -7, -7}
    };

    private SoyuzLauncherStructure() {
    }

    /** True when every structure cell is air or replaceable. */
    public static boolean canBuild(Level level, BlockPos base) {
        BlockState center = level.getBlockState(base);
        if (!center.isAir() && !center.canBeReplaced()) return false;
        return allReplaceable(level, base, COMPONENT_BOXES)
            && allReplaceable(level, base, CONCRETE_BOXES)
            && allReplaceable(level, base, SMOOTH_BOXES)
            && allReplaceable(level, base, SCAFFOLD_BOXES);
    }

    /** Fills the old launch-pad structure and places the struct core at {@code base}. */
    public static void build(Level level, BlockPos base) {
        Block component = org.ffp.hbm1201resource.common.init.ModBlocks.STRUCT_LAUNCHER.get();
        Block concrete = org.ffp.hbm1201resource.common.init.ModBlocks.CONCRETE.get();
        Block smooth = org.ffp.hbm1201resource.common.init.ModBlocks.CONCRETE_SMOOTH.get();
        Block scaffold = org.ffp.hbm1201resource.common.init.ModBlocks.STRUCT_SCAFFOLD.get();

        fill(level, base, COMPONENT_BOXES, component);
        fill(level, base, CONCRETE_BOXES, concrete);
        fill(level, base, SMOOTH_BOXES, smooth);
        fill(level, base, SCAFFOLD_BOXES, scaffold);

        Block core = ModBlocks.MACHINES.get("struct_soyuz_core").get();
        level.setBlockAndUpdate(base, core.defaultBlockState()
            .setValue(AbstractMachineBlock.FACING, Direction.SOUTH));
    }

    /** Block-item use path: validate, build, consume one item. */
    public static InteractionResult place(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos base = new BlockPlaceContext(context).getClickedPos();
        if (!level.isClientSide) {
            Player player = context.getPlayer();
            if (!canBuild(level, base)) {
                if (player != null) {
                    player.displayClientMessage(
                        Component.translatable("message.hbm1201machine.soyuz_space"), true);
                }
                return InteractionResult.FAIL;
            }
            build(level, base);
            ItemStack stack = context.getItemInHand();
            if (player == null || !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean allReplaceable(Level level, BlockPos base, int[][] boxes) {
        for (int[] box : boxes) {
            for (int x = box[0]; x <= box[1]; x++) {
                for (int y = box[2]; y <= box[3]; y++) {
                    for (int z = box[4]; z <= box[5]; z++) {
                        BlockState state = level.getBlockState(base.offset(x, y, z));
                        if (!state.isAir() && !state.canBeReplaced()) return false;
                    }
                }
            }
        }
        return true;
    }

    private static void fill(Level level, BlockPos base, int[][] boxes, Block block) {
        for (int[] box : boxes) {
            for (int x = box[0]; x <= box[1]; x++) {
                for (int y = box[2]; y <= box[3]; y++) {
                    for (int z = box[4]; z <= box[5]; z++) {
                        level.setBlockAndUpdate(base.offset(x, y, z), block.defaultBlockState());
                    }
                }
            }
        }
    }
}
