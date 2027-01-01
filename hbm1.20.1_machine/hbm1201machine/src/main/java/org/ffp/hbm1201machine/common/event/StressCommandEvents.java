package org.ffp.hbm1201machine.common.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import com.fireflytech.core.common.network.nodes.FluidNetwork;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.SliceManifests;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Dev-only stress harness for the fluid network (the 2026-10-24 capability-query storm).
 *
 * <pre>
 * /hbm stress build <machines> [spacing]   place N heat boilers on a cleared platform
 * /hbm stress measure <ticks>              record tick/settle/lookup metrics, write stress-report.json
 * /hbm stress clear                        remove the built machines without item drops
 * /hbm stress run <machines> <ticks>       build + measure in one go
 * </pre>
 *
 * <p>It builds a synthetic base of {@code machine_boiler} (3 port cells each, registered in every
 * source-fluid network), which is the exact shape that produced the 50M capability lookups. The
 * report is consumed by {@code hbm_work/gen/stress_test.sh}; thresholds live there.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StressCommandEvents {

    private static final String MACHINE = "machine_boiler";
    private static final Direction FACING = Direction.NORTH;
    private static final int BASE_Y = 40;
    private static final List<BlockPos> BUILT = new ArrayList<>();
    private static final Set<Long> FORCED = new HashSet<>();

    private static Measurement current;
    private static long tickWorkStart;

    private StressCommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (FMLEnvironment.production) return; // dev-only harness
        event.getDispatcher().register(Commands.literal("hbm")
            .then(Commands.literal("stress")
                .then(Commands.literal("build")
                    .then(Commands.argument("machines", IntegerArgumentType.integer(1, 200))
                        .executes(ctx -> build(ctx.getSource(),
                            IntegerArgumentType.getInteger(ctx, "machines"), 8))
                        .then(Commands.argument("spacing", IntegerArgumentType.integer(4, 16))
                            .executes(ctx -> build(ctx.getSource(),
                                IntegerArgumentType.getInteger(ctx, "machines"),
                                IntegerArgumentType.getInteger(ctx, "spacing"))))))
                .then(Commands.literal("measure")
                    .then(Commands.argument("ticks", IntegerArgumentType.integer(20, 20000))
                        .executes(ctx -> measure(ctx.getSource(),
                            IntegerArgumentType.getInteger(ctx, "ticks")))))
                .then(Commands.literal("clear")
                    .executes(ctx -> clear(ctx.getSource())))
                .then(Commands.literal("run")
                    .then(Commands.argument("machines", IntegerArgumentType.integer(1, 200))
                        .then(Commands.argument("ticks", IntegerArgumentType.integer(20, 20000))
                            .executes(ctx -> {
                                int built = build(ctx.getSource(),
                                    IntegerArgumentType.getInteger(ctx, "machines"), 8);
                                if (built <= 0) return 0;
                                return measure(ctx.getSource(),
                                    IntegerArgumentType.getInteger(ctx, "ticks"));
                            }))))));
    }

    private static int build(CommandSourceStack source, int machines, int spacing) {
        ServerLevel level = source.getLevel();
        BlockPos origin = BlockPos.containing(source.getPosition()).offset(0, BASE_Y, 0);
        int cols = Math.max(1, (int) Math.ceil(Math.sqrt((double) machines)));
        int rows = (machines + cols - 1) / cols;

        // Force-load the test area so settlement keeps seeing live terminals even on a dedicated
        // server without a player nearby.
        int minX = origin.getX() - 2;
        int maxX = origin.getX() + (cols - 1) * spacing + 2;
        int minZ = origin.getZ() - 2;
        int maxZ = origin.getZ() + (rows - 1) * spacing + 2;
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                long key = ChunkPos.asLong(cx, cz);
                if (FORCED.add(key)) {
                    level.setChunkForced(cx, cz, true);
                }
            }
        }

        BlockState state = ModBlocks.MACHINES.get(MACHINE).get().defaultBlockState()
            .setValue(MachineBlock.FACING, FACING);
        BUILT.clear();
        for (int i = 0; i < machines; i++) {
            BlockPos pos = origin.offset((i % cols) * spacing, 0, (i / cols) * spacing).immutable();
            // Clear only this machine's volume (footprint 3x4x3 + margin) so a large test does
            // not have to touch a whole rectangular field of terrain.
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = -1; dy <= 4; dy++) {
                        BlockPos cell = pos.offset(dx, dy, dz);
                        if (dy == -1) {
                            level.setBlock(cell, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                        } else {
                            level.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        }
                    }
                }
            }
            level.setBlock(pos, state, Block.UPDATE_ALL);
            BUILT.add(pos);
        }
        final int built = machines;
        final String at = origin.toShortString();
        source.sendSuccess(() -> Component.literal(
            "[stress] built " + built + " " + MACHINE + " at " + at + " spacing=" + spacing), false);
        return machines;
    }

    private static int measure(CommandSourceStack source, int ticks) {
        if (current != null) {
            source.sendFailure(Component.literal("[stress] measurement already running"));
            return 0;
        }
        FluidNetwork.resetMetrics();
        FluidNetwork.metricsEnabled = true;
        current = new Measurement(ticks, source);
        tickWorkStart = 0L;
        final int t = ticks;
        source.sendSuccess(() -> Component.literal("[stress] measuring " + t + " ticks"), false);
        return ticks;
    }

    private static int clear(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        List<BlockPos> cells = MachinePortViews.placementCells(MACHINE);
        int removed = 0;
        for (BlockPos master : BUILT) {
            // formed=false first so removing the master does not run deformStructure (no drops).
            if (level.getBlockEntity(master) instanceof MachineBlockEntity be) {
                be.setFormed(false);
            }
            if (cells != null) {
                for (BlockPos cell : cells) {
                    BlockPos pos = master.offset(cell);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        removed++;
                    }
                }
            }
            level.setBlock(master, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            removed++;
        }
        for (long key : FORCED) {
            level.setChunkForced(ChunkPos.getX(key), ChunkPos.getZ(key), false);
        }
        FORCED.clear();
        final int cleared = removed;
        BUILT.clear();
        source.sendSuccess(() -> Component.literal("[stress] cleared " + cleared + " block(s)"), false);
        return removed;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (FMLEnvironment.production) return;
        if (event.phase == TickEvent.Phase.START) {
            tickWorkStart = System.nanoTime();
            return;
        }
        // END->START would include the server's sleep to cap at 20 TPS; measure the work window
        // of this tick instead (this listener is registered after core's settle listener).
        if (current == null) return;
        current.record(System.nanoTime() - tickWorkStart);
        if (current.done()) {
            finish(current);
            current = null;
        }
    }

    private static void finish(Measurement m) {
        long settleNanos = FluidNetwork.metricSettleNanos;
        long lookups = FluidNetwork.metricCapabilityLookups;
        long views = FluidNetwork.metricPressureViews;
        long graphs = FluidNetwork.metricGraphsSettled;
        FluidNetwork.metricsEnabled = false;

        long[] samples = Arrays.copyOf(m.samples, m.recorded);
        Arrays.sort(samples);
        int ticks = samples.length;
        double avgMs = ticks == 0 ? 0.0D : (m.sumNanos / 1_000_000.0D) / ticks;
        double p50 = percentile(samples, 0.50D);
        double p95 = percentile(samples, 0.95D);
        double p99 = percentile(samples, 0.99D);
        double maxMs = ticks == 0 ? 0.0D : samples[ticks - 1] / 1_000_000.0D;
        double settleMs = ticks == 0 ? 0.0D : (settleNanos / 1_000_000.0D) / ticks;
        double lookupsPerTick = ticks == 0 ? 0.0D : (double) lookups / ticks;
        double viewsPerTick = ticks == 0 ? 0.0D : (double) views / ticks;
        double graphsPerTick = ticks == 0 ? 0.0D : (double) graphs / ticks;

        StringBuilder json = new StringBuilder(512);
        json.append("{\n");
        json.append("  \"machines\": ").append(BUILT.size()).append(",\n");
        json.append("  \"ticks\": ").append(ticks).append(",\n");
        json.append("  \"tickAvgMs\": ").append(round(avgMs)).append(",\n");
        json.append("  \"tickP50Ms\": ").append(round(p50)).append(",\n");
        json.append("  \"tickP95Ms\": ").append(round(p95)).append(",\n");
        json.append("  \"tickP99Ms\": ").append(round(p99)).append(",\n");
        json.append("  \"tickMaxMs\": ").append(round(maxMs)).append(",\n");
        json.append("  \"settleAvgMsPerTick\": ").append(round(settleMs)).append(",\n");
        json.append("  \"capabilityLookupsPerTick\": ").append(round(lookupsPerTick)).append(",\n");
        json.append("  \"pressureViewsPerTick\": ").append(round(viewsPerTick)).append(",\n");
        json.append("  \"graphsPerTick\": ").append(round(graphsPerTick)).append("\n");
        json.append("}\n");

        try {
            Files.writeString(Path.of("stress-report.json"), json.toString());
        } catch (Exception e) {
            m.source.sendFailure(Component.literal("[stress] failed to write report: " + e.getMessage()));
        }

        final String line = String.format(
            "[stress] ticks=%d tick avg=%.2fms p95=%.2fms max=%.2fms | settle=%.3fms/t | "
                + "lookups=%.1f/t views=%.1f/t graphs=%.1f/t",
            ticks, avgMs, p95, maxMs, settleMs, lookupsPerTick, viewsPerTick, graphsPerTick);
        m.source.sendSuccess(() -> Component.literal(line), false);
        m.source.sendSuccess(() -> Component.literal("[stress] report written to stress-report.json"), false);
    }

    private static double percentile(long[] sorted, double q) {
        if (sorted.length == 0) return 0.0D;
        int index = (int) Math.ceil(q * sorted.length) - 1;
        if (index < 0) index = 0;
        if (index >= sorted.length) index = sorted.length - 1;
        return sorted[index] / 1_000_000.0D;
    }

    private static double round(double v) {
        return Math.round(v * 1000.0D) / 1000.0D;
    }

    private static final class Measurement {
        final int target;
        final CommandSourceStack source;
        final long[] samples;
        int recorded;
        long sumNanos;

        Measurement(int target, CommandSourceStack source) {
            this.target = target;
            this.source = source;
            this.samples = new long[target];
        }

        void record(long nanos) {
            if (recorded >= target) return;
            samples[recorded++] = nanos;
            sumNanos += nanos;
        }

        boolean done() {
            return recorded >= target;
        }
    }
}
