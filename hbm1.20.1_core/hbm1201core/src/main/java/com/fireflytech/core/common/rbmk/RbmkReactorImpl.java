package com.fireflytech.core.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumn;
import com.fireflytech.core.api.rbmk.RbmkColumnSnapshot;
import com.fireflytech.core.api.rbmk.RbmkControlLogic;
import com.fireflytech.core.api.rbmk.RbmkControlRod;
import com.fireflytech.core.api.radiation.RadiationSystem;
import com.fireflytech.core.api.rbmk.RbmkEvents;
import com.fireflytech.core.api.rbmk.RbmkFlux;
import com.fireflytech.core.api.rbmk.RbmkFuelDefinition;
import com.fireflytech.core.api.rbmk.RbmkFuelRod;
import com.fireflytech.core.api.rbmk.RbmkHeatSink;
import com.fireflytech.core.api.rbmk.RbmkInstrument;
import com.fireflytech.core.api.rbmk.RbmkNeutronType;
import com.fireflytech.core.api.rbmk.RbmkMeltdownCause;
import com.fireflytech.core.api.rbmk.RbmkMeltdownContext;
import com.fireflytech.core.api.rbmk.RbmkReactor;
import com.fireflytech.core.api.rbmk.RbmkReactorSnapshot;
import com.fireflytech.core.api.rbmk.RbmkReactorStatus;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkReaSimBoiler;
import com.fireflytech.core.api.rbmk.RbmkRules;
import com.fireflytech.core.api.rbmk.RbmkTickContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Server-side reactor instance. R0 owns discovery, lifecycle, events, instruments and snapshots;
 * the flux/heat physics that fills these structures arrives in R1.
 */
final class RbmkReactorImpl implements RbmkReactor, RbmkReactorView {

    static final Comparator<RbmkColumn> COLUMN_ORDER = Comparator
        .comparingInt((RbmkColumn c) -> c.pos().getX())
        .thenComparingInt(c -> c.pos().getZ())
        .thenComparingInt(c -> c.pos().getY());

    /** Old ReaSim 8-way spread: one stream every 45 degrees around the fuel channel. */
    private static final int[][] REASIM_DIRECTIONS = {
        {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}
    };

    private final ServerLevel level;
    private final List<RbmkColumn> columns;
    private final Map<Long, List<RbmkColumn>> byXz = new LinkedHashMap<>();
    private final Map<Long, RbmkColumn> byPos = new HashMap<>();
    /** Every column in the level; neutron streams cross 4-connectivity gaps in the old mod. */
    private final Map<Long, RbmkColumn> worldColumns;
    private final List<RbmkControlRod> controlRods = new ArrayList<>();
    private final List<RbmkInstrument> instruments = new ArrayList<>();
    private final BlockPos min;
    private final BlockPos max;
    private final Runnable dirtyCallback;

    private volatile RbmkReactorStatus status = RbmkReactorStatus.ONLINE;
    private int reactorTick;

    RbmkReactorImpl(ServerLevel level, Collection<RbmkColumn> columns,
                    Map<Long, RbmkColumn> worldColumns, Runnable dirtyCallback) {
        this(level, columns, worldColumns, dirtyCallback, List.of());
    }

    RbmkReactorImpl(ServerLevel level, Collection<RbmkColumn> columns,
                    Map<Long, RbmkColumn> worldColumns, Runnable dirtyCallback,
                    Collection<RbmkColumn> instrumentColumns) {
        this.level = level;
        this.dirtyCallback = dirtyCallback;
        this.worldColumns = worldColumns == null ? Map.of() : worldColumns;
        this.columns = new ArrayList<>(columns);
        this.columns.sort(COLUMN_ORDER);

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (RbmkColumn column : this.columns) {
            BlockPos pos = column.pos();
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
            byXz.computeIfAbsent(xzKey(pos), key -> new ArrayList<>()).add(column);
            byPos.put(pos.asLong(), column);
            if (column instanceof RbmkControlRod rod) controlRods.add(rod);
        }
        if (instrumentColumns != null) {
            for (RbmkColumn column : instrumentColumns) {
                if (column instanceof RbmkInstrument instrument) instruments.add(instrument);
            }
        }
        this.min = this.columns.isEmpty() ? BlockPos.ZERO
            : new BlockPos(minX, minY, minZ);
        this.max = this.columns.isEmpty() ? BlockPos.ZERO
            : new BlockPos(maxX, maxY, maxZ);
        this.status = this.columns.isEmpty() ? RbmkReactorStatus.OFFLINE
            : RbmkReactorStatus.ONLINE;
    }

