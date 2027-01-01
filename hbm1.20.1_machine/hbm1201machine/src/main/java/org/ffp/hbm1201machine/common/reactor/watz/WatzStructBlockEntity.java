package org.ffp.hbm1201machine.common.reactor.watz;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModBlocks;

import java.util.ArrayList;
import java.util.List;

/** Twenty-tick scan of the old Watz shell; converts it into the {@code watz} controller volume. */
public class WatzStructBlockEntity extends BlockEntity {

    private record Cell(int x, int y, int z, WatzBlock.Variant variant) {
    }

    public WatzStructBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WATZ_STRUCT.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % 20L != 0L) return;
        scanNow();
    }

    public boolean scanNow() {
        if (level == null || level.isClientSide) return false;
        List<Cell> cells = layout();

        Block element = ModBlocks.WATZ_ELEMENT.get();
        Block cooler = ModBlocks.WATZ_COOLER.get();
        Block end = ModBlocks.WATZ_END.get();
        for (Cell cell : cells) {
            BlockPos pos = worldPosition.offset(cell.x(), cell.y(), cell.z());
            if (!level.isLoaded(pos)) return false;
            BlockState state = level.getBlockState(pos);
            Block expected = element;
            if (cell.variant() == WatzBlock.Variant.COOLER) expected = cooler;
            if (cell.variant() == WatzBlock.Variant.END) expected = end;
            if (state.getBlock() != expected) return false;
        }

        Block watzBlock = ModBlocks.WATZ.get();
        List<BlockPos> shells = new ArrayList<>(cells.size());
        List<WatzBlock.Variant> variants = new ArrayList<>(cells.size());
        for (Cell cell : cells) {
            BlockPos pos = worldPosition.offset(cell.x(), cell.y(), cell.z());
            level.setBlock(pos, watzBlock.defaultBlockState()
                .setValue(WatzBlock.SHELL, true)
                .setValue(WatzBlock.VARIANT, cell.variant()), 3);
            if (level.getBlockEntity(pos) instanceof WatzShellBlockEntity shell) {
                shell.setCore(worldPosition);
            }
            shells.add(pos.immutable());
            variants.add(cell.variant());
        }
        level.setBlock(worldPosition, watzBlock.defaultBlockState()
            .setValue(WatzBlock.SHELL, false), 3);
        if (level.getBlockEntity(worldPosition) instanceof WatzBlockEntity watz) {
            watz.form(shells, variants);
            return true;
        }
        return false;
    }

    /** Selftest view of the layout: {@code {x, y, z, variantOrdinal}}. */
    public static int[][] layoutForTest() {
        List<Cell> cells = layout();
        int[][] result = new int[cells.size()][];
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            result[i] = new int[]{cell.x(), cell.y(), cell.z(), cell.variant().ordinal()};
        }
        return result;
    }

    /** Old {@code TileEntityWatzStruct} position list, translated to relative cells. */
    private static List<Cell> layout() {
        List<Cell> cells = new ArrayList<>();
        cells.add(new Cell(0, 1, 0, WatzBlock.Variant.COOLER));
        cells.add(new Cell(0, 2, 0, WatzBlock.Variant.COOLER));
        for (int y = 0; y < 3; y++) {
            int[][] elements = {
                {1, 0}, {2, 0}, {0, 1}, {0, 2}, {-1, 0}, {-2, 0}, {0, -1}, {0, -2},
                {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
            };
            for (int[] e : elements) {
                cells.add(new Cell(e[0], y, e[1], WatzBlock.Variant.ELEMENT));
            }
            int[][] coolers = {
                {2, 1}, {2, -1}, {1, 2}, {-1, 2}, {-2, 1}, {-2, -1}, {1, -2}, {-1, -2}
            };
            for (int[] c : coolers) {
                cells.add(new Cell(c[0], y, c[1], WatzBlock.Variant.COOLER));
            }
            for (int j = -1; j <= 1; j++) {
                cells.add(new Cell(3, y, j, WatzBlock.Variant.END));
                cells.add(new Cell(j, y, 3, WatzBlock.Variant.END));
                cells.add(new Cell(-3, y, j, WatzBlock.Variant.END));
                cells.add(new Cell(j, y, -3, WatzBlock.Variant.END));
            }
            cells.add(new Cell(2, y, 2, WatzBlock.Variant.END));
            cells.add(new Cell(2, y, -2, WatzBlock.Variant.END));
            cells.add(new Cell(-2, y, 2, WatzBlock.Variant.END));
            cells.add(new Cell(-2, y, -2, WatzBlock.Variant.END));
        }
        return cells;
    }
}
