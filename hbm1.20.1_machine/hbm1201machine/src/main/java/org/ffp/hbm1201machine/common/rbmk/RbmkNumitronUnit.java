package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.radio.RttySystem;

/** One old {@code TileEntityRBMKNumitron.DisplayUnit}: two seven-segment displays. */
public final class RbmkNumitronUnit {

    public static final int CHANNEL_LENGTH = 32;

    private boolean active;
    private boolean polling;
    private String label;
    private String channel = "";
    private long value;
    private boolean leadingZeroes = true;
    private long activeDigits = 0b01111111L;
    private boolean shortenNumber = true;

    public RbmkNumitronUnit(int index) {
        label = "Display " + (index + 1);
    }

    public boolean active() { return active; }
    public boolean polling() { return polling; }
    public String label() { return label; }
    public String channel() { return channel; }
    public long value() { return value; }
    public boolean leadingZeroes() { return leadingZeroes; }
    public long activeDigits() { return activeDigits; }
    public boolean shortenNumber() { return shortenNumber; }

    public void setActive(boolean value) { active = value; }
    public void setPolling(boolean value) { polling = value; }
    public void setLabel(String value) {
        label = value == null ? "" : value.substring(0, Math.min(30, value.length()));
    }
    public void setChannel(String value) {
        channel = value == null ? "" : value.substring(0,
            Math.min(CHANNEL_LENGTH, value.length()));
    }
    public void setLeadingZeroes(boolean value) { leadingZeroes = value; }
    public void setActiveDigits(long value) {
        activeDigits = Math.max(0L, Math.min(127L, value));
    }
    public void setShortenNumber(boolean value) { shortenNumber = value; }
    public void setValue(long value) { this.value = value; }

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
        String prefix = "rbmkNumitron" + index;
        tag.putBoolean(prefix + "Active", active);
        tag.putBoolean(prefix + "Polling", polling);
        tag.putString(prefix + "Label", label);
        tag.putString(prefix + "Channel", channel);
        tag.putLong(prefix + "Value", value);
        tag.putBoolean(prefix + "LeadingZeroes", leadingZeroes);
        tag.putLong(prefix + "ActiveDigits", activeDigits);
        tag.putBoolean(prefix + "ShortenNumber", shortenNumber);
    }

    public void load(CompoundTag tag, int index) {
        String prefix = "rbmkNumitron" + index;
        active = tag.getBoolean(prefix + "Active");
        polling = tag.getBoolean(prefix + "Polling");
        label = tag.contains(prefix + "Label") ? tag.getString(prefix + "Label") : label;
        channel = tag.getString(prefix + "Channel");
        value = tag.getLong(prefix + "Value");
        leadingZeroes = !tag.contains(prefix + "LeadingZeroes")
            || tag.getBoolean(prefix + "LeadingZeroes");
        activeDigits = tag.contains(prefix + "ActiveDigits")
            ? tag.getLong(prefix + "ActiveDigits") : 0b01111111L;
        shortenNumber = !tag.contains(prefix + "ShortenNumber")
            || tag.getBoolean(prefix + "ShortenNumber");
    }
}
