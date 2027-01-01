package org.ffp.hbm1201machine.common.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.PacketDistributor;
import com.fireflytech.core.api.energy.EnergyPriority;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.network.NetworkKey;
import com.fireflytech.core.api.network.NodeKind;
import com.fireflytech.core.common.blockentity.EnergyBlockEntity;
import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import com.fireflytech.core.common.network.Network;
import com.fireflytech.core.common.network.nodes.NetworkRegistry;
import com.fireflytech.core.common.network.nodes.NodeGraph;
import org.ffp.hbm1201machine.common.blockentity.ItemEndpointBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.behavior.FluidTankBehavior;
import org.ffp.hbm1201machine.common.network.NetworkAnalyzerPacket;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Portable network analyzer (N3). Right-click a cable, pipe, endpoint or machine cell to print the
 * networks that own that position: node/component/foreign counts plus last/total transfer. No GUI,
 * no particles — chat output only, so it works with the current UI freeze.
 */
public class NetworkAnalyzerItem extends Item {

    private static final int MAX_LINES = 8;
    private static final int MAX_HIGHLIGHT = 512;

    public NetworkAnalyzerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel server)) return InteractionResult.PASS;

        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) return configure(server, pos, player);

        int matched = 0;
        int color = 0xFFFFFF;
        Set<BlockPos> highlight = new LinkedHashSet<>();
        for (Map.Entry<NetworkKey, NodeGraph> entry : NetworkRegistry.instance()
            .networks(server.dimension()).entrySet()) {
            NodeGraph graph = entry.getValue();
            if (!graph.isRegistered(pos) && !graph.isForeign(pos)) continue;

            if (matched == 0) color = colorFor(entry.getKey().kind());
            matched++;
            if (matched <= MAX_LINES) {
                player.displayClientMessage(Component.literal(describe(entry.getKey(), graph)), false);
            }
            for (BlockPos node : graph.nodes().keySet()) {
                if (highlight.size() >= MAX_HIGHLIGHT) break;
                highlight.add(node);
            }
        }

        if (matched == 0) {
            player.displayClientMessage(Component.literal(
                "[Net] no network node at " + pos.toShortString()), false);
        } else {
            if (matched > MAX_LINES) {
                player.displayClientMessage(Component.literal(
                    "[Net] ... and " + (matched - MAX_LINES) + " more network(s)"), false);
            }
            if (player instanceof ServerPlayer serverPlayer && !highlight.isEmpty()) {
                Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new NetworkAnalyzerPacket(List.copyOf(highlight), color));
            }
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Sneak-use cycles the receiver priority of the targeted machine (or the priority of an item
     * endpoint). This is the interim, GUI-free priority control until the UI phase.
     */
    private static InteractionResult configure(ServerLevel server, BlockPos pos, Player player) {
        BlockEntity be = server.getBlockEntity(pos);
        if (be instanceof MachinePartBlockEntity part && part.getMasterPos() != null) {
            BlockPos master = part.getMasterPos();
            if (server.isLoaded(master)) be = server.getBlockEntity(master);
        }

        if (be instanceof MachineBlockEntity machine
            && machine.behavior() instanceof FluidTankBehavior tank) {
            FluidPriority priority = tank.tank().cyclePriority();
            machine.setChanged();
            player.displayClientMessage(Component.translatable("message.hbm1201machine.network_analyzer.tank_priority", priority), true);
            return InteractionResult.CONSUME;
        }
        if (be instanceof EnergyBlockEntity energy) {
            EnergyPriority priority = energy.cyclePriority();
            if (priority != null) {
                player.displayClientMessage(Component.translatable("message.hbm1201machine.network_analyzer.energy_priority", priority), true);
                return InteractionResult.CONSUME;
            }
        }
        if (be instanceof ItemEndpointBlockEntity endpoint) {
            endpoint.cyclePriority(1);
            player.displayClientMessage(Component.translatable("message.hbm1201machine.network_analyzer.endpoint_priority",
                endpoint.priority()), true);
            return InteractionResult.CONSUME;
        }

        player.displayClientMessage(Component.translatable("message.hbm1201machine.network_analyzer.no_priority"), true);
        return InteractionResult.CONSUME;
    }

    private static int colorFor(NodeKind kind) {
        return switch (kind) {
            case ENERGY -> 0xFFFF00;
            case FLUID -> 0x33AAFF;
            case FLUID_TOPOLOGY -> 0x33AAFF;
            case ITEM -> 0xFFAA33;
            case GAS -> 0x55FF88;
            case CONNECTIVITY -> 0xCC66FF;
        };
    }

    private static String describe(NetworkKey key, NodeGraph graph) {
        String medium = key.fluid() == null ? "" : " fluid=" + FluidIds.nameOf(key.fluid());
        return "[Net] " + key.kind() + medium
            + " nodes=" + graph.nodeCount()
            + " components=" + graph.components().size()
            + " foreign=" + graph.foreignCount()
            + " last=" + graph.lastTransfer()
            + " total=" + graph.totalTransfer();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201machine.network_analyzer.1"));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.network_analyzer.2"));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.network_analyzer.3"));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.network_analyzer.4"));
    }
}
