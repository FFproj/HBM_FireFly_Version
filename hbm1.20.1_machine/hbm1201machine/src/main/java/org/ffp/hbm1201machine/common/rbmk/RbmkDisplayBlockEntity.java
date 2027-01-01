package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumn;
import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import com.fireflytech.core.api.rbmk.RbmkControlRod;
import com.fireflytech.core.api.rbmk.RbmkReactor;
import com.fireflytech.core.api.rbmk.RbmkReactors;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityRBMKDisplay}: a 7x7 projection around a tool-set target, rescanning every
 * ten ticks. The grid is drawn on the mini panel by the block-entity renderer (no GUI), exactly
 * like the old version.
 */
public class RbmkDisplayBlockEntity extends RbmkColumnBlockEntity {

    public static final int GRID = 7;
    public static final int CELLS = GRID * GRID;

    @Nullable
    private BlockPos target;
    private int rotation;
    @Nullable
    private RbmkConsoleCell[] cells = new RbmkConsoleCell[CELLS];

    public RbmkDisplayBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public void setTarget(@Nullable BlockPos value) {
        target = value == null ? null : value.immutable();
        setChanged();
        syncNow();
    }

    public @Nullable BlockPos target() {
        return target;
    }

    public void rotate() {
        rotation = (rotation + 1) % 4;
        rescan();
        setChanged();
        syncNow();
    }

    public int rotation() {
        return rotation;
    }

    public @Nullable RbmkConsoleCell cell(int index) {
        if (index < 0 || index >= CELLS) return null;
        return cells[index];
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            RbmkDisplayBlockEntity be) {
        if (level.isClientSide) return;
        if (level.getGameTime() % 10L != 0L) return;
        be.rescan();
        be.syncNow();
    }

    private void rescan() {
        if (level == null) return;
        BlockPos center = target;
        RbmkReactor reactor = center == null ? null : RbmkReactors.find(level, center);
        if (center == null) {
            RbmkReactor own = RbmkReactors.find(level, worldPosition);
            if (own != null && hasProcessColumns(own)) {
                center = centerOf(own);
                reactor = own;
            } else {
                center = worldPosition;
            }
        }
        java.util.Arrays.fill(cells, null);
        if (reactor == null) return;
        for (int index = 0; index < CELLS; index++) {
            int rx = getXFromIndex(index);
            int rz = getZFromIndex(index);
            BlockPos pos = center.offset(rx, 0, rz);
            RbmkColumn column = reactor.view().column(pos);
            if (column == null || column.kind() == RbmkColumnKind.INSTRUMENT) continue;
            RbmkConsoleColumnType type = RbmkConsoleColumnType.of(column);
            if (type == null) continue;
            cells[index] = RbmkConsoleBlockEntity.cellOf(index, column, type);
        }
    }

    private static boolean hasProcessColumns(RbmkReactor reactor) {
        for (RbmkColumn column : reactor.view().columns()) {
            if (column.kind() != RbmkColumnKind.INSTRUMENT) return true;
        }
        return false;
    }

    private static BlockPos centerOf(RbmkReactor reactor) {
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        int y = 0;
        boolean any = false;
        for (RbmkColumn column : reactor.view().columns()) {
            if (column.kind() == RbmkColumnKind.INSTRUMENT) continue;
            any = true;
            BlockPos pos = column.pos();
            minX = Math.min(minX, pos.getX());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxZ = Math.max(maxZ, pos.getZ());
            y = pos.getY();
        }
        if (!any) return BlockPos.ZERO;
        return new BlockPos(minX + (maxX - minX) / 2, y, minZ + (maxZ - minZ) / 2);
    }

    public int getXFromIndex(int index) {
        int i = index % GRID - 3;
        int j = index / GRID - 3;
        return switch (rotation) {
            case 1 -> -j;
            case 2 -> -i;
            case 3 -> j;
            default -> i;
        };
    }

    public int getZFromIndex(int index) {
        int i = index % GRID - 3;
        int j = index / GRID - 3;
        return switch (rotation) {
            case 1 -> i;
            case 2 -> -j;
            case 3 -> -i;
            default -> j;
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (target != null) {
            tag.putInt("rbmkDisplayX", target.getX());
            tag.putInt("rbmkDisplayY", target.getY());
            tag.putInt("rbmkDisplayZ", target.getZ());
        }
        tag.putInt("rbmkDisplayRotation", rotation);
        int[] packed = new int[CELLS * 5];
        for (int i = 0; i < CELLS; i++) {
            RbmkConsoleCell cell = cells[i];
            int base = i * 5;
            if (cell == null) {
                packed[base] = -1;
                continue;
            }
            packed[base] = cell.type();
            packed[base + 1] = (int) cell.heat();
            packed[base + 2] = (int) Math.round(cell.level() * 1000.0F);
            packed[base + 3] = cell.color();
            packed[base + 4] = (int) Math.round(cell.enrichment() * 1000.0F);
        }
        tag.putIntArray("rbmkDisplayCells", packed);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        target = tag.contains("rbmkDisplayX")
            ? new BlockPos(tag.getInt("rbmkDisplayX"), tag.getInt("rbmkDisplayY"),
                tag.getInt("rbmkDisplayZ"))
            : null;
        rotation = Math.floorMod(tag.getInt("rbmkDisplayRotation"), 4);
        java.util.Arrays.fill(cells, null);
        int[] packed = tag.getIntArray("rbmkDisplayCells");
        for (int i = 0; i < CELLS && i * 5 + 4 < packed.length; i++) {
            int base = i * 5;
            if (packed[base] < 0) continue;
            cells[i] = new RbmkConsoleCell(i, packed[base], packed[base + 1], 0.0F,
                packed[base + 2] / 1000.0F, packed[base + 3],
                packed[base + 4] / 1000.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                0, 0, 0, 0, -1, false, 0.0F);
        }
    }
}
