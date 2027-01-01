package org.ffp.hbm1201machine.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.network.NetworkEvent;
import com.fireflytech.core.api.radar.IRadarCommandReceiver;
import com.fireflytech.core.api.satellite.ISatChip;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.common.satellite.SatelliteManager;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.item.RadarLinkerItem;
import org.ffp.hbm1201machine.common.machine.behavior.RadarBehavior;
import org.ffp.hbm1201machine.common.satellite.HorizonsSatellite;
import org.ffp.hbm1201machine.common.satellite.LaserSatellite;
import org.ffp.hbm1201machine.common.satellite.ResonatorSatellite;

import java.util.function.Supplier;

/**
 * C→S: the player pressed key 1..8 in the radar GUI while hovering a blip or the map. The radar
 * slot {@code slot} is read and, when it holds a {@code sat_relay}, the coordinate is forwarded to
 * the linked satellite (old {@code TileEntityMachineRadarNT.receiveControl}, {@code link} branch):
 *
 * <ul>
 *   <li>{@code SatelliteLaser} → {@code onClick(x, z)};</li>
 *   <li>{@code SatelliteHorizons} → {@code onCoordAction(player, x, 60, z)};</li>
 *   <li>{@code SatelliteResonator} → {@code onCoordAction(player, x, surfaceY, z)}.</li>
 * </ul>
 *
 * <p>{@code entityId} is sent for parity with the old {@code launchEntity} field; the satellite
 * dispatch only uses the coordinate.
 */
public record RadarLinkPacket(BlockPos pos, int slot, int x, int y, int z, int entityId,
                              boolean remote) {

    public static final double USE_RANGE = 12.0D;

    public RadarLinkPacket(BlockPos pos, int slot, int x, int y, int z, int entityId) {
        this(pos, slot, x, y, z, entityId, false);
    }

    public static void encode(RadarLinkPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.slot);
        buf.writeVarInt(msg.x);
        buf.writeVarInt(msg.y);
        buf.writeVarInt(msg.z);
        buf.writeVarInt(msg.entityId);
        buf.writeBoolean(msg.remote);
    }

    public static RadarLinkPacket decode(FriendlyByteBuf buf) {
        return new RadarLinkPacket(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(),
            buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(RadarLinkPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            ServerLevel level = player.serverLevel();
            if (!(level.getBlockEntity(msg.pos) instanceof MachineBlockEntity be)) {
                return;
            }
            if (!(be.behavior() instanceof RadarBehavior radar)) {
                return;
            }
            // Screens open the radar menu remotely; the player is next to the screen, not the
            // radar, so the 12-block check only applies to a directly opened menu.
            if (!msg.remote && player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D,
                msg.pos.getZ() + 0.5D) > USE_RANGE * USE_RANGE) {
                return;
            }
            if (msg.slot < 0 || msg.slot >= RadarBehavior.LINK_SLOTS) {
                return;
            }
            ItemStack relay = radar.inventory().getStackInSlot(msg.slot);
            if (relay.isEmpty()) {
                return;
            }
            if (relay.getItem() instanceof RadarLinkerItem) {
                // Old receiveControl radar_linker branch: manual command only (turrets excluded).
                boolean fired = radar.dispatchManualCommand(level, msg.slot, msg.x, msg.y,
                    msg.z, msg.entityId);
                if (fired) {
                    level.playSound(null, msg.pos, ModSounds.TECH_BLEEP.get(),
                        SoundSource.BLOCKS, 1.0F, 1.0F);
                }
                return;
            }
            if (relay.getItem() != ModItems.SAT_RELAY.get()) {
                return;
            }
            Satellite satellite = SatelliteManager.get(level, ISatChip.getFreqS(relay));
            if (satellite == null) {
                return;
            }
            boolean fired = false;
            if (satellite instanceof LaserSatellite laser) {
                laser.onClick(level, msg.x, msg.z);
                fired = true;
            } else if (satellite instanceof HorizonsSatellite horizons) {
                horizons.onCoordAction(level, player, msg.x, 60, msg.z);
                fired = true;
            } else if (satellite instanceof ResonatorSatellite resonator) {
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, msg.x, msg.z);
                resonator.onCoordAction(level, player, msg.x, surface, msg.z);
                fired = true;
            }
            if (fired) {
                level.playSound(null, msg.pos, ModSounds.TECH_BLEEP.get(),
                    SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        });
        context.setPacketHandled(true);
    }
}
