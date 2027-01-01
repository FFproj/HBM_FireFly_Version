package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumn;
import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import com.fireflytech.core.api.rbmk.RbmkControlRod;
import com.fireflytech.core.api.rbmk.RbmkFuelRod;
import com.fireflytech.core.api.rbmk.RbmkInstrument;
import com.fireflytech.core.api.rbmk.RbmkReactor;
import com.fireflytech.core.api.rbmk.RbmkReactorSnapshot;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkReactors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import org.ffp.hbm1201machine.common.network.RbmkConsolePacket;
import org.ffp.hbm1201machine.common.menu.RbmkConsoleMenu;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Old-style RBMK console. It scans a 15x15 grid centred on the reactor (old {@code targetX/Y/Z}
 * plus {@code rescan}), keeps six status screens, a 60-sample flux history and the column
 * payloads the old GUI drew. Data is pushed to the open screen every ten ticks; the screen sends
 * control actions back through {@link org.ffp.hbm1201machine.common.network.RbmkConsoleControlPacket}.
 */
public class RbmkConsoleBlockEntity extends RbmkColumnBlockEntity
    implements RbmkInstrument, MenuProvider {

    public static final int HISTORY_SIZE = 60;
    public static final int GRID_WIDTH = 15;
    public static final int GRID_HEIGHT = 15;
    public static final int GRID_SIZE = GRID_WIDTH * GRID_HEIGHT;
    public static final int SCREEN_COUNT = 6;
    public static final int WORDS = (GRID_SIZE + 63) / 64;

    // Actions sent by RbmkConsoleControlPacket; the client screen and the packet both use these.
    public static final int ACTION_SET_LEVEL = 0;
    public static final int ACTION_ASSIGN_COLOR = 1;
    public static final int ACTION_TOGGLE_SCREEN = 2;
    public static final int ACTION_ASSIGN_SCREEN = 3;
    public static final int ACTION_SCRAM = 4;
    public static final int ACTION_COMPRESSOR = 5;

    @Nullable
    private RbmkReactorSnapshot snapshot;
    /** Old console {@code targetX/Y/Z}: set by the RBMK tool, overrides the auto centre. */
    @Nullable
    private BlockPos manualTarget;
    private final double[] fluxHistory = new double[HISTORY_SIZE];
    private int historyIndex;
    private int updateTicks;

    private final int[] screenTypes = new int[SCREEN_COUNT];
    private final long[][] screenColumns = new long[SCREEN_COUNT][WORDS];
    /** Old screen display values (average over the assigned columns) synced with the grid. */
    private final float[] screenValues = new float[SCREEN_COUNT];
    private final int[] screenCounts = new int[SCREEN_COUNT];
    /**
     * Packed 15x15 grid synced to the client for the 3D panel: type, heat, level, aux.
     * {@code level} is the extraction permille for control rods and the enrichment permille for
     * fuel; {@code aux} is the old console colour group for control rods (fuel leaves it at -1).
     * The old console drew the same data as heat bars plus fuel/control dots.
     */
    private final int[] syncedCells = new int[GRID_SIZE * 4];

    public RbmkConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        java.util.Arrays.fill(syncedCells, -1);
    }

    public int[] syncedCells() {
        return syncedCells;
    }

    /**
     * Bumped whenever the synced grid or the screen values change. The client renderer caches
     * layout derived from these (screen strings, widths) and only rebuilds on a new version;
     * the data itself arrives at the server's refresh rate, not once per frame.
     */
    private long visualVersion;

    public long visualVersion() {
        return visualVersion;
    }

    @Override
    public void update(RbmkReactorView view) {
        // Client-side there is no reactor to scan; running the refresh here would wipe the grid
        // and the screen values the server just sent, leaving the in-world screens blank.
        if (level == null || level.isClientSide) return;
        // Half the old ten-tick rate; the 60-sample history is a rolling record, not a timer.
        if (++updateTicks % 20 != 0) return;
        // No observer means nobody is drawing the model; skip the O(columns) grid rebuild.
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel
            && !hasNearbyPlayer(serverLevel)) {
            return;
        }
        refresh(view);
    }

    /** Forced refresh used by the self-tests and by callers that just changed the target. */
    public void refreshNow() {
        if (!(level instanceof net.minecraft.server.level.ServerLevel)) return;
        RbmkReactor own = RbmkReactors.find(level, worldPosition);
        refresh(own == null ? null : own.view());
    }

    private void refresh(@Nullable RbmkReactorView view) {
        if (level == null || level.isClientSide) return;
        // A console standing beside the reactor lives in its own instrument-only reactor;
        // sample the reactor actually shown instead of the one-column view.
        RbmkReactor target = targetReactor();
        RbmkReactorView source = target == null ? view : target.view();
        if (source != null) {
            fluxHistory[historyIndex] = source.totalFlux();
            historyIndex = (historyIndex + 1) % HISTORY_SIZE;
        }
        if (target != null) snapshot = target.snapshot();
        else if (view instanceof RbmkReactor reactor) snapshot = reactor.snapshot();
        refreshSyncedCells(target);
        syncToClients();
    }

    /**
     * The grid and the six screen values live in the block entity, and vanilla
     * only sends block-entity data on a block update. Without this the client renderer never
     * sees them: the in-world screens stay blank while the GUI (which has its own packet) shows
     * numbers. One update per refresh (~1 Hz, and only while a player is near) is cheap.
     */
    private int lastSyncHash;

    private void syncToClients() {
        if (level == null || level.isClientSide) return;
        int hash = 1;
        hash = hash * 31 + java.util.Arrays.hashCode(syncedCells);
        hash = hash * 31 + java.util.Arrays.hashCode(screenValues);
        hash = hash * 31 + java.util.Arrays.hashCode(screenCounts);
        hash = hash * 31 + java.util.Arrays.hashCode(screenTypes);
        for (long[] words : screenColumns) {
            hash = hash * 31 + java.util.Arrays.hashCode(words);
        }
        if (hash == lastSyncHash) return;
        lastSyncHash = hash;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Rebuild the packed grid the client renderer draws on the console model. */
    private void refreshSyncedCells(@Nullable RbmkReactor reactor) {
        java.util.Arrays.fill(syncedCells, -1);
        java.util.Arrays.fill(screenValues, 0.0F);
        java.util.Arrays.fill(screenCounts, 0);
        if (reactor == null) return;
        BlockPos origin = gridOrigin(reactor);
        double[] sums = new double[SCREEN_COUNT];
        for (RbmkColumn column : reactor.view().columns()) {
            if (column.kind() == RbmkColumnKind.INSTRUMENT) continue;
            RbmkConsoleColumnType type = RbmkConsoleColumnType.of(column);
            if (type == null) continue;
            BlockPos pos = column.pos();
            if (pos.getY() != origin.getY()) continue;
            int gx = pos.getX() - origin.getX();
            int gz = pos.getZ() - origin.getZ();
            if (gx < 0 || gx >= GRID_WIDTH || gz < 0 || gz >= GRID_HEIGHT) continue;
            int gridIndex = gz * GRID_WIDTH + gx;
            int index = gridIndex * 4;
            syncedCells[index] = type.ordinal();
            syncedCells[index + 1] = (int) Math.max(0.0D, Math.min(100_000.0D,
                column.heat()));
            if (column instanceof RbmkControlRod rod) {
                // Old console stored the control rod level (extraction), not the insertion.
                syncedCells[index + 2] = (int) Math.round((1.0D - rod.insertion()) * 1_000.0D);
                if (column instanceof RbmkControlRodBlockEntity control) {
                    syncedCells[index + 3] = control.color();
                }
            }
            if (column instanceof RbmkFuelRod rod) {
                syncedCells[index + 2] = (int) Math.round(
                    Math.max(0.0D, Math.min(1.0D, rod.enrichment())) * 1_000.0D);
            }
            for (int screen = 0; screen < SCREEN_COUNT; screen++) {
                RbmkConsoleScreenType screenType =
                    RbmkConsoleScreenType.byOrdinal(screenTypes[screen]);
                if (screenType == RbmkConsoleScreenType.NONE) continue;
                if (!hasScreenColumn(screen, gridIndex)) continue;
                Double value = screenValue(screenType, column);
                if (value == null || !Double.isFinite(value)) continue;
                sums[screen] += value;
                screenCounts[screen]++;
            }
        }
        for (int screen = 0; screen < SCREEN_COUNT; screen++) {
            screenValues[screen] = screenCounts[screen] == 0 ? 0.0F
                : (float) (sums[screen] / screenCounts[screen]);
        }
        visualVersion++;
    }

    private boolean hasScreenColumn(int screen, int gridIndex) {
        long[] words = screenColumns[screen];
        int word = gridIndex >>> 6;
        if (word < 0 || word >= words.length) return false;
        return (words[word] & (1L << (gridIndex & 63))) != 0L;
    }

    private static Double screenValue(RbmkConsoleScreenType screen, RbmkColumn column) {
        return switch (screen) {
            case COL_TEMP -> column.heat();
            case ROD_EXTRACTION -> column instanceof RbmkControlRod rod
                ? (1.0D - rod.insertion()) * 100.0D : null;
            case FUEL_DEPLETION -> column instanceof RbmkFuelRod rod
                ? (1.0D - rod.enrichment()) * 100.0D : null;
            case FUEL_POISON -> column instanceof RbmkFuelRod rod ? rod.poison() : null;
            case FUEL_TEMP -> column instanceof RbmkFuelRod rod ? rod.hullHeat() : null;
            case NONE -> null;
        };
    }

    public float screenValue(int screen) {
        return screen < 0 || screen >= SCREEN_COUNT ? 0.0F : screenValues[screen];
    }

    public int screenCount(int screen) {
        return screen < 0 || screen >= SCREEN_COUNT ? 0 : screenCounts[screen];
    }

    public int screenTypeOrdinal(int screen) {
        return screen < 0 || screen >= SCREEN_COUNT ? 0 : screenTypes[screen];
    }

    public @Nullable RbmkReactorSnapshot snapshot() {
        return snapshot;
    }

    /** Old {@code TileEntityRBMKConsole#setTarget}: centre the 15x15 grid on this position. */
    public void setTarget(BlockPos target) {
        manualTarget = target == null ? null : target.immutable();
        setChanged();
    }

    public @Nullable BlockPos target() {
        return manualTarget;
    }

    /** Oldest-to-newest flux sample; {@code index 0} is the oldest retained tick. */
    public double fluxHistoryAt(int index) {
        if (index < 0) index = 0;
        if (index >= HISTORY_SIZE) index = HISTORY_SIZE - 1;
        return fluxHistory[(historyIndex + index) % HISTORY_SIZE];
    }

    // --- console data -------------------------------------------------------------------------

    /**
     * The reactor this console should display. A console placed on the reactor layer is already
     * part of that reactor; a console placed beside/above it falls back to the nearest reactor
     * with non-instrument columns within sixteen blocks.
     */
    private @Nullable RbmkReactor targetReactor() {
        if (level == null) return null;
        if (manualTarget != null) {
            RbmkReactor bound = RbmkReactors.find(level, manualTarget);
            if (hasProcessColumns(bound)) return bound;
        }
        RbmkReactor own = RbmkReactors.find(level, worldPosition);
        if (hasProcessColumns(own)) return own;

        RbmkReactor best = null;
        double bestDistance = 16.0D * 16.0D;
        int bestColumns = -1;
        for (RbmkReactor candidate : RbmkReactors.reactors(level)) {
            if (!hasProcessColumns(candidate)) continue;
            BlockPos center = centerOf(candidate);
            double dx = center.getX() + 0.5D - (worldPosition.getX() + 0.5D);
            double dz = center.getZ() + 0.5D - (worldPosition.getZ() + 0.5D);
            double distance = dx * dx + dz * dz;
            int count = candidate.view().columnCount();
            if (distance < bestDistance
                || (distance == bestDistance && count > bestColumns)) {
                best = candidate;
                bestDistance = distance;
                bestColumns = count;
            }
        }
        if (best != null) return best;
        return own;
    }

    private static boolean hasProcessColumns(@Nullable RbmkReactor reactor) {
        if (reactor == null) return false;
        for (RbmkColumn column : reactor.view().columns()) {
            if (column.kind() != RbmkColumnKind.INSTRUMENT) return true;
        }
        return false;
    }

    private BlockPos centerOf(@Nullable RbmkReactor reactor) {
        if (manualTarget != null) return manualTarget;
        if (reactor == null) return worldPosition;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (RbmkColumn column : reactor.view().columns()) {
            if (column.kind() == RbmkColumnKind.INSTRUMENT) continue;
            BlockPos pos = column.pos();
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        if (minX == Integer.MAX_VALUE) return worldPosition;
        return new BlockPos(minX + (maxX - minX) / 2, minY + (maxY - minY) / 2,
            minZ + (maxZ - minZ) / 2);
    }

    /** Top-left grid position: centre minus seven in X/Z, same Y layer. */
    private BlockPos gridOrigin(@Nullable RbmkReactor reactor) {
        BlockPos center = centerOf(reactor);
        return new BlockPos(center.getX() - 7, center.getY(), center.getZ() - 7);
    }

    private static BlockPos gridPos(BlockPos origin, int index) {
        return new BlockPos(origin.getX() + index % GRID_WIDTH, origin.getY(),
            origin.getZ() + index / GRID_WIDTH);
    }

    /** Builds the packet the open screen consumes. Server thread only. */
    public RbmkConsolePacket buildPacket(int containerId) {
        RbmkReactor reactor = targetReactor();
        BlockPos origin = gridOrigin(reactor);
        List<RbmkConsoleCell> cells = new ArrayList<>();
        RbmkConsoleCell[] byIndex = new RbmkConsoleCell[GRID_SIZE];

        if (reactor != null) {
            for (RbmkColumn column : reactor.view().columns()) {
                if (column.kind() == RbmkColumnKind.INSTRUMENT) continue;
                RbmkConsoleColumnType type = RbmkConsoleColumnType.of(column);
                if (type == null) continue;
                BlockPos pos = column.pos();
                if (pos.getY() != origin.getY()) continue;
                int gx = pos.getX() - origin.getX();
                int gz = pos.getZ() - origin.getZ();
                if (gx < 0 || gx >= GRID_WIDTH || gz < 0 || gz >= GRID_HEIGHT) continue;
                int index = gz * GRID_WIDTH + gx;
                RbmkConsoleCell cell = cellOf(index, column, type);
                byIndex[index] = cell;
                cells.add(cell);
            }
        }

        float[] screenValues = new float[SCREEN_COUNT];
        int[] screenCounts = new int[SCREEN_COUNT];
        for (int screen = 0; screen < SCREEN_COUNT; screen++) {
            RbmkConsoleScreenType type =
                RbmkConsoleScreenType.byOrdinal(screenTypes[screen]);
            if (type == RbmkConsoleScreenType.NONE) continue;
            double sum = 0.0D;
            int count = 0;
            long[] words = screenColumns[screen];
            for (int word = 0; word < WORDS; word++) {
                long bits = words[word];
                while (bits != 0L) {
                    int bit = Long.numberOfTrailingZeros(bits);
                    bits &= bits - 1L;
                    int index = word * 64 + bit;
                    if (index >= GRID_SIZE) continue;
                    Double value = type.valueOf(byIndex[index]);
                    if (value == null || !Double.isFinite(value)) continue;
                    sum += value;
                    count++;
                }
            }
            screenCounts[screen] = count;
            screenValues[screen] = count == 0 ? 0.0F : (float) (sum / count);
        }

        int[] history = new int[HISTORY_SIZE];
        for (int i = 0; i < HISTORY_SIZE; i++) {
            double value = fluxHistoryAt(i) * 100.0D;
            history[i] = (int) Math.max(0.0D, Math.min(Integer.MAX_VALUE, value));
        }

        return new RbmkConsolePacket(containerId, cells, history, screenTypes.clone(),
            screenValues, screenCounts);
    }

    public static RbmkConsoleCell cellOf(int index, RbmkColumn column,
                                         RbmkConsoleColumnType type) {
        float level = 0.0F;
        int color = -1;
        if (column instanceof RbmkControlRod rod) {
            // Old console field is extraction: 0 = fully inserted, 1 = fully withdrawn.
            level = (float) (1.0D - rod.insertion());
            if (column instanceof RbmkControlRodBlockEntity control) color = control.color();
        }

        float enrichment = 0.0F;
        float xenon = 0.0F;
        float hullHeat = 0.0F;
        float coreHeat = 0.0F;
        float maxHullHeat = 0.0F;
        if (column instanceof RbmkFuelRod rod && rod.fuel() != null) {
            enrichment = (float) rod.enrichment();
            xenon = (float) rod.poison();
            hullHeat = (float) rod.hullHeat();
            coreHeat = (float) rod.coreHeat();
            maxHullHeat = (float) rod.fuel().meltingPoint();
        }

        int water = 0;
        int maxWater = 0;
        int steam = 0;
        int maxSteam = 0;
        int steamType = -1;
        if (column instanceof RbmkFluidColumnBlockEntity fluidColumn) {
            water = fluidColumn.feedTank().getAmount();
            maxWater = fluidColumn.feedTank().getCapacity();
            steam = fluidColumn.productTank().getAmount();
            maxSteam = fluidColumn.productTank().getCapacity();
            steamType = steamType(fluidColumn.productTank().getFluid());
        }

        return new RbmkConsoleCell(index, type.ordinal(), (float) column.heat(),
            (float) column.maxHeat(), level, color, enrichment, xenon, hullHeat, coreHeat,
            maxHullHeat, water, maxWater, steam, maxSteam, steamType, false,
            (float) Math.min(Float.MAX_VALUE, column.receivedFlux().quantity()));
    }

    private static int steamType(@Nullable Fluid fluid) {
        if (fluid == null) return -1;
        ResourceLocation key = BuiltInRegistries.FLUID.getKey(fluid);
        if (key == null) return -1;
        return switch (key.getPath()) {
            case "steam" -> 0;
            case "hotsteam" -> 1;
            case "superhotsteam" -> 2;
            case "ultrahotsteam" -> 3;
            default -> -1;
        };
    }

    // --- control actions ----------------------------------------------------------------------

    public boolean applyControl(int action, double level, int color, int screen,
                                long[] selection) {
        if (this.level == null || this.level.isClientSide) return false;
        RbmkReactor reactor = targetReactor();
        if (reactor == null) return false;
        long[] bits = selection;
        if (bits == null) bits = new long[WORDS];
        BlockPos origin = gridOrigin(reactor);

        switch (action) {
            case ACTION_SET_LEVEL -> {
                // Console level is extraction; the core stores insertion (the inverse).
                double insertion = 1.0D - clamp01(level);
                forEachSelected(bits, index -> {
                    RbmkColumn column = reactor.view().column(gridPos(origin, index));
                    // Old console only wrote manual rods; automatic rods keep their own target.
                    if (column instanceof RbmkControlRod rod
                        && !(column instanceof RbmkAutoControlRodBlockEntity)) {
                        rod.setTarget(insertion);
                    }
                });
            }
            case ACTION_ASSIGN_COLOR -> forEachSelected(bits, index -> {
                RbmkColumn column = reactor.view().column(gridPos(origin, index));
                if (column instanceof RbmkControlRodBlockEntity control
                    && !(control instanceof RbmkAutoControlRodBlockEntity)) {
                    control.setColor(color);
                }
            });
            case ACTION_TOGGLE_SCREEN -> {
                if (screen < 0 || screen >= SCREEN_COUNT) return false;
                RbmkConsoleScreenType current =
                    RbmkConsoleScreenType.byOrdinal(screenTypes[screen]);
                screenTypes[screen] = current.next().ordinal();
            }
            case ACTION_ASSIGN_SCREEN -> {
                if (screen < 0 || screen >= SCREEN_COUNT) return false;
                System.arraycopy(bits, 0, screenColumns[screen], 0,
                    Math.min(WORDS, bits.length));
            }
            case ACTION_SCRAM -> {
                reactor.scram();
                if (getLevel() != null) {
                    // Old pressAZ5: the shutdown horn, plus the AZ-5 cover servo.
                    getLevel().playSound(null, worldPosition,
                        org.ffp.hbm1201machine.common.init.ModSounds.SHUTDOWN.get(),
                        net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
                    getLevel().playSound(null, worldPosition,
                        org.ffp.hbm1201machine.common.init.ModSounds.RBMK_AZ5_COVER.get(),
                        net.minecraft.sounds.SoundSource.BLOCKS, 2.0F, 1.0F);
                }
            }
            case ACTION_COMPRESSOR -> forEachSelected(bits, index -> {
                RbmkColumn column = reactor.view().column(gridPos(origin, index));
                if (column instanceof RbmkBoilerBlockEntity boiler) boiler.cycleCompressor();
            });
            default -> {
                return false;
            }
        }
        // Screen assignment/type changes have to reach the client renderer too.
        syncToClients();
        return true;
    }

    private static void forEachSelected(long[] bits, java.util.function.IntConsumer consumer) {
        int limit = Math.min(WORDS, bits.length);
        for (int word = 0; word < limit; word++) {
            long value = bits[word];
            while (value != 0L) {
                int bit = Long.numberOfTrailingZeros(value);
                value &= value - 1L;
                int index = word * 64 + bit;
                if (index < GRID_SIZE) consumer.accept(index);
            }
        }
    }

    private static double clamp01(double value) {
        if (!Double.isFinite(value)) return 0.0D;
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    // --- persistence --------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putIntArray("rbmkConsoleCells", syncedCells);
        tag.putIntArray("rbmkScreenTypes", screenTypes);
        for (int i = 0; i < SCREEN_COUNT; i++) {
            tag.putFloat("rbmkScreenValue" + i, screenValues[i]);
            tag.putLongArray("rbmkScreen" + i, screenColumns[i]);
        }
        tag.putIntArray("rbmkScreenCounts", screenCounts);
        if (manualTarget != null) {
            tag.putInt("rbmkTargetX", manualTarget.getX());
            tag.putInt("rbmkTargetY", manualTarget.getY());
            tag.putInt("rbmkTargetZ", manualTarget.getZ());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        int[] types = tag.getIntArray("rbmkScreenTypes");
        for (int i = 0; i < SCREEN_COUNT; i++) {
            screenTypes[i] = i < types.length
                ? RbmkConsoleScreenType.byOrdinal(types[i]).ordinal() : 0;
            if (tag.contains("rbmkScreen" + i)) {
                long[] words = tag.getLongArray("rbmkScreen" + i);
                java.util.Arrays.fill(screenColumns[i], 0L);
                System.arraycopy(words, 0, screenColumns[i], 0,
                    Math.min(WORDS, words.length));
            }
        }
        manualTarget = tag.contains("rbmkTargetX")
            ? new BlockPos(tag.getInt("rbmkTargetX"), tag.getInt("rbmkTargetY"),
                tag.getInt("rbmkTargetZ"))
            : null;
        int[] cells = tag.getIntArray("rbmkConsoleCells");
        java.util.Arrays.fill(syncedCells, -1);
        System.arraycopy(cells, 0, syncedCells, 0,
            Math.min(cells.length, syncedCells.length));
        int[] counts = tag.getIntArray("rbmkScreenCounts");
        for (int i = 0; i < SCREEN_COUNT; i++) {
            screenValues[i] = tag.getFloat("rbmkScreenValue" + i);
            screenCounts[i] = i < counts.length ? counts[i] : 0;
        }
        visualVersion++;
    }

    @Nullable
    private AABB renderBounds;
    @Nullable
    private Direction renderBoundsFacing;

    /**
     * The desk spans 2x4x5 around the master. Without this override the frustum test uses the
     * master's single block, so the whole console vanishes as soon as the master leaves the
     * screen even though most of the model is still visible.
     */
    @Override
    public AABB getRenderBoundingBox() {
        Direction facing = getBlockState().hasProperty(RbmkInstrumentBlock.FACING)
            ? getBlockState().getValue(RbmkInstrumentBlock.FACING) : Direction.EAST;
        if (renderBounds == null || renderBoundsFacing != facing) {
            renderBounds = RbmkConsoleStructure.bounds(worldPosition, facing,
                RbmkConsoleStructure.CONSOLE_CELLS);
            renderBoundsFacing = facing;
        }
        return renderBounds;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_console");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkConsoleMenu(id, inventory, this);
    }
}
