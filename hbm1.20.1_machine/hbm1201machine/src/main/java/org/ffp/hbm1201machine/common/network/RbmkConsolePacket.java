package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleCell;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Full 15x15 console picture for the open RBMK console screen. Sent every ten ticks (the old
 * console {@code networkPackNT(50)} cadence) and on the first menu tick.
 */
public record RbmkConsolePacket(
    int containerId,
    List<RbmkConsoleCell> cells,
    int[] history,
    int[] screenTypes,
    float[] screenValues,
    int[] screenCounts
) {

    public RbmkConsolePacket {
        if (cells == null) cells = List.of();
        else cells = List.copyOf(cells);
        if (history == null) history = new int[0];
        else history = history.clone();
        if (screenTypes == null) screenTypes = new int[RbmkConsoleBlockEntity.SCREEN_COUNT];
        else screenTypes = screenTypes.clone();
        if (screenValues == null) {
            screenValues = new float[RbmkConsoleBlockEntity.SCREEN_COUNT];
        } else {
            screenValues = screenValues.clone();
        }
        if (screenCounts == null) screenCounts = new int[RbmkConsoleBlockEntity.SCREEN_COUNT];
        else screenCounts = screenCounts.clone();
    }

    public static void encode(RbmkConsolePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        buf.writeVarInt(msg.cells.size());
        for (RbmkConsoleCell cell : msg.cells) {
            buf.writeVarInt(cell.index());
            buf.writeByte(cell.type());
            buf.writeFloat(cell.heat());
            buf.writeFloat(cell.maxHeat());
            buf.writeFloat(cell.level());
            buf.writeByte(cell.color());
            buf.writeFloat(cell.enrichment());
            buf.writeFloat(cell.xenon());
            buf.writeFloat(cell.hullHeat());
            buf.writeFloat(cell.coreHeat());
            buf.writeFloat(cell.maxHullHeat());
            buf.writeVarInt(cell.water());
            buf.writeVarInt(cell.maxWater());
            buf.writeVarInt(cell.steam());
            buf.writeVarInt(cell.maxSteam());
            buf.writeByte(cell.steamType());
            buf.writeBoolean(cell.moderated());
            buf.writeFloat(cell.flux());
        }

        buf.writeVarInt(msg.history.length);
        for (int value : msg.history) buf.writeVarInt(Math.max(0, value));

        buf.writeVarInt(msg.screenTypes.length);
        for (int value : msg.screenTypes) buf.writeVarInt(Math.max(0, value));
        buf.writeVarInt(msg.screenValues.length);
        for (float value : msg.screenValues) buf.writeFloat(value);
        buf.writeVarInt(msg.screenCounts.length);
        for (int value : msg.screenCounts) buf.writeVarInt(Math.max(0, value));
    }

    public static RbmkConsolePacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int cellCount = Math.min(RbmkConsoleBlockEntity.GRID_SIZE, buf.readVarInt());
        List<RbmkConsoleCell> cells = new ArrayList<>(cellCount);
        for (int i = 0; i < cellCount; i++) {
            cells.add(new RbmkConsoleCell(
                buf.readVarInt(), buf.readByte(), buf.readFloat(), buf.readFloat(),
                buf.readFloat(), buf.readByte(), buf.readFloat(), buf.readFloat(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readByte(),
                buf.readBoolean(), buf.readFloat()));
        }

        int historyLength = Math.min(RbmkConsoleBlockEntity.HISTORY_SIZE,
            buf.readVarInt());
        int[] history = new int[historyLength];
        for (int i = 0; i < historyLength; i++) history[i] = buf.readVarInt();

        int typeCount = Math.min(RbmkConsoleBlockEntity.SCREEN_COUNT, buf.readVarInt());
        int[] screenTypes = new int[typeCount];
        for (int i = 0; i < typeCount; i++) screenTypes[i] = buf.readVarInt();
        int valueCount = Math.min(RbmkConsoleBlockEntity.SCREEN_COUNT, buf.readVarInt());
        float[] screenValues = new float[valueCount];
        for (int i = 0; i < valueCount; i++) screenValues[i] = buf.readFloat();
        int countCount = Math.min(RbmkConsoleBlockEntity.SCREEN_COUNT, buf.readVarInt());
        int[] screenCounts = new int[countCount];
        for (int i = 0; i < countCount; i++) screenCounts[i] = buf.readVarInt();

        return new RbmkConsolePacket(containerId, cells, history, screenTypes,
            screenValues, screenCounts);
    }

    public static void handle(RbmkConsolePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> RbmkConsoleClientHandler.handle(msg)));
        context.setPacketHandled(true);
    }

    /** Client-only indirection so the common packet never loads client classes on a server. */
    private static final class RbmkConsoleClientHandler {
        private static void handle(RbmkConsolePacket msg) {
            org.ffp.hbm1201machine.client.network.RbmkConsoleClientHandler.handle(msg);
        }
    }
}
