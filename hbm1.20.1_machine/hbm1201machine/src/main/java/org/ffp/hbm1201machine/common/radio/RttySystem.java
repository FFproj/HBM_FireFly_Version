package org.ffp.hbm1201machine.common.radio;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

/**
 * Old {@code com.hbm.tileentity.network.RTTYSystem} (A2). Channels are published once per server
 * tick from the START phase, so a receiver ticking in the same tick sees a fresh stamp and a
 * sender's message (queued during its own block-entity tick) arrives one tick later — the same
 * contract the old PRE-phase queue had.
 *
 * <p>The public test channel {@code 2012-08-06} plays "Song of Storms" and is injected for every
 * level every tick, exactly like the old system.
 *
 * <p>Lives in the machine module for A2; promote to {@code com.fireflytech.core.api.radio} only when an
 * addon needs to send/receive signals (analysis 277 §3.1).
 */
public final class RttySystem {

    /** Old hard-coded test frequency. */
    public static final String TEST_CHANNEL = "2012-08-06";
    /** A published signal and the tick it was published on. */
    public record Channel(long stamp, Object signal) {}

    private static final Map<ResourceKey<Level>, Map<String, Channel>> PUBLISHED = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<String, Object>> PENDING = new HashMap<>();
    private static long tick;

    private RttySystem() {}

    /** Queues a signal for the next tick. Numeric signals on the same channel are summed. */
    public static void broadcast(Level level, String channel, Object signal) {
        Map<String, Object> pending = PENDING.computeIfAbsent(level.dimension(),
            key -> new HashMap<>());
        if (isNumber(signal) && pending.containsKey(channel) && isNumber(pending.get(channel))) {
            try {
                long first = Long.parseLong(String.valueOf(signal));
                long second = Long.parseLong(String.valueOf(pending.get(channel)));
                pending.put(channel, Long.toString(first + second));
                return;
            } catch (Exception ignored) {
                // fall through to replace
            }
        }
        pending.put(channel, signal);
    }

    /** Signal published on the previous/current tick, or {@code null}. */
    public static Channel listen(Level level, String channel) {
        Map<String, Channel> published = PUBLISHED.get(level.dimension());
        return published == null ? null : published.get(channel);
    }

    /** Logical tick of the last {@link #publish}; receivers compare against this. */
    public static long currentTick() {
        return tick;
    }

    /** Moves the pending queue into the readable map and injects the test channel. */
    public static void publish(MinecraftServer server) {
        if (server == null) return;
        tick++;
        for (ServerLevel level : server.getAllLevels()) {
            Map<String, Channel> published = PUBLISHED.computeIfAbsent(level.dimension(),
                key -> new HashMap<>());
            Map<String, Object> pending = PENDING.remove(level.dimension());
            if (pending != null) {
                for (Map.Entry<String, Object> entry : pending.entrySet()) {
                    published.put(entry.getKey(), new Channel(tick, entry.getValue()));
                }
            }
            published.put(TEST_CHANNEL, new Channel(tick, getTestSender(tick)));
        }
        PENDING.clear();
    }

    private static boolean isNumber(Object value) {
        if (value == null) return false;
        try {
            Long.parseLong(String.valueOf(value));
            return true;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    /** Song of Storms at 300 BPM (old {@code getTestSender}). */
    public static Object getTestSender(long timeStamp) {
        int tempo = 4;
        int time = (int) (timeStamp % (tempo * 160));

        NoteBuilder.Instrument flute = NoteBuilder.Instrument.PIANO;
        NoteBuilder.Instrument accordion = NoteBuilder.Instrument.BASSGUITAR;

        if (time == tempo * 0) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 2) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 4) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).end();

