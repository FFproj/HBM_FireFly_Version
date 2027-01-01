package com.fireflytech.core.common.event;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.api.network.NetworkKey;
import com.fireflytech.core.api.network.NodeKind;
import com.fireflytech.core.api.render.MachineRenderIdProvider;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.machine.AbstractMachineBlockEntity;
import com.fireflytech.core.common.network.nodes.NetworkRegistry;
import com.fireflytech.core.common.network.nodes.Node;
import com.fireflytech.core.common.network.nodes.NodeGraph;
import com.fireflytech.core.common.satellite.SatelliteSelfTest;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Debug commands for the node networks. Server-side only (commands are common code).
 *
 * <pre>
 * /hbm net dump [energy|fluid|item|connectivity]
 * /hbm net stats
 * /hbm net rebuild [energy|fluid|item|connectivity]
 * /hbm net foreign
 * </pre>
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CommandEvents {

    private CommandEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("hbm")
            .then(Commands.literal("net")
                .then(Commands.literal("dump")
                    .executes(ctx -> dump(ctx.getSource(), null))
                    .then(Commands.argument("kind", StringArgumentType.word())
                        .executes(ctx -> dump(ctx.getSource(), StringArgumentType.getString(ctx, "kind")))))
                .then(Commands.literal("stats")
                    .executes(ctx -> stats(ctx.getSource()))
                    .then(Commands.literal("reset")
                        .executes(ctx -> resetStats(ctx.getSource()))))
                .then(Commands.literal("rebuild")
                    .executes(ctx -> rebuild(ctx.getSource(), null))
                    .then(Commands.argument("kind", StringArgumentType.word())
                        .executes(ctx -> rebuild(ctx.getSource(), StringArgumentType.getString(ctx, "kind")))))
                .then(Commands.literal("foreign")
                    .executes(ctx -> foreign(ctx.getSource()))))
            .then(Commands.literal("renderstate")
                .executes(ctx -> renderState(ctx.getSource(), null))
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(ctx -> renderState(ctx.getSource(),
                        BlockPosArgument.getLoadedBlockPos(ctx, "pos")))))
            .then(Commands.literal("satellitecore")
                .then(Commands.literal("selftest")
                    .executes(ctx -> satelliteCoreSelfTest(ctx.getSource())))));
    }

    /** S1 core satellite contract checks (registry, saved data, NBT, frequency helpers). */
    private static int satelliteCoreSelfTest(CommandSourceStack source) {
        List<String> results = SatelliteSelfTest.run(source.getLevel());
        boolean passed = SatelliteSelfTest.allPassed(results);
        for (String line : results) {
            source.sendSuccess(() -> Component.literal("[satellitecore] " + line), false);
        }
        String summary = "[satellitecore] " + (passed ? "PASS" : "FAIL") + " tests=" + results.size();
        source.sendSuccess(() -> Component.literal(summary), false);
        return passed ? 1 : 0;
    }

    private static int dump(CommandSourceStack source, String kindName) {
        NodeKind kind = parseKind(kindName);
        ServerLevel level = source.getLevel();
        int networks = 0;
        for (Map.Entry<NetworkKey, NodeGraph> entry : NetworkRegistry.instance().networks(level.dimension()).entrySet()) {
            if (kind != null && entry.getKey().kind() != kind) continue;
            networks++;
            NodeGraph graph = entry.getValue();
            int terminals = 0;
            int conduits = 0;
            int blocked = 0;
            for (Node node : graph.nodes().values()) {
                if (node.conduit()) conduits++; else terminals++;
                if (node.blockedSides() != 0) blocked++;
            }
            List<List<BlockPos>> components = graph.components();
            StringBuilder sizes = new StringBuilder();
            int shown = Math.min(components.size(), 12);
            for (int i = 0; i < shown; i++) {
                if (i > 0) sizes.append(',');
                sizes.append(components.get(i).size());
            }
            if (components.size() > shown) sizes.append(",...");
            int terminalCount = terminals;
            int conduitCount = conduits;
            int blockedCount = blocked;
            source.sendSuccess(() -> Component.literal(String.format(
                "[net] %s nodes=%d (terminal=%d,conduit=%d,blocked=%d) components=%d [%s]",
                entry.getKey().kind(), graph.nodeCount(), terminalCount, conduitCount,
                blockedCount, components.size(), sizes)), false);
        }
        int total = networks;
        source.sendSuccess(() -> Component.literal("[net] " + total + " network(s) in " + level.dimension().location()), false);
        return total;
    }

    private static int stats(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        int count = 0;
        for (Map.Entry<NetworkKey, NodeGraph> entry : NetworkRegistry.instance().networks(level.dimension()).entrySet()) {
            NodeGraph graph = entry.getValue();
            count++;
            source.sendSuccess(() -> Component.literal(String.format(
                "[net] %s nodes=%d lastSettle=%.3fms lastNodes=%d lastTransfer=%d totalTransfer=%d",
                entry.getKey().kind(), graph.nodeCount(),
                graph.lastSettleNanos() / 1_000_000.0D, graph.lastSettleNodes(),
                graph.lastTransfer(), graph.totalTransfer())), false);
        }
        int total = count;
        source.sendSuccess(() -> Component.literal("[net] " + total + " network(s)"), false);
        return total;
    }

    private static int resetStats(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        int count = 0;
        for (NodeGraph graph : NetworkRegistry.instance().networks(level.dimension()).values()) {
            graph.resetTransferStats();
            count++;
        }
        int total = count;
        source.sendSuccess(() -> Component.literal("[net] reset transfer stats for " + total + " network(s)"), false);
        return total;
    }

    private static int rebuild(CommandSourceStack source, String kindName) {
        NodeKind kind = parseKind(kindName);
        ServerLevel level = source.getLevel();
        int count = 0;
        for (Map.Entry<NetworkKey, NodeGraph> entry : NetworkRegistry.instance().networks(level.dimension()).entrySet()) {
            if (kind != null && entry.getKey().kind() != kind) continue;
            entry.getValue().invalidate();
            count++;
        }
        int total = count;
        source.sendSuccess(() -> Component.literal("[net] invalidated " + total + " network(s)"), false);
        return total;
    }

    private static int foreign(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        int count = 0;
        for (Map.Entry<NetworkKey, NodeGraph> entry : NetworkRegistry.instance().networks(level.dimension()).entrySet()) {
            int foreign = 0;
            for (Node node : entry.getValue().nodes().values()) {
                if (node.side() != null) foreign++;
            }
            if (foreign > 0) {
                count += foreign;
                int foreignCount = foreign;
                source.sendSuccess(() -> Component.literal("[net] " + entry.getKey().kind()
                    + " foreign terminals=" + foreignCount), false);
            }
        }
        int total = count;
        source.sendSuccess(() -> Component.literal("[net] foreign terminals total=" + total), false);
        return total;
    }

    /**
     * Debug helper for animation work:
     * {@code /hbm renderstate} (machine at/near the command position) or
     * {@code /hbm renderstate <pos>}. Prints the semantic state the BER receives, including the
     * aux channel and the display item.
     */
    private static int renderState(CommandSourceStack source, @Nullable BlockPos explicit) {
        BlockPos base = explicit != null ? explicit : BlockPos.containing(source.getPosition());
        AbstractMachineBlockEntity machine = findMachine(source.getLevel(), base);
        if (machine == null) {
            source.sendFailure(Component.literal("[renderstate] no machine at/near " + base.toShortString()));
            return 0;
        }
        if (!(machine.behavior() instanceof MachineRenderStateSource state)) {
            source.sendFailure(Component.literal("[renderstate] " + machine.getBlockPos().toShortString()
                + " has no MachineRenderStateSource"));
            return 0;
        }
        String id = machine instanceof MachineRenderIdProvider provider
            ? provider.renderMachineId().toString() : machine.getBlockState().getBlock().toString();
        ItemStack display = state.renderDisplayItem();
        int[] aux = state.renderAux();
        String displayText = display == null || display.isEmpty()
            ? "-" : display.getCount() + "x " + display.getHoverName().getString();
        source.sendSuccess(() -> Component.literal(String.format(
            "[renderstate] %s @ %s working=%s progress=%d/%d lid=%.2f speed=%d aux=%s display=%s",
            id, machine.getBlockPos().toShortString(), state.renderWorking(), state.renderProgress(),
            state.renderDuration(), state.renderLid(), state.renderSpeed(),
            Arrays.toString(aux == null ? new int[0] : aux), displayText)), false);
        return 1;
    }

    @Nullable
    private static AbstractMachineBlockEntity findMachine(ServerLevel level, BlockPos base) {
        // Exact block first, then a small box so a command run on a shell cell still finds the
        // master whose behavior owns the render state.
        for (int radius = 0; radius <= 4; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        if (radius > 0 && Math.abs(dx) != radius && Math.abs(dz) != radius) continue;
                        BlockPos pos = base.offset(dx, dy, dz);
                        if (level.getBlockEntity(pos) instanceof AbstractMachineBlockEntity machine
                            && machine.behavior() instanceof MachineRenderStateSource) {
                            return machine;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static NodeKind parseKind(String name) {
        if (name == null) return null;
        return switch (name.toLowerCase(java.util.Locale.ROOT)) {
            case "energy" -> NodeKind.ENERGY;
            case "fluid" -> NodeKind.FLUID;
            case "fluid_topology", "fluid-topology" -> NodeKind.FLUID_TOPOLOGY;
            case "item" -> NodeKind.ITEM;
            case "connectivity" -> NodeKind.CONNECTIVITY;
            case "gas" -> NodeKind.GAS;
            default -> null;
        };
    }
}
