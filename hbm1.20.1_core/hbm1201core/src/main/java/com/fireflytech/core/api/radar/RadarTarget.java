package com.fireflytech.core.api.radar;

import net.minecraft.network.FriendlyByteBuf;

/**
 * One radar blip. Shared by the server scan, the network packet and the client display cache, so
 * addon screens and first-party screens render the same data.
 */
public record RadarTarget(
    String name,
    /** Translation key resolved client-side, or {@code null} for player/free-text names. */
    String nameKey,
    int blipLevel,
    int x,
    int y,
    int z,
    int dim,
    int entityId,
    boolean redstone
) {

    /** Backward-compatible constructor for callers that have no translation key. */
    public RadarTarget(String name, int blipLevel, int x, int y, int z, int dim,
                       int entityId, boolean redstone) {
        this(name, null, blipLevel, x, y, z, dim, entityId, redstone);
    }

    /** Old-style display name for server-side consumers (satellites, logs). */
    public String displayName() {
        return name;
    }

    /** Old {@code IRadarDetectableNT} blip constants (sprite row and tier-mode redstone level). */
    public static final int TIER0 = 0;
    public static final int TIER1 = 1;
    public static final int TIER2 = 2;
    public static final int TIER3 = 3;
    public static final int TIER4 = 4;
    public static final int TIER10 = 5;
    public static final int TIER10_15 = 6;
    public static final int TIER15 = 7;
    public static final int TIER15_20 = 8;
    public static final int TIER20 = 9;
    public static final int TIER_AB = 10;
    /** Old {@code IRadarDetectableNT.PLAYER}. */
    public static final int PLAYER = 11;
    public static final int ARTY = 12;
    /** Old {@code IRadarDetectableNT.SPECIAL}. */
    public static final int SPECIAL = 13;

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(name);
        buf.writeUtf(nameKey == null ? "" : nameKey);
        buf.writeVarInt(blipLevel);
        buf.writeVarInt(x);
        buf.writeVarInt(y);
        buf.writeVarInt(z);
        buf.writeVarInt(dim);
        buf.writeVarInt(entityId);
        buf.writeBoolean(redstone);
    }

    public static RadarTarget read(FriendlyByteBuf buf) {
        String name = buf.readUtf();
        String key = buf.readUtf();
        return new RadarTarget(name, key.isEmpty() ? null : key, buf.readVarInt(),
            buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
            buf.readVarInt(), buf.readBoolean());
    }
}
