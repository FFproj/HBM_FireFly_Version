package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.radio.RttySystem;

/** One old {@code TileEntityRBMKLever.LeverUnit}. */
public final class RbmkLeverUnit {

    public static final int CHANNEL_LENGTH = 32;
    public static final int COMMAND_LENGTH = 32;
    private static final float FLIP_SPEED = 1.0F / 10.0F;

    private boolean active;
    private boolean polling;
    private String label;
    private String channel = "";
    private String commandOn = "";
    private String commandOff = "";
    private boolean turningOn;
    private float flipProgress;

    public RbmkLeverUnit(int index) {
        label = "Lever " + (index + 1);
    }

    public boolean active() { return active; }
    public boolean polling() { return polling; }
    public String label() { return label; }
    public String channel() { return channel; }
    public String commandOn() { return commandOn; }
    public String commandOff() { return commandOff; }
    public boolean state() { return flipProgress >= 1.0F; }
    public float progress() { return flipProgress; }

    public void setActive(boolean value) { active = value; }
    public void setPolling(boolean value) { polling = value; }
    public void setLabel(String value) {
        label = value == null ? "" : value.substring(0, Math.min(15, value.length()));
    }
    public void setChannel(String value) {
        channel = value == null ? "" : value.substring(0,
            Math.min(CHANNEL_LENGTH, value.length()));
    }
    public void setCommandOn(String value) {
        commandOn = value == null ? "" : value.substring(0,
            Math.min(COMMAND_LENGTH, value.length()));
    }
    public void setCommandOff(String value) {
        commandOff = value == null ? "" : value.substring(0,
            Math.min(COMMAND_LENGTH, value.length()));
    }

    public void click(Level level, BlockPos pos) {
        if (!active) return;
        // Old click(): only a lever resting at an end position plays the start sound.
        if (flipProgress <= 0.0F || flipProgress >= 1.0F) {
            play(level, pos, org.ffp.hbm1201machine.common.init.ModSounds.LEVER_START.get(),
                1.0F);
        }
        turningOn = !turningOn;
    }

    private static void play(Level level, BlockPos pos,
                             net.minecraft.sounds.SoundEvent sound, float volume) {
        if (level == null) return;
        level.playSound(null, pos, sound,
            net.minecraft.sounds.SoundSource.BLOCKS, volume, 1.0F);
    }

    private boolean canSend(String command) {
        return !channel.isEmpty() && !command.isEmpty();
    }

    /** Old update(): polling sends while held; transitions send one message. */
    public void update(Level level, BlockPos pos) {
        if (level == null || level.isClientSide || !active) return;
        if (polling) {
            if (flipProgress >= 1.0F && canSend(commandOn)) {
                RttySystem.broadcast(level, channel, commandOn);
            }
            if (flipProgress <= 0.0F && canSend(commandOff)) {
                RttySystem.broadcast(level, channel, commandOff);
            }
        }
        boolean reachedEnd = false;
        if (turningOn && flipProgress < 1.0F) {
            flipProgress += FLIP_SPEED;
            if (flipProgress >= 1.0F) {
                flipProgress = 1.0F;
                reachedEnd = true;
                if (!polling && canSend(commandOn)) {
                    RttySystem.broadcast(level, channel, commandOn);
                }
            }
        } else if (!turningOn && flipProgress > 0.0F) {
            flipProgress -= FLIP_SPEED;
            if (flipProgress <= 0.0F) {
                flipProgress = 0.0F;
                reachedEnd = true;
                if (!polling && canSend(commandOff)) {
                    RttySystem.broadcast(level, channel, commandOff);
                }
            }
        }
        if (reachedEnd) {
            // Old endpoint branch: lever stop plus the arc flash.
            play(level, pos, org.ffp.hbm1201machine.common.init.ModSounds.LEVER_STOP.get(),
                0.5F);
            play(level, pos, org.ffp.hbm1201machine.common.init.ModSounds.SPARK.get(), 1.0F);
        }
    }

    public void save(CompoundTag tag, int index) {
        String prefix = "rbmkLever" + index;
        tag.putBoolean(prefix + "Active", active);
        tag.putBoolean(prefix + "Polling", polling);
        tag.putString(prefix + "Label", label);
        tag.putString(prefix + "Channel", channel);
        tag.putString(prefix + "CommandOn", commandOn);
        tag.putString(prefix + "CommandOff", commandOff);
        tag.putBoolean(prefix + "TurningOn", turningOn);
        tag.putFloat(prefix + "Progress", flipProgress);
    }

    public void load(CompoundTag tag, int index) {
        String prefix = "rbmkLever" + index;
        active = tag.getBoolean(prefix + "Active");
        polling = tag.getBoolean(prefix + "Polling");
        label = tag.contains(prefix + "Label") ? tag.getString(prefix + "Label") : label;
        channel = tag.getString(prefix + "Channel");
        commandOn = tag.getString(prefix + "CommandOn");
        commandOff = tag.getString(prefix + "CommandOff");
        turningOn = tag.getBoolean(prefix + "TurningOn");
        flipProgress = tag.getFloat(prefix + "Progress");
    }
}