        if (time == tempo * 6) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 8) return NoteBuilder.start().add(accordion, NoteBuilder.Note.E, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.LOW).end();

        if (time == tempo * 12) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 14) return NoteBuilder.start().add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.MID).end();
        if (time == tempo * 16) return NoteBuilder.start().add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.MID).end();

        if (time == tempo * 18) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 20) return NoteBuilder.start().add(accordion, NoteBuilder.Note.E, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.LOW).end();

        if (time == tempo * 24) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 26) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 28) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).end();

        if (time == tempo * 30) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 32) return NoteBuilder.start().add(accordion, NoteBuilder.Note.E, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.LOW).end();

        if (time == tempo * 36) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 38) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 40) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).end();

        if (time == tempo * 42) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 44) return NoteBuilder.start().add(accordion, NoteBuilder.Note.E, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.LOW).end();

        if (time == tempo * 48) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 50) return NoteBuilder.start().add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 52) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.MID).end();
        if (time == tempo * 54) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).end();

        if (time == tempo * 56) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 58) return NoteBuilder.start().add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 60) return NoteBuilder.start().add(accordion, NoteBuilder.Note.E, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.MID).end();

        if (time == tempo * 64) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.E, NoteBuilder.Octave.MID).end();
        if (time == tempo * 66) return NoteBuilder.start().add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.MID).end();
        if (time == tempo * 67) return NoteBuilder.start().add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.MID).end();
        if (time == tempo * 68) return NoteBuilder.start().add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.E, NoteBuilder.Octave.MID).end();
        if (time == tempo * 69) return NoteBuilder.start().add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.MID).end();

        if (time == tempo * 70) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.E, NoteBuilder.Octave.MID).end();
        if (time == tempo * 71) return NoteBuilder.start().add(flute, NoteBuilder.Note.B, NoteBuilder.Octave.MID).end();
        if (time == tempo * 72) return NoteBuilder.start().add(accordion, NoteBuilder.Note.E, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.A, NoteBuilder.Octave.MID).end();

        if (time == tempo * 76) return NoteBuilder.start().add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.A, NoteBuilder.Octave.MID).end();
        if (time == tempo * 78) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 80) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 81) return NoteBuilder.start().add(flute, NoteBuilder.Note.G, NoteBuilder.Octave.MID).end();

        if (time == tempo * 82) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.A, NoteBuilder.Octave.MID).end();
        if (time == tempo * 84) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).end();

        if (time == tempo * 88) return NoteBuilder.start().add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.A, NoteBuilder.Octave.MID).end();
        if (time == tempo * 90) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 92) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 93) return NoteBuilder.start().add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.G, NoteBuilder.Octave.MID).end();

        if (time == tempo * 94) return NoteBuilder.start().add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.E, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 96) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).end();

        if (time == tempo * 100) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 101) return NoteBuilder.start().add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 102) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.MID).end();
        if (time == tempo * 104) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.MID).end();

        if (time == tempo * 106) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 107) return NoteBuilder.start().add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 108) return NoteBuilder.start().add(accordion, NoteBuilder.Note.E, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.MID).end();

        if (time == tempo * 112) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.E, NoteBuilder.Octave.MID).end();
        if (time == tempo * 114) return NoteBuilder.start().add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.MID).end();
        if (time == tempo * 115) return NoteBuilder.start().add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.MID).end();
        if (time == tempo * 116) return NoteBuilder.start().add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.E, NoteBuilder.Octave.MID).end();
        if (time == tempo * 117) return NoteBuilder.start().add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.MID).end();

        if (time == tempo * 118) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.E, NoteBuilder.Octave.MID).end();
        if (time == tempo * 119) return NoteBuilder.start().add(flute, NoteBuilder.Note.C, NoteBuilder.Octave.MID).end();
        if (time == tempo * 120) return NoteBuilder.start().add(accordion, NoteBuilder.Note.E, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.B, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.A, NoteBuilder.Octave.MID).end();

        if (time == tempo * 124) return NoteBuilder.start().add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.A, NoteBuilder.Octave.MID).end();
        if (time == tempo * 126) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 128) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.MID).add(flute, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 129) return NoteBuilder.start().add(flute, NoteBuilder.Note.G, NoteBuilder.Octave.MID).end();

        if (time == tempo * 130) return NoteBuilder.start().add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.A, NoteBuilder.Octave.MID).end();
        if (time == tempo * 132) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.E, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.MID).add(accordion, NoteBuilder.Note.G, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 134) return NoteBuilder.start().add(flute, NoteBuilder.Note.A, NoteBuilder.Octave.MID).end();

        if (time == tempo * 136) return NoteBuilder.start().add(accordion, NoteBuilder.Note.C, NoteBuilder.Octave.LOW).add(flute, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).end();
        if (time == tempo * 138) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.MID).end();
        if (time == tempo * 140) return NoteBuilder.start().add(accordion, NoteBuilder.Note.D, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.F, NoteBuilder.Octave.LOW).add(accordion, NoteBuilder.Note.A, NoteBuilder.Octave.MID).end();

        return "";
    }
}
