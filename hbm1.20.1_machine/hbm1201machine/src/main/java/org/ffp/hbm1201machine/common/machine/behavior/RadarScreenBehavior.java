package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.radar.RadarTarget;
import com.fireflytech.core.common.network.Network;
import com.fireflytech.core.common.network.RadarDataPacket;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.item.RadarLinkerItem;

import java.util.List;

/**
 * Radar screen, ported from {@code TileEntityMachineRadarScreen}. The screen is a passive display:
 * a radar with a {@code radar_linker} in slot 8 pushes its target list every tick
 * ({@link #acceptDirect}); there is no proximity/automatic linking, matching 1.0.27. The screen
 * re-syncs the list to tracking clients through the core {@link RadarDataPacket}.
 */
public final class RadarScreenBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "radar_screen";

    private List<RadarTarget> entries = List.of();
    private boolean linked;
    private BlockPos refPos = BlockPos.ZERO;
    private int range;
    /** True while a radar pushes through slot 8 ({@code radar_linker}); the only link mode. */
    private boolean explicitLinked;
    private long explicitTick = Long.MIN_VALUE;

    /** Old slot-8 link: the radar pushes every tick, so the screen stays up only while it does. */
    public void acceptDirect(ServerLevel level, BlockPos radarPos, List<RadarTarget> targets,
                             int radarRange) {
        this.entries = List.copyOf(targets);
        this.refPos = radarPos.immutable();
        this.range = radarRange;
        this.linked = true;
        this.explicitTick = level.getGameTime();
        this.explicitLinked = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        long now = level.getGameTime();
        if (!explicitLinked) {
            // Keep distant clients in sync with the unlinked (static) state; the old screen
            // packed itself every tick with linked=false.
            if (now % 20 == 0 && level instanceof ServerLevel server) {
                Network.sendToTracking(server, be.getBlockPos(),
                    new RadarDataPacket(be.getBlockPos(), false, 0, 0, 0, 0, List.of()));
            }
            return;
        }
        if (now - explicitTick > 2L) {
            // The old screen cleared itself every tick; two ticks of grace cover update order.
            explicitLinked = false;
            linked = false;
            entries = List.of();
            be.setChanged();
        }
        // Refreshed every tick like the old networkPackNT(100) screen.
        if (level instanceof ServerLevel server) {
            Network.sendToTracking(server, be.getBlockPos(),
                new RadarDataPacket(be.getBlockPos(), linked, refPos.getX(), refPos.getY(),
                    refPos.getZ(), range, entries));
        }
    }

    /**
     * Old {@code MachineRadarScreen.onBlockActivated}: a radar_linker stores this screen's core
     * position; any other right-click opens the linked radar's GUI (if connected).
     */
    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        if (be.getLevel() == null) {
            return false;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof RadarLinkerItem) {
            if (!be.getLevel().isClientSide) {
                RadarLinkerItem.setPosition(held, be.getBlockPos());
                BlockPos pos = be.getBlockPos();
                player.displayClientMessage(Component.literal(ChatFormatting.AQUA
                    + "[Radar Linker] Set target to " + pos.getX() + ", " + pos.getY() + ", "
                    + pos.getZ() + "."), false);
                be.getLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.TECH_BLEEP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return true;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        if (linked && be.getLevel().getBlockEntity(refPos) instanceof MachineBlockEntity radar
            && radar.behavior() instanceof RadarBehavior) {
            // The menu always reads a BlockPos and, for screen-remote viewing, a remote flag.
            NetworkHooks.openScreen(serverPlayer, radar, buf -> {
                buf.writeBlockPos(radar.getBlockPos());
                buf.writeBoolean(true);
            });
        }
        return true;
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.putBoolean("linked", linked);
        tag.putInt("refX", refPos.getX());
        tag.putInt("refY", refPos.getY());
        tag.putInt("refZ", refPos.getZ());
        tag.putInt("range", range);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        // The slot-8 radar link is the source of truth; a reloaded screen waits for the radar's
        // next push instead of trusting stale linked/refPos values (which could open an old GUI).
        linked = false;
        explicitLinked = false;
        refPos = new BlockPos(tag.getInt("refX"), tag.getInt("refY"), tag.getInt("refZ"));
        range = tag.getInt("range");
        // The list is not persisted (the old screen cleared it every tick and relied on the radar
        // re-sending it).
        entries = List.of();
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable(linked
            ? "status.hbm1201machine.radar_screen.linked"
            : "status.hbm1201machine.radar_screen.unlinked", entries.size()).getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(linked ? MachineStatus.WORKING : MachineStatus.IDLE,
            Component.translatable(linked
                ? "status.hbm1201machine.radar_screen.linked"
                : "status.hbm1201machine.radar_screen.unlinked", entries.size()));
    }

    public boolean isLinked() {
        return linked;
    }

    public int entryCount() {
        return entries.size();
    }
}
