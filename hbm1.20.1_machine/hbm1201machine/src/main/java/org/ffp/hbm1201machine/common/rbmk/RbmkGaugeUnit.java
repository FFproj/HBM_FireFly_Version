package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.radio.RttySystem;

/**
 * One old {@code TileEntityRBMKGauge.GaugeUnit}: a colour, label, RTTY channel, range and current
 * needle value. Config is edited in the gauge GUI; the value is polled from the RTTY system on the
 * server and synced to clients through the block-entity update tag.
 */
public final class RbmkGaugeUnit {

    public static final int CHANNEL_LENGTH = 32;

    private boolean active;
    private boolean polling;
    private int color;
    private String label;
    private String channel = "";
    private long min;
    private long max = 100;
    private long value;

    public RbmkGaugeUnit(int index) {
        this.color = switch (index) {
            case 0 -> 0x800000;
            case 1 -> 0x804000;
            case 2 -> 0x808000;
            default -> 0x000080;
        };
        this.label = "Gauge " + (index + 1);
    }

    public boolean active() { return active; }
    public boolean polling() { return polling; }
    public int color() { return color; }
    public String label() { return label; }
    public String channel() { return channel; }
    public long min() { return min; }
    public long max() { return max; }
    public long value() { return value; }

    public void setActive(boolean value) { active = value; }
    public void setPolling(boolean value) { polling = value; }
    public void setColor(int value) { color = Math.max(0, Math.min(0xFFFFFF, value)); }
    public void setLabel(String value) {
        label = value == null ? "" : value.substring(0, Math.min(15, value.length()));
    }
    public void setChannel(String value) {
        channel = value == null ? "" : value.substring(0,
            Math.min(CHANNEL_LENGTH, value.length()));
    }
    public void setMin(long value) { min = value; }
    public void setMax(long value) { max = value; }
    public void setValue(long value) { this.value = value; }

    /** Old {@code GaugeUnit#update}: read one RTTY channel, polling zeros a missing signal. */
    public void update(Level level) {
        if (level == null || level.isClientSide || !active || channel.isEmpty()) return;
        RttySystem.Channel signal = RttySystem.listen(level, channel);
        if (signal != null && signal.stamp() < RttySystem.currentTick() - 1L) {
            signal = null;
        }
        if (signal != null && signal.signal() != null) {
            try {
                value = Long.parseLong(String.valueOf(signal.signal()));
            } catch (NumberFormatException ex) {
                value = 0;
            }
        } else if (polling) {
            value = 0;
        }
    }

    public void save(CompoundTag tag, int index) {
        String prefix = "rbmkGauge" + index;
        tag.putBoolean(prefix + "Active", active);
        tag.putBoolean(prefix + "Polling", polling);
        tag.putInt(prefix + "Color", color);
        tag.putString(prefix + "Label", label);
        tag.putString(prefix + "Channel", channel);
        tag.putLong(prefix + "Min", min);
        tag.putLong(prefix + "Max", max);
        tag.putLong(prefix + "Value", value);
    }

    public void load(CompoundTag tag, int index) {
        String prefix = "rbmkGauge" + index;
        active = tag.getBoolean(prefix + "Active");
        polling = tag.getBoolean(prefix + "Polling");
        color = tag.contains(prefix + "Color") ? tag.getInt(prefix + "Color") : color;
        label = tag.contains(prefix + "Label") ? tag.getString(prefix + "Label") : label;
        channel = tag.getString(prefix + "Channel");
        min = tag.getLong(prefix + "Min");
        max = tag.contains(prefix + "Max") ? tag.getLong(prefix + "Max") : 100L;
        value = tag.getLong(prefix + "Value");
    }
}
