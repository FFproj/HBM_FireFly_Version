package com.fireflytech.core.api.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/**
 * Serialisable view of one column at snapshot time. This is the DTO consoles and client screens
 * read; it contains no live references.
 */
public record RbmkColumnSnapshot(
    BlockPos pos,
    RbmkColumnKind kind,
    double heat,
    double flux,
    double depletion,
    double insertion,
    int rodColor,
    boolean hasLid
) {

    public RbmkColumnSnapshot {
        if (kind == null) kind = RbmkColumnKind.BLANK;
        rodColor &= 0xFFFFFF;
        depletion = clamp01(depletion);
        insertion = clamp01(insertion);
        if (!Double.isFinite(heat) || heat < 0.0D) heat = 0.0D;
        if (!Double.isFinite(flux) || flux < 0.0D) flux = 0.0D;
    }

    /** Builds a snapshot from a live column. */
    public static RbmkColumnSnapshot of(RbmkColumn column) {
        double depletion = 0.0D;
        if (column instanceof RbmkFuelRod rod && rod.fuel() != null
            && rod.fuel().totalYield() > 0.0D) {
            depletion = 1.0D - clamp01(rod.remainingYield() / rod.fuel().totalYield());
        }
        double insertion = column instanceof RbmkControlRod rod ? rod.insertion() : 0.0D;
        return new RbmkColumnSnapshot(column.pos(), column.kind(), column.heat(),
            column.receivedFlux().quantity(), depletion, insertion, column.rodColor(),
            column.hasLid());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("pos", pos.asLong());
        tag.putString("kind", kind.name());
        tag.putDouble("heat", heat);
        tag.putDouble("flux", flux);
        tag.putDouble("depletion", depletion);
        tag.putDouble("insertion", insertion);
        tag.putInt("color", rodColor);
        tag.putBoolean("lid", hasLid);
        return tag;
    }

    public static RbmkColumnSnapshot load(CompoundTag tag) {
        RbmkColumnKind kind;
        try {
            kind = RbmkColumnKind.valueOf(tag.getString("kind"));
        } catch (IllegalArgumentException ex) {
            kind = RbmkColumnKind.BLANK;
        }
        return new RbmkColumnSnapshot(BlockPos.of(tag.getLong("pos")), kind,
            tag.getDouble("heat"), tag.getDouble("flux"), tag.getDouble("depletion"),
            tag.getDouble("insertion"), tag.getInt("color"), tag.getBoolean("lid"));
    }

    private static double clamp01(double value) {
        if (!Double.isFinite(value)) return 0.0D;
        return Math.max(0.0D, Math.min(1.0D, value));
    }
}