    private static long xzKey(BlockPos pos) {
        return ((long) pos.getX() << 32) ^ (pos.getZ() & 0xFFFFFFFFL);
    }

    /** Attaches an instrument that is not part of the process column graph (console, gauges). */
    void attachInstrument(RbmkColumn column) {
        if (column instanceof RbmkInstrument instrument && !instruments.contains(instrument)) {
            instruments.add(instrument);
        }
    }

    double distanceSqToCenter(BlockPos pos) {
        double cx = (min.getX() + max.getX() + 1) * 0.5D;
        double cz = (min.getZ() + max.getZ() + 1) * 0.5D;
        double dx = cx - (pos.getX() + 0.5D);
        double dz = cz - (pos.getZ() + 0.5D);
        return dx * dx + dz * dz;
    }

    // --- RbmkReactor ---------------------------------------------------------------------------

    @Override
    public RbmkReactorView view() {
        return this;
    }

    @Override
    public RbmkReactorSnapshot snapshot() {
        List<RbmkColumnSnapshot> snapshots = new ArrayList<>(columns.size());
        for (RbmkColumn column : columns) {
            snapshots.add(RbmkColumnSnapshot.of(column));
        }
        return new RbmkReactorSnapshot(min, max, snapshots, totalFlux(), totalHeat(), maxHeat(),
            fuelRodCount(), periodTicks(), status());
    }

    @Override
    public void markDirty() {
        if (dirtyCallback != null) dirtyCallback.run();
    }

    @Override
    public void meltdown(RbmkMeltdownCause cause) {
        if (status == RbmkReactorStatus.MELTDOWN) return;
        if (RbmkRules.get(level).meltdownsDisabled()) return;
        RbmkMeltdownCause effective = cause == null ? RbmkMeltdownCause.MANUAL : cause;
        RbmkEvents.Meltdown event = new RbmkEvents.Meltdown(this, effective);
        if (RbmkEvents.BUS.post(event)) return;
        status = RbmkReactorStatus.MELTDOWN;
        RbmkMeltdownContext context = new RbmkMeltdownContext(level, this, effective);
        // Snapshot the list: a callback may remove columns or unload chunks.
        for (RbmkColumn column : new ArrayList<>(columns)) {
            column.onMeltdown(context);
        }
        for (RbmkInstrument instrument : instruments) {
            instrument.update(this);
        }
        RbmkEvents.BUS.post(new RbmkEvents.MeltdownApplied(this, effective));
    }

    @Override
    public double insertion(int x, int z) {
        for (RbmkControlRod rod : controlRods) {
            if (rod.pos().getX() == x && rod.pos().getZ() == z) return rod.insertion();
        }
        return 0.0D;
    }

    @Override
    public boolean setInsertion(int x, int z, double value) {
        boolean found = false;
        double clamped = Math.max(0.0D, Math.min(1.0D, value));
        for (RbmkControlRod rod : controlRods) {
            if (rod.pos().getX() == x && rod.pos().getZ() == z) {
                rod.setInsertion(clamped);
                found = true;
            }
        }
        return found;
    }

    // --- RbmkReactorView -----------------------------------------------------------------------

    @Override
    public Level level() {
        return level;
    }

    @Override
    public BlockPos min() {
        return min;
    }

    @Override
    public BlockPos max() {
        return max;
    }

    @Override
    public Collection<RbmkColumn> columns() {
        return columns;
    }

    @Override
    public Collection<RbmkColumn> columnsAt(int x, int z) {
        List<RbmkColumn> list = byXz.get(((long) x << 32) ^ (z & 0xFFFFFFFFL));
        return list == null ? List.of() : list;
    }

