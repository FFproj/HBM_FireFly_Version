package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.radio.RttySystem;

/** One old {@code TileEntityRBMKGraph.GraphUnit}: 30 values sampled twice per second. */
public final class RbmkGraphUnit {

    public static final int VALUES = 30;
    public static final int CHANNEL_LENGTH = 32;

    private boolean active;
    private boolean polling;
    private String label;
    private String channel = "";
    private final long[] values = new long[VALUES];
    private long min;
    private boolean minBound;
    private long max;
    private boolean maxBound;

    public RbmkGraphUnit(int index) {
        label = "Graph " + (index + 1);
    }

    public boolean active() { return active; }
    public boolean polling() { return polling; }
    public String label() { return label; }
    public String channel() { return channel; }
    public long[] values() { return values; }
    public long min() { return min; }
    public boolean minBound() { return minBound; }
    public long max() { return max; }
    public boolean maxBound() { return maxBound; }

    public void setActive(boolean value) { active = value; }
    public void setPolling(boolean value) { polling = value; }
    public void setLabel(String value) {
        label = value == null ? "" : value.substring(0, Math.min(30, value.length()));
    }
    public void setChannel(String value) {
        channel = value == null ? "" : value.substring(0,
            Math.min(CHANNEL_LENGTH, value.length()));
    }
    public void setMin(long value, boolean bound) { min = value; minBound = bound; }
    public void setMax(long value, boolean bound) { max = value; maxBound = bound; }

    /** Old updateEntity samples every ten world ticks (2 values/s). */
    public void update(Level level) {
        if (level == null || level.isClientSide || !active || channel.isEmpty()) return;
        if (level.getGameTime() % 10L != 0L) return;
        RttySystem.Channel signal = RttySystem.listen(level, channel);
        if (signal != null && signal.stamp() < RttySystem.currentTick() - 1L) {
            signal = null;
        }
        if (signal != null && signal.signal() != null) {
            try {
                pushValue(Long.parseLong(String.valueOf(signal.signal())));
            } catch (NumberFormatException ex) {
                pushValue(0);
            }
        } else if (polling) {
            pushValue(0);
        }
    }

    public void pushValue(long value) {
        System.arraycopy(values, 1, values, 0, VALUES - 1);
        values[VALUES - 1] = value;
    }

    public void save(CompoundTag tag, int index) {
        String prefix = "rbmkGraph" + index;
        tag.putBoolean(prefix + "Active", active);
        tag.putBoolean(prefix + "Polling", polling);
        tag.putString(prefix + "Label", label);
        tag.putString(prefix + "Channel", channel);
        tag.putLongArray(prefix + "Values", values);
        tag.putLong(prefix + "Min", min);
        tag.putBoolean(prefix + "MinBound", minBound);
        tag.putLong(prefix + "Max", max);
        tag.putBoolean(prefix + "MaxBound", maxBound);
    }

    public void load(CompoundTag tag, int index) {
        String prefix = "rbmkGraph" + index;
        active = tag.getBoolean(prefix + "Active");
        polling = tag.getBoolean(prefix + "Polling");
        label = tag.contains(prefix + "Label") ? tag.getString(prefix + "Label") : label;
        channel = tag.getString(prefix + "Channel");
        long[] stored = tag.getLongArray(prefix + "Values");
        java.util.Arrays.fill(values, 0L);
        System.arraycopy(stored, 0, values, 0, Math.min(VALUES, stored.length));
        min = tag.getLong(prefix + "Min");
        minBound = tag.getBoolean(prefix + "MinBound");
        max = tag.getLong(prefix + "Max");
        maxBound = tag.getBoolean(prefix + "MaxBound");
    }
}
