package com.fireflytech.core.api.satellite;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * One satellite instance stored in {@code SatelliteSavedData} (old {@code com.hbm.saveddata
 * .satellites.Satellite}). A satellite is created by its {@link SatelliteType}, persisted with the
 * world and optionally triggered by items/commands through the hooks below.
 *
 * <p>The instance data lives in {@link #writeToNbt(CompoundTag)} / {@link #readFromNbt(CompoundTag)}.
 * The base implementation persists the shared target coordinates and the last command result, so
 * subclasses that override the NBT methods must call {@code super}.
 *
 * <p>Since B1 the old ROR command surface is available through {@link #onCommand(ServerLevel,
 * String...)}: the base class handles {@code settarget/gettarget/gettargetx/gettargetz}, and
 * {@link #onCommandImpl(ServerLevel, String...)} handles type-specific commands. The text result of
 * the last command is exposed by {@link #commandResult()} (old field {@code tx}).
 */
public abstract class Satellite {

    public static final String CMD_SETTARGET = "settarget";
    public static final String CMD_GETTARGET = "gettarget";
    public static final String CMD_GETTARGETX = "gettargetx";
    public static final String CMD_GETTARGETZ = "gettargetz";

    private int targetX;
    private int targetZ;
    private String tx = "";

    /** Old {@code driveInput}/{@code driveOutput}: the drive types this satellite has ready. */
    @Nullable
    private String driveInput;
    @Nullable
    private String driveOutput;

    /** Registered type of this instance. Must stay stable for the lifetime of the satellite. */
    public abstract @NotNull SatelliteType type();

    /** Control surface exposed to interface/designator items (old {@code satIface}). */
    public SatelliteInterface interfaceType() {
        return SatelliteInterface.NONE;
    }

    /** Capabilities shown by the interface panel (old {@code ifaceAcs}). */
    public Set<SatelliteAction> actions() {
        return Collections.emptySet();
    }

    // ------------------------------------------------------------- target state

    public final int targetX() {
        return targetX;
    }

    public final int targetZ() {
        return targetZ;
    }

    /** Old {@code setTarget}: the map column the satellite scans or acts on. */
    public final void setTarget(int x, int z) {
        this.targetX = x;
        this.targetZ = z;
    }

    /**
     * Old {@code SatelliteBase.getInfo}: the lines a ground station shows for this satellite.
     * The default is the type's item name; satellites with live state (Horizons spent, miner
     * progress) append their own status line.
     */
    public List<Component> info(Level level) {
        Item item = type().item();
        Component name = item == null
            ? Component.literal(type().id().getPath())
            : Component.translatable(item.getDescriptionId());
        return List.of(name);
    }

    /** Text result of the last command (old {@code tx}); empty when the command produced none. */
    public final String commandResult() {
        return tx;
    }

    protected final void setCommandResult(@Nullable String result) {
        this.tx = result == null ? "" : result;
    }

    // ---------------------------------------------------------------- commands

    /** Old {@code SatelliteBase.onCommand}: target commands first, then the type-specific ones. */
    public final void onCommand(ServerLevel level, String... cmd) {
        onCommandTarget(level, cmd);
        onCommandImpl(level, cmd);
    }

    /** Old {@code onCommandTarget}: {@code settarget x z}, {@code settarget x y z}, getters. */
    protected void onCommandTarget(ServerLevel level, String... cmd) {
        if (cmd.length == 0) {
            return;
        }
        switch (cmd[0]) {
            case CMD_SETTARGET -> {
                if (cmd.length == 3) {
                    Integer x = parseInt(cmd[1]);
                    Integer z = parseInt(cmd[2]);
                    if (x != null && z != null) {
                        setTarget(x, z);
                    }
                } else if (cmd.length == 4) {
                    // Old accepted an optional Y column and used args 1 and 3.
                    Integer x = parseInt(cmd[1]);
                    Integer z = parseInt(cmd[3]);
                    if (x != null && z != null) {
                        setTarget(x, z);
                    }
                }
            }
            case CMD_GETTARGET -> setCommandResult(targetX + ";" + targetZ);
            case CMD_GETTARGETX -> setCommandResult(Integer.toString(targetX));
            case CMD_GETTARGETZ -> setCommandResult(Integer.toString(targetZ));
            default -> {
                // Not a target command; onCommandImpl decides.
            }
        }
    }

    /** Type-specific command hook. The default ignores every command. */
    protected void onCommandImpl(ServerLevel level, String... cmd) {
    }

    /** Old {@code IRORInteractive.parseInt}: integer first, then a rounded double. */
    protected static @Nullable Integer parseInt(String raw) {
        String value = raw.trim();
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            try {
                return (int) Math.round(Double.parseDouble(value));
            } catch (NumberFormatException ignoredAgain) {
                return null;
            }
        }
    }

    /**
     * Old {@code IRORInteractive.parseInt(cmd, 1, size)} followed by the usual {@code - 1}:
     * 1-based user index into a list, or {@code null} when out of range.
     */
    protected static @Nullable Integer parseIndex(String raw, int size) {
        if (size <= 0) {
            return null;
        }
        Integer value = parseInt(raw);
        if (value == null || value < 1 || value > size) {
            return null;
        }
        return value - 1;
    }

    // -------------------------------------------------------------- persistence

    /** Writes instance data. Subclasses overriding this must call {@code super}. */
    public void writeToNbt(CompoundTag tag) {
        tag.putInt("targetX", targetX);
        tag.putInt("targetZ", targetZ);
        if (!tx.isEmpty()) {
            tag.putString("tx", tx);
        }
        if (driveInput != null) tag.putString("driveInput", driveInput);
        if (driveOutput != null) tag.putString("driveOutput", driveOutput);
    }

    /** Reads instance data written by {@link #writeToNbt(CompoundTag)}. */
    public void readFromNbt(CompoundTag tag) {
        targetX = tag.getInt("targetX");
        targetZ = tag.getInt("targetZ");
        tx = tag.getString("tx");
        driveInput = tag.contains("driveInput") ? tag.getString("driveInput") : null;
        driveOutput = tag.contains("driveOutput") ? tag.getString("driveOutput") : null;
    }

    // ------------------------------------------------------------- drive data

    /** Old {@code SatelliteBase.hasData}: a drive input/output pair is queued. */
    public boolean hasData(Level level) {
        return driveInput != null && driveOutput != null;
    }

    /** Old {@code getOutputData}: the queued output type for {@code input}, else {@code null}. */
    @Nullable
    public String getOutputData(@Nullable String input) {
        if (input == null || driveInput == null || driveOutput == null) return null;
        return input.equals(driveInput) ? driveOutput : null;
    }

    public void produceData(@Nullable String input, @Nullable String output) {
        driveInput = input;
        driveOutput = output;
    }

    public void consumeData() {
        driveInput = null;
        driveOutput = null;
    }

    /** Old {@code onUpdateTick}: called by the level's satellite driver. */
    public void tick(Level level) {
    }

    // ----------------------------------------------------------------- hooks

    /**
     * Called once when the satellite reaches orbit (old {@code Satellite.orbit}). The base sets the
     * target column to the launch position, like the old implementation.
     */
    public void onOrbit(ServerLevel level, double x, double y, double z) {
        setTarget((int) Math.floor(x), (int) Math.floor(z));
    }

    /**
     * Called when a satellite interface panel clicks a map coordinate.
     *
     * @param x world X of the clicked map column
     * @param z world Z of the clicked map column
     */
    public void onClick(ServerLevel level, int x, int z) {
    }

    /**
     * Called when a coordinate-designator item sends a coordinate action.
     *
     * @param player the player who used the item
     * @param y      only meaningful for types declaring {@code HAS_Y}
     */
    public void onCoordAction(ServerLevel level, @Nullable ServerPlayer player, int x, int y, int z) {
    }
}
