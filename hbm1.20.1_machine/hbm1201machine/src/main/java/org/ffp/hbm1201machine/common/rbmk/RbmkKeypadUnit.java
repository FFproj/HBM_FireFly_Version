package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.radio.RttySystem;

/** One old {@code TileEntityRBMKKeyPad.KeyUnit}. */
public final class RbmkKeypadUnit {

    public static final int CHANNEL_LENGTH = 32;
    public static final int COMMAND_LENGTH = 32;

    private boolean active;
    private boolean polling;
    private boolean pressed;
    private int color;
    private String label;
    private String channel = "";
    private String command = "";
    private int clickTimer;

    public RbmkKeypadUnit(int index) {
        color = switch (index) {
            case 0 -> 0xFF0000;
            case 1 -> 0xFFFF00;
            case 2 -> 0x0080FF;
            default -> 0x00FF00;
        };
        label = "Button " + (index + 1);
    }

    public boolean active() { return active; }
    public boolean polling() { return polling; }
    public boolean pressed() { return pressed; }
    public int color() { return color; }
    public String label() { return label; }
    public String channel() { return channel; }
    public String command() { return command; }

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
    public void setCommand(String value) {
        command = value == null ? "" : value.substring(0,
            Math.min(COMMAND_LENGTH, value.length()));
    }

    public boolean canSend() {
        return !channel.isEmpty() && !command.isEmpty();
    }

    /** Old click(): non-polling sends once and lights for 7 ticks; polling toggles. */
    public void click(Level level) {
        if (level == null || level.isClientSide || !active) return;
        if (!polling) {
            if (canSend()) RttySystem.broadcast(level, channel, command);
            pressed = true;
            clickTimer = 7;
        } else {
            pressed = !pressed;
        }
    }

    /** Old update(): polling held keys resend every tick; non-polling release timer. */
    public void update(Level level) {
        if (level == null || level.isClientSide || !active) return;
        if (polling && pressed) {
            if (canSend()) RttySystem.broadcast(level, channel, command);
        }
        if (!polling && pressed && clickTimer-- <= 0) {
            pressed = false;
        }
    }

    public void save(CompoundTag tag, int index) {
        String prefix = "rbmkKeypad" + index;
        tag.putBoolean(prefix + "Active", active);
        tag.putBoolean(prefix + "Polling", polling);
        tag.putBoolean(prefix + "Pressed", pressed);
        tag.putInt(prefix + "Color", color);
        tag.putString(prefix + "Label", label);
        tag.putString(prefix + "Channel", channel);
        tag.putString(prefix + "Command", command);
        tag.putInt(prefix + "Timer", clickTimer);
    }

    public void load(CompoundTag tag, int index) {
        String prefix = "rbmkKeypad" + index;
        active = tag.getBoolean(prefix + "Active");
        polling = tag.getBoolean(prefix + "Polling");
        pressed = tag.getBoolean(prefix + "Pressed");
        color = tag.contains(prefix + "Color") ? tag.getInt(prefix + "Color") : color;
        label = tag.contains(prefix + "Label") ? tag.getString(prefix + "Label") : label;
        channel = tag.getString(prefix + "Channel");
        command = tag.getString(prefix + "Command");
        clickTimer = tag.getInt(prefix + "Timer");
    }
}
