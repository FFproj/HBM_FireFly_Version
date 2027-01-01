package com.fireflytech.core.common.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import com.fireflytech.core.common.network.MachineStatusPacket;
import com.fireflytech.core.common.network.Network;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Server side of the look overlay (分析/232, moved to core in 分析/242 §1.1). While a player looks
 * at a machine whose host exposes a {@link StatusLineProvider}, a compact snapshot is sent every
 * 5 ticks; the client panel hides itself shortly after the packets stop.
 *
 * <p>Generic on purpose: any {@link MachineHost} master works, including addon machines. A hit on
 * a {@link MachinePartBlockEntity} resolves the master through its stored link.
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MachineStatusOverlayEvents {

    private static final double REACH = 8.0D;

    private MachineStatusOverlayEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        Level level = player.level();
        if (level.getGameTime() % 5 != 0) return;

        HitResult hit = player.pick(REACH, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit)) return;
        BlockPos master = masterOf(level, blockHit.getBlockPos());
        if (master == null) return;

        if (!(level.getBlockEntity(master) instanceof MachineHost host)) return;
        StatusLineProvider provider = host.statusProvider();
        if (provider == null) return;
        List<String> lines = provider.statusLines(host);
        if (lines.isEmpty()) return;

        String title = level.getBlockState(master).getBlock().getName().getString();
        Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new MachineStatusPacket(master, title, List.copyOf(lines)));
    }

    @Nullable
    private static BlockPos masterOf(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return null;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MachinePartBlockEntity part) return part.getMasterPos();
        if (be instanceof MachineHost host) return host.getBlockPos();
        return null;
    }
}