    @Override
    public @Nullable RbmkColumn column(BlockPos pos) {
        return byPos.get(pos.asLong());
    }

    @Override
    public double totalFlux() {
        double total = 0.0D;
        for (RbmkColumn column : columns) total += column.receivedFlux().quantity();
        return total;
    }

    @Override
    public double totalHeat() {
        double total = 0.0D;
        for (RbmkColumn column : columns) total += Math.max(0.0D, column.heat());
        return total;
    }

    @Override
    public double maxHeat() {
        double max = 0.0D;
        for (RbmkColumn column : columns) max = Math.max(max, column.heat());
        return max;
    }

    @Override
    public double averageHeat() {
        return columns.isEmpty() ? 0.0D : totalHeat() / columns.size();
    }

    @Override
    public int columnCount() {
        return columns.size();
    }

    @Override
    public int fuelRodCount() {
        int count = 0;
        for (RbmkColumn column : columns) {
            if (column instanceof RbmkFuelRod) count++;
        }
        return count;
    }

    @Override
    public boolean critical() {
        return totalFlux() > 0.0D;
    }

    @Override
    public double periodTicks() {
        // R1 derives this from the flux history; the API is frozen now.
        return 0.0D;
    }

    @Override
    public RbmkReactorStatus status() {
        return status;
    }

    // --- simulation (R0 lifecycle; R1 fills in flux/heat) ---------------------------------------

    void tick(RbmkRules rules) {
        if (columns.isEmpty()) {
            status = RbmkReactorStatus.OFFLINE;
            return;
        }
        reactorTick++;
        RbmkTickContext context = new RbmkTickContext(level, level.getGameTime(), reactorTick,
            rules);

        if (RbmkEvents.BUS.post(new RbmkEvents.PreTick(this, context))) return;

        for (RbmkControlRod rod : controlRods) {
            RbmkControlLogic logic = rod.logic();
            if (logic != null) logic.tick(this, rod);
        }
        moveControlRods(rules);
        for (RbmkColumn column : columns) {
            column.onReactorTick(this, context);
        }
        for (RbmkInstrument instrument : instruments) {
            if (instrument instanceof RbmkColumn column) column.onReactorTick(this, context);
        }
        boolean melting = burnAndPropagate(rules);
        melting |= equalizeAndCool(rules);
        runReaSimBoilers(rules);
        runHeatSinks();
        for (RbmkInstrument instrument : instruments) {
            instrument.update(this);
        }
        if (melting) meltdown(RbmkMeltdownCause.OVERHEAT);

        if (status != RbmkReactorStatus.MELTDOWN) {
            status = critical() ? RbmkReactorStatus.CRITICAL : RbmkReactorStatus.ONLINE;
        }
        RbmkEvents.BUS.post(new RbmkEvents.PostTick(this, context));
    }

    /** Moves every control rod towards its target at {@code speed * controlSpeed} per tick. */
    private void moveControlRods(RbmkRules rules) {
        double speedMod = Math.max(0.0D, rules.controlSpeed());
        if (speedMod <= 0.0D) return;
        for (RbmkControlRod rod : controlRods) {
            if (!rod.hasPower()) continue;
            double speed = Math.max(0.0D, rod.speed()) * speedMod;
            if (speed <= 0.0D) continue;
            double current = rod.insertion();
            double target = Math.max(0.0D, Math.min(1.0D, rod.target()));
            if (current < target) rod.setInsertion(Math.min(target, current + speed));
            else if (current > target) rod.setInsertion(Math.max(target, current - speed));
        }
    }

