package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.satellite.ISatChip;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.common.satellite.SatelliteManager;
import org.ffp.hbm1201machine.common.init.ModSounds;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code TileEntityMachineSatLink} (the 2x7x2 dish, not the chip copier {@code satlinker}).
 *
 * <ul>
 *   <li>A chip right-click sets {@link #freq} (old {@code ISatChip.getFreqS}).</li>
 *   <li>Each tick the station connects when it stands at/above the surface (old
 *       {@code getHeightValue(x,z) <= y}) and a satellite answers on the frequency.</li>
 *   <li>While connected the old station shows the satellite's {@code getInfo} lines; the HUD
 *       panel is drawn client-side by {@code SatLinkOverlayRenderer}.</li>
 *   <li>The dish rotates/lifts between the inactive (0 / -85) and active (-15 / -45) poses at
 *       0.25 degrees per tick; the client lerps toward the synced {@link #connected} flag, which
 *       is what the old TE did (only {@code connected}/{@code freq}/{@code info} were synced).</li>
 * </ul>
 */
public final class SatLinkBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_satlink";
    public static final int FREQ_BOUND = 100_000;

    /** Old animation constants. */
    public static final float SPEED = 0.25F;
    public static final float ACTIVE_ROT = -15.0F;
    public static final float ACTIVE_LIFT = -45.0F;
    public static final float INACTIVE_ROT = 0.0F;
    public static final float INACTIVE_LIFT = -85.0F;

    /** Old {@code networkPackNT(150)}: resend the state at least this often. */
    private static final int SYNC_PERIOD = 150;

    private int freq;
    private boolean connected;
    private List<Component> info = List.of();
    private int syncTimer;

    // Client-side dish animation (old public fields with the same semantics).
    public float rot = INACTIVE_ROT;
    public float prevRot = INACTIVE_ROT;
    public float lift = INACTIVE_LIFT;
    public float prevLift = INACTIVE_LIFT;

    /** Sets the station frequency (old chip interaction); commands use the same path. */
    public void setFreq(MachineHost be, int freq) {
        this.freq = freq;
        if (be.getLevel() instanceof ServerLevel level) {
            connected = isOnSurface(level, be.getBlockPos())
                && SatelliteManager.isFreqTaken(level, freq);
            refreshInfo(level);
            sync(level, be.getBlockPos());
        }
        be.setChanged();
    }

    public int freq() {
        return freq;
    }

    public boolean connected() {
        return connected;
    }

    public List<Component> info() {
        return info;
    }

    @Override
    public void serverTick(MachineHost be) {
        if (!(be.getLevel() instanceof ServerLevel level)) {
            return;
        }
        boolean wasConnected = connected;
        connected = isOnSurface(level, be.getBlockPos()) && SatelliteManager.isFreqTaken(level, freq);
        refreshInfo(level);

        if (connected != wasConnected) {
            be.setChanged();
            sync(level, be.getBlockPos());
        } else if (++syncTimer >= SYNC_PERIOD) {
            syncTimer = 0;
            sync(level, be.getBlockPos());
        }
    }

    @Override
    public void clientTick(MachineHost be) {
        prevRot = rot;
        prevLift = lift;
        float targetRot = connected ? ACTIVE_ROT : INACTIVE_ROT;
        float targetLift = connected ? ACTIVE_LIFT : INACTIVE_LIFT;
        rot = approach(rot, targetRot);
        lift = approach(lift, targetLift);
    }

    /** Old {@code TileEntityMachineSatLink.onBlockActivated}: a chip in hand sets the frequency. */
    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand,
                         net.minecraft.core.Direction side) {
        Level level = be.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof ISatChip)) {
            return false;
        }
        freq = ISatChip.getFreqS(held);
        connected = isOnSurface(serverLevel, be.getBlockPos())
            && SatelliteManager.isFreqTaken(serverLevel, freq);
        refreshInfo(serverLevel);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(
                Component.literal("Set frequency to " + freq).withStyle(ChatFormatting.YELLOW));
        }
        serverLevel.playSound(null, be.getBlockPos(), ModSounds.TECH_BLEEP.get(),
            SoundSource.PLAYERS, 1.0F, 1.0F);
        be.setChanged();
        sync(serverLevel, be.getBlockPos());
        return true;
    }

    /** Old {@code updateInfo}: empty while unconnected, otherwise the satellite's own lines. */
    private void refreshInfo(ServerLevel level) {
        if (!connected) {
            info = List.of();
            return;
        }
        Satellite satellite = SatelliteManager.get(level, freq);
        info = satellite == null ? List.of() : List.copyOf(satellite.info(level));
    }

    /**
     * Old check {@code worldObj.getHeightValue(x, z) <= yCoord}: the dish only answers when it is
     * not buried.
     *
     * <p>{@code MOTION_BLOCKING_NO_LEAVES} is the closest 1.20.1 heightmap to the old "solid
     * ground" one (leaves and water do not count), but 1.20.1 heightmaps also count the station
     * itself: {@code getHeight} returns the first free y above the top block, so a station at the
     * surface reports {@code y + 1}. The old 1.7.10 heightmap ignored non-opaque blocks like the
     * machine, so compare against {@code y} after removing the station's own cell ({@code -1}).
     */
    public static boolean isOnSurface(Level level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1
            <= pos.getY();
    }

    private static float approach(float value, float target) {
        if (Math.abs(value - target) <= SPEED) {
            return target;
        }
        return value < target ? value + SPEED : value - SPEED;
    }

    private static void sync(ServerLevel level, BlockPos pos) {
        level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), 3);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.putInt("freq", freq);
        tag.putBoolean("connected", connected);
        ListTag lines = new ListTag();
        for (Component line : info) {
            lines.add(StringTag.valueOf(Component.Serializer.toJson(line)));
        }
        tag.put("info", lines);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        freq = tag.getInt("freq");
        connected = tag.getBoolean("connected");
        List<Component> lines = new ArrayList<>();
        ListTag list = tag.getList("info", StringTag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            Component line = Component.Serializer.fromJson(list.getString(i));
            if (line != null) {
                lines.add(line);
            }
        }
        info = List.copyOf(lines);
    }
}
