package org.ffp.hbm1201machine.common.radio;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code com.hbm.util.NoteBuilder}: encodes a beat as
 * {@code instrument:note:octave[-instrument:note:octave...]}. The radio receiver decodes it into
 * vanilla note-block sounds. Kept in the machine module for A2 (card 50); if addons ever need to
 * send radio signals this moves to {@code com.fireflytech.core.api.radio}.
 */
public final class NoteBuilder {

    private final StringBuilder beat = new StringBuilder();

    private NoteBuilder() {}

    public static NoteBuilder start() {
        return new NoteBuilder();
    }

    public NoteBuilder add(Instrument instrument, Note note, Octave octave) {
        if (!beat.isEmpty()) beat.append('-');
        beat.append(instrument.ordinal()).append(':')
            .append(note.ordinal()).append(':')
            .append(octave.ordinal());
        return this;
    }

    public String end() {
        return beat.toString();
    }

    /** Decodes a beat; any malformed component yields an empty list (old behaviour). */
    public static List<Hit> translate(String beat) {
        String[] hits = beat.split("-");
        List<Hit> notes = new ArrayList<>(hits.length);
        try {
            for (String hit : hits) {
                String[] components = hit.split(":");
                notes.add(new Hit(
                    Instrument.values()[Integer.parseInt(components[0])],
                    Note.values()[Integer.parseInt(components[1])],
                    Octave.values()[Integer.parseInt(components[2])]));
            }
            return notes;
        } catch (Exception ex) {
            return List.of();
        }
    }

    public record Hit(Instrument instrument, Note note, Octave octave) {}

    public enum Instrument {
        PIANO,
        BASSDRUM,
        SNARE,
        CLICKS,
        BASSGUITAR;
    }

    public enum Note {
        F_SHARP,
        G,
        G_SHARP,
        A,
        A_SHARP,
        B,
        C,
        C_SHARP,
        D,
        D_SHARP,
        E,
        F;
    }

    public enum Octave {
        LOW, MID, HIGH;
    }
}
