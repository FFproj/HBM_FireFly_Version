package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumn;
import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import com.fireflytech.core.api.rbmk.RbmkReactor;
import com.fireflytech.core.api.rbmk.RbmkReactors;
import com.fireflytech.core.api.rbmk.RbmkRules;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One RBMK column block. Generic columns are passive (the core reactor manager owns the tick);
 * fuel/control/console subclasses open their GUI and add their own block entity.
 */
public class RbmkColumnBlock extends BaseEntityBlock {

    private final RbmkColumnKind kind;

    public RbmkColumnBlock(RbmkColumnKind kind) {
        super(Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
        this.kind = kind;
    }

    public RbmkColumnKind kind() {
        return kind;
    }

    /** Re-entry guard for tearing down a whole column stack from one break. */
    private static final Set<BlockPos> STACK_BREAKING = ConcurrentHashMap.newKeySet();

    /**
     * Old {@code BlockDummyable} columns were one item plus three extra cells. Multi-cell content
     * (consoles, autoloader) manages its own volume, so only plain columns stack on placement.
     */
    protected boolean stacksOnPlace() {
        return kind != RbmkColumnKind.INSTRUMENT && !(this instanceof RbmkAutoloaderBlock);
    }

    protected static int columnHeight(Level level) {
        return Math.max(1, Math.min(16, RbmkRules.get(level).columnHeight()));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (stacksOnPlace()) {
            int height = columnHeight(context.getLevel());
            for (int i = 1; i < height; i++) {
                BlockPos above = context.getClickedPos().above(i);
                if (!context.getLevel().isLoaded(above)) return null;
                if (!context.getLevel().getBlockState(above).canBeReplaced()) return null;
            }
        }
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !stacksOnPlace()) return;
        int height = columnHeight(level);
        for (int i = 1; i < height; i++) {
            BlockPos above = pos.above(i);
            if (!level.getBlockState(above).canBeReplaced()) break;
            level.setBlock(above, state, 3);
        }
    }

    /** Client only: the baked cap/inner quads depend on whether a column sits above. */
    static void refreshModelData(Level level, BlockPos pos) {
        if (!level.isClientSide) return;
        if (level.getBlockEntity(pos) instanceof RbmkColumnBlockEntity column) {
            column.requestModelDataUpdate();
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos,
                                net.minecraft.world.level.block.Block block,
                                BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        // A column added or removed directly above changes this cell's baked geometry.
        if (fromPos.getY() == pos.getY() + 1) refreshModelData(level, pos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && stacksOnPlace() && STACK_BREAKING.add(pos)) {
            try {
                List<BlockPos> connected = new ArrayList<>();
                for (int direction : new int[] {1, -1}) {
                    for (int i = 1; i < 16; i++) {
                        BlockPos next = pos.offset(0, direction * i, 0);
                        if (!level.getBlockState(next).is(this)) break;
                        connected.add(next);
                    }
                }
                // Drop the column's lid from the top cell (old dropLids behavior).
                BlockPos top = pos;
                for (BlockPos cell : connected) {
                    if (cell.getY() > top.getY()) top = cell;
                }
                if (!player.isCreative()
                    && level.getBlockEntity(top) instanceof RbmkColumnBlockEntity column
                    && column.hasLid()) {
                    boolean glass = column.hasGlassLid();
                    Block.popResource(level, top, new ItemStack(glass
                        ? org.ffp.hbm1201machine.common.init.ModItems.RBMK_LID_GLASS.get()
                        : org.ffp.hbm1201machine.common.init.ModItems.RBMK_LID.get()));
                }
                for (BlockPos cell : connected) {
                    if (!player.isCreative()) dropColumnContents(level, cell);
                    level.removeBlock(cell, false);
                }
                // The cell below the broken stack may now be the top of its own stack.
                refreshModelData(level, pos.below());
            } finally {
                STACK_BREAKING.remove(pos);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    private static void dropColumnContents(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof RbmkFuelRodBlockEntity rod) {
            rod.dropContents();
        } else if (level.getBlockEntity(pos) instanceof RbmkAutoloaderBlockEntity loader) {
            loader.dropContents();
        } else if (level.getBlockEntity(pos) instanceof RbmkStorageBlockEntity storage) {
            storage.dropContents();
        } else if (level.getBlockEntity(pos) instanceof RbmkOutgasserBlockEntity outgasser) {
            outgasser.dropContents();
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkColumnBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (tryToggleLid(level, pos, player, hand)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            RbmkReactor reactor = RbmkReactors.find(level, pos);
            RbmkColumn column = null;
            if (reactor != null) column = reactor.view().column(pos);
            if (column == null) {
                serverPlayer.displayClientMessage(Component.literal(
                    "RBMK column: not connected to a reactor"), false);
            } else {
                serverPlayer.displayClientMessage(Component.literal(
                    "RBMK " + column.kind().name().toLowerCase()
                        + "  heat=" + Math.round(column.heat())
                        + "  flux=" + String.format("%.2f", column.receivedFlux().quantity())
                        + "  columns=" + reactor.view().columnCount()), false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Shift-right-click with an empty hand removes the lid and drops it. All subclasses call this
     * before opening their own GUI so the same gesture works on every column.
     */
    protected static boolean tryToggleLid(Level level, BlockPos pos, Player player,
                                          InteractionHand hand) {
        if (!player.isShiftKeyDown() || !player.getItemInHand(hand).isEmpty()) return false;
        if (!(level.getBlockEntity(pos) instanceof RbmkColumnBlockEntity column)
            || !column.hasLid()) {
            return false;
        }
        boolean glass = column.hasGlassLid();
        column.setLid(false);
        if (!level.isClientSide) {
            net.minecraft.world.level.block.Block.popResource(level, pos,
                new net.minecraft.world.item.ItemStack(glass
                    ? org.ffp.hbm1201machine.common.init.ModItems.RBMK_LID_GLASS.get()
                    : org.ffp.hbm1201machine.common.init.ModItems.RBMK_LID.get()));
        }
        return true;
    }
}