    /**
     * R1 physics: burn every loaded fuel rod, clear the received-flux buffers, then propagate the
     * released streams in the four horizontal directions. Mirrors the old
     * {@code TileEntityRBMKRod} + {@code RBMKNeutronStream} split (burn first, streams after).
     *
     * @return true when a fuel hull exceeded its melting point
     */
    private boolean burnAndPropagate(RbmkRules rules) {
        Map<RbmkFuelRod, Double> outFlux = new LinkedHashMap<>();
        boolean melting = false;

        for (RbmkColumn column : columns) {
            if (!(column instanceof RbmkFuelRod rod) || !rod.hasFuel()) continue;
            RbmkFuelDefinition fuel = rod.fuel();
            if (fuel == null) continue;

            double inFlux = effectiveFlux(rod.receivedFlux(), fuel.splitsWith());
            double out = rod.burn(inFlux);
            rod.updateHeat(rules.fuelDiffusionMod());
            double provided = rod.provideHeat(column.heat());
            if (provided > 0.0D) column.addHeat(provided);
            if (rod.hullHeat() > fuel.meltingPoint()) melting = true;
            outFlux.put(rod, Double.isFinite(out) ? Math.max(0.0D, out) : 0.0D);
        }

        // One tick of flux per rod: the buffers now hold this tick's streams for the next burn.
        for (RbmkColumn column : columns) column.clearFlux();

        for (Map.Entry<RbmkFuelRod, Double> entry : outFlux.entrySet()) {
            RbmkFuelRod rod = entry.getKey();
            RbmkFuelDefinition fuel = rod.fuel();
            double quantity = entry.getValue();
            if (fuel == null || quantity <= 0.0D) continue;
            double ratio = switch (fuel.splitsInto()) {
                case FAST -> 1.0D;
                case ANY -> 0.5D;
                default -> 0.0D;
            };
            if (rod.reaSim()) {
                // Old TileEntityRBMKRodReaSim#spreadFlux: eight streams, 0.75x each, range 10.
                for (int[] direction : REASIM_DIRECTIONS) {
                    propagate(rod.pos(), direction[0], direction[1], quantity * 0.75D,
                        ratio, rules, rules.reaSimRange());
                }
            } else {
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    propagate(rod.pos(), direction.getStepX(), direction.getStepZ(), quantity,
                        ratio, rules, rules.fluxRange());
                }
            }
        }
        return melting;
    }

    /** Flux a fuel actually sees, weighted by its accepted neutron type (old {@code fluxFromType}). */
    private static double effectiveFlux(RbmkFlux flux, RbmkNeutronType type) {
        return switch (type) {
            case SLOW -> flux.slow() + flux.fast() * 0.5D;
            case FAST -> flux.fast() + flux.slow() * 0.3D;
            case ANY -> flux.quantity();
        };
    }

    /**
     * One old RBMK neutron stream in a single direction. Every column it meets modifies or stops
     * it; empty space does not attenuate it (the old column graph only contained RBMK columns).
     */
    private void propagate(BlockPos origin, int stepX, int stepZ, double quantity, double ratio,
                           RbmkRules rules, int range) {
        RbmkFlux flux = new RbmkFlux(quantity, ratio);
        if (flux.isEmpty()) return;
        for (int step = 1; step <= range; step++) {
            BlockPos pos = origin.offset(stepX * step, 0, stepZ * step);
            RbmkColumn target = worldColumns.get(pos.asLong());
            if (target == null) {
                // Old RBMKNeutronStream#getHits: a non-RBMK position is sampled over the
                // column height. Full blockage stops the stream, partial blockage attenuates it.
                int hits = blockedHits(pos, rules.columnHeight());
                if (hits >= rules.columnHeight()) return;
                if (hits > 0) {
                    flux = flux.scale(1.0D - (double) hits / rules.columnHeight());
                    if (flux.isEmpty()) return;
                }
                continue;
            }

            if (!target.hasLid()) {
                RadiationSystem.pulse(level, pos, flux.quantity() * 0.05D);
            }

            // Old RBMKNeutronStream moderates for a graphite column *or* any self-moderated
            // column (rbmk_rod_mod / rbmk_control_mod) before the column handles the stream.
            double moderation = clamp01(
                target.moderatorEfficiency() * rules.moderatorEfficiency());
            if (moderation > 0.0D) flux = flux.moderate(moderation);

            switch (target.kind()) {
                case REFLECTOR -> {
                    double efficiency = clamp01(
                        target.reflectorEfficiency() * rules.reflectorEfficiency());
                    RbmkColumn source = worldColumns.get(origin.asLong());
                    if (source != null && source.selfModerated()) {
                        // Old handler applies the graphite step again to a reflected stream
                        // whose origin rod is self-moderated.
                        flux = flux.moderate(clamp01(
                            source.moderatorEfficiency() * rules.moderatorEfficiency()));
                    }
                    if (source instanceof RbmkFuelRod rod && rod.hasFuel()
                        && efficiency > 0.0D) {
                        rod.receiveFlux(flux.scale(efficiency));
                    }
                    return;
                }
                case ABSORBER -> {
                    double efficiency = clamp01(
                        target.absorberEfficiency() * rules.absorberEfficiency());
                    double absorbed = flux.quantity() * efficiency;
                    if (absorbed > 0.0D) {
                        double conversion = target.absorberHeatConversion() > 0.0D
                            ? target.absorberHeatConversion() : rules.absorberHeatConversion();
                        target.addHeat(absorbed * conversion);
                    }
                    if (absorbed >= flux.quantity()) return;
                    flux = flux.scale((flux.quantity() - absorbed) / flux.quantity());
                }
                case CONTROL -> {
                    if (target instanceof RbmkControlRod rod) {
                        // Old getMult(): extraction + insertion surge. The surge is positive
                        // while driving a rod in, which is the classic RBMK accident behaviour.
                        double extraction = 1.0D
                            - clamp01(rod.insertion() * rod.absorption());
                        double multiplier = clamp01(extraction + rod.surge());
                        if (multiplier <= 0.0D) return;
                        flux = flux.scale(multiplier);
                    }
                }
                case FUEL -> {
                    if (target instanceof RbmkFuelRod rod && rod.hasFuel()) {
                        rod.receiveFlux(flux);
                        return;
                    }
                }
                case OUTGASSER -> {
                    // The outgasser consumes the stream only when it has a valid input; an idle
                    // outgasser is transparent, like the old TileEntityRBMKOutgasser#canProcess
                    // check in RBMKNeutronStream.
                    if (target.canReceiveFluxNow()) {
                        target.receiveFlux(flux);
                        return;
                    }
                }
                default -> {
                    // Blank, boiler, gauge, console: the stream passes through.
                }
            }
        }
    }

    /**
     * Old column heat movement: equalise each column with its four horizontal neighbours, then
     * apply passive cooling (more cooling on exposed/edge columns). Heat never drops below 20.
     *
     * @return true when a column exceeded its {@link RbmkColumn#maxHeat()}
     */
    private boolean equalizeAndCool(RbmkRules rules) {
        boolean melting = false;
        for (RbmkColumn column : columns) {
            double sum = column.heat();
            int neighbors = 0;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                RbmkColumn other = byPos.get(column.pos()
                    .offset(direction.getStepX(), 0, direction.getStepZ()).asLong());
                if (other != null) {
                    sum += Math.max(0.0D, other.heat());
                    neighbors++;
                }
            }
            if (neighbors > 0) {
                double target = sum / (neighbors + 1);
                double delta = (target - column.heat()) * rules.columnHeatFlow();
                if (delta > 0.0D) column.addHeat(delta);
                else if (delta < 0.0D) column.removeHeat(-delta);
            }

            double min = rules.passiveCoolingInner();
            double max = rules.passiveCooling();
            double cooling = min + (max - min) * ((4 - neighbors) / 4.0D);
            if (cooling > 0.0D) column.removeHeat(cooling);
            if (column.heat() < 20.0D) column.addHeat(20.0D - column.heat());

            if (column.maxHeat() > 0.0D && column.heat() > column.maxHeat()) melting = true;
        }
        return melting;
    }

    /**
     * Old {@code dialReasimBoilers}: with the dial enabled every column carries a 16,000 mB
     * water and steam buffer. Water/steam equalise with the four horizontal neighbours, then each
     * column converts available water into steam using its own heat.
     */
    private void runReaSimBoilers(RbmkRules rules) {
        if (!rules.reasimBoilers()) return;
        equalizeReaSimFluids();

        double consumption = rules.boilerHeatConsumption();
        double speed = clamp01(rules.reasimBoilerSpeed());
        if (consumption <= 0.0D || speed <= 0.0D) return;

        for (RbmkColumn column : columns) {
            if (!(column instanceof RbmkReaSimBoiler boiler)) continue;
            if (column.heat() < 100.0D) continue;

            double availableHeat = (column.heat() - 100.0D) / consumption;
            double availableWater = boiler.reasimWater();
            double availableSpace = RbmkReaSimBoiler.MAX_STEAM - boiler.reasimSteam();
            int processed = (int) Math.floor(
                Math.min(availableHeat, Math.min(availableWater, availableSpace)) * speed);
            if (processed <= 0) continue;

            boiler.setReasimWater(boiler.reasimWater() - processed);
            boiler.setReasimSteam(boiler.reasimSteam() + processed);
            column.removeHeat(processed * consumption);
        }
    }

    /** Old {@code moveHeat} water/steam averaging: floor average for the group, remainder to self. */
    private void equalizeReaSimFluids() {
        for (RbmkColumn column : columns) {
            if (!(column instanceof RbmkReaSimBoiler self)) continue;

            List<RbmkReaSimBoiler> group = new ArrayList<>(5);
            group.add(self);
            int water = self.reasimWater();
            int steam = self.reasimSteam();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                RbmkColumn other = byPos.get(column.pos()
                    .offset(direction.getStepX(), 0, direction.getStepZ()).asLong());
                if (other instanceof RbmkReaSimBoiler boiler) {
                    group.add(boiler);
                    water += boiler.reasimWater();
                    steam += boiler.reasimSteam();
                }
            }

            int members = group.size();
            if (members <= 1) continue;
            int targetWater = water / members;
            int targetSteam = steam / members;
            for (RbmkReaSimBoiler boiler : group) {
                boiler.setReasimWater(targetWater);
                boiler.setReasimSteam(targetSteam);
            }
            self.setReasimWater(self.reasimWater() + water % members);
            self.setReasimSteam(self.reasimSteam() + steam % members);
        }
    }

    /**
     * Counts full opaque blocks in the {@code columnHeight}-tall slice at {@code pos}. The old
     * column is one block at its base with a four-block interaction height, so a wall built
     * beside the reactor attenuates or stops the horizontal stream.
     */
    private int blockedHits(BlockPos pos, int columnHeight) {
        int hits = 0;
        for (int offset = 0; offset < columnHeight; offset++) {
            BlockPos check = pos.above(offset);
            if (level.getBlockState(check).isSolidRender(level, check)) hits++;
        }
        return hits;
    }

    private static double clamp01(double value) {
        if (!Double.isFinite(value)) return 0.0D;
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    /**
     * R0 heat-sink pass: offer available heat to every sink in column order. R2 replaces the
     * proportional removal with the real heat network.
     */
    private void runHeatSinks() {
        double available = totalHeat();
        if (available <= 0.0D) return;
        for (RbmkColumn column : columns) {
            if (!(column instanceof RbmkHeatSink sink)) continue;
            double max = sink.maxHeatPerTick();
            if (max <= 0.0D) continue;
            double accepted = sink.acceptHeat(Math.min(available, max), this);
            if (!Double.isFinite(accepted) || accepted <= 0.0D) continue;
            accepted = Math.min(accepted, available);
            removeHeatProportionally(accepted);
            available -= accepted;
            if (available <= 0.0D) return;
        }
    }

    private void removeHeatProportionally(double amount) {
        double total = totalHeat();
        if (total <= 0.0D || amount <= 0.0D) return;
        double remaining = amount;
        for (int i = 0; i < columns.size() && remaining > 0.0D; i++) {
            RbmkColumn column = columns.get(i);
            double heat = Math.max(0.0D, column.heat());
            if (heat <= 0.0D) continue;
            double share = i == columns.size() - 1
                ? remaining
                : amount * (heat / total);
            share = Math.min(share, remaining);
            double removed = column.removeHeat(share);
            if (!Double.isFinite(removed) || removed < 0.0D) removed = 0.0D;
            remaining -= Math.min(removed, share);
        }
    }
}
