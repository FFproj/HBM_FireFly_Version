package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.menu.RadioRecMenu;
import org.ffp.hbm1201machine.common.radio.NoteBuilder;
import org.ffp.hbm1201machine.common.radio.RttySystem;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code TileEntityRadioRec} (A2): listens to one RTTY channel and plays the encoded beat as
 * vanilla note-block sounds. The old tile entity checked that the channel was published in the
 * current server tick (the PRE-phase queue's stamp); {@link RttySystem#publish} reproduces that.
 *
 * <p>The GUI is a custom {@link RadioRecMenu}/{@code RadioRecScreen} (text field + save/toggle),
 * and {@code RadioControlPacket} writes the channel/isOn back on the server.
 */
public final class RadioRecBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "radiorec";
    /** Cap per tick (analysis 277 §5: a sender can push every tick). */
    public static final int MAX_NOTES_PER_TICK = 8;
    /** Old GUI {@code setMaxStringLength(10)}. */
    public static final int MAX_CHANNEL_LENGTH = 10;

    private String channel = "";
    private boolean on;
    private int notesThisTick;
    private long notesPlayed;

    @Override
    public void serverTick(MachineHost be) {
        notesThisTick = 0;
        if (!on || channel.isEmpty()) return;
        Level level = be.getLevel();
        if (level == null) return;
        RttySystem.Channel published = RttySystem.listen(level, channel);
        if (published == null || published.stamp() != RttySystem.currentTick()) return;

        List<NoteBuilder.Hit> hits = NoteBuilder.translate(String.valueOf(published.signal()));
        int count = Math.min(hits.size(), MAX_NOTES_PER_TICK);
        BlockPos pos = be.getBlockPos();
        for (int i = 0; i < count; i++) {
            NoteBuilder.Hit hit = hits.get(i);
            int noteId = hit.note().ordinal() + hit.octave().ordinal() * 12;
            float pitch = (float) Math.pow(2.0D, (noteId - 12) / 12.0D);
            SoundEvent sound = switch (hit.instrument()) {
                case PIANO -> SoundEvents.NOTE_BLOCK_HARP.value();
                case BASSDRUM -> SoundEvents.NOTE_BLOCK_BASEDRUM.value();
                case SNARE -> SoundEvents.NOTE_BLOCK_SNARE.value();
                case CLICKS -> SoundEvents.NOTE_BLOCK_HAT.value();
                case BASSGUITAR -> SoundEvents.NOTE_BLOCK_BASS.value();
            };
            // Old playSoundEffect volume 3, at the block centre.
            level.playSound(null, pos, sound, SoundSource.RECORDS, 3.0F, pitch);
        }
        notesThisTick = count;
        notesPlayed += count;
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        // Send the current channel/isOn to the opener before the screen packet (old networkPackNT
        // kept the client TE in sync; sendBlockUpdated carries the behaviour NBT).
        Level level = be.getLevel();
        if (level != null && !level.isClientSide) {
            BlockState state = level.getBlockState(be.getBlockPos());
            level.sendBlockUpdated(be.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
        return new RadioRecMenu(windowId, inventory, be);
    }

    @Override
    public void save(net.minecraft.nbt.CompoundTag tag, MachineHost be) {
        tag.putString("channel", channel);
        tag.putBoolean("isOn", on);
    }

    @Override
    public void load(net.minecraft.nbt.CompoundTag tag, MachineHost be) {
        channel = sanitize(tag.getString("channel"));
        on = tag.getBoolean("isOn");
    }

    public String channel() {
        return channel;
    }

    public boolean on() {
        return on;
    }

    public long notesPlayed() {
        return notesPlayed;
    }

    public int notesThisTick() {
        return notesThisTick;
    }

    /** Applies a control-packet update (server side). Returns true when something changed. */
    public boolean applyControl(String channel, boolean on) {
        String clean = sanitize(channel);
        if (clean.equals(this.channel) && on == this.on) return false;
        this.channel = clean;
        this.on = on;
        return true;
    }

    /** Old text field allowed 10 characters; trim so NBT/network data stays bounded. */
    public static String sanitize(String value) {
        if (value == null) return "";
        String trimmed = value.trim();
        return trimmed.length() <= MAX_CHANNEL_LENGTH
            ? trimmed : trimmed.substring(0, MAX_CHANNEL_LENGTH);
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(statusText().getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(on ? MachineStatus.WORKING : MachineStatus.IDLE, statusText());
    }

    private Component statusText() {
        return Component.translatable("status.hbm1201machine.radiorec.line",
            channel.isEmpty() ? "—" : channel,
            Component.translatable(on
                ? "status.hbm1201machine.radiorec.on"
                : "status.hbm1201machine.radiorec.off"),
            notesPlayed);
    }
}
