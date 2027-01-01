package com.fireflytech.core.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import org.jetbrains.annotations.Nullable;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Low-frequency semantic render state for one machine. Continuous motion stays client-side; this
 * packet only carries working/progress/duration/lid/speed plus the compact aux channel.
 */
public record MachineRenderStatePacket(
    BlockPos pos,
    boolean working,
    int progress,
    int duration,
    float lid,
    int speed,
    int[] aux,
    ItemStack displayItem,
    @Nullable ResourceLocation fluidType,
    float fill,
    int fluidColor
) {

    public MachineRenderStatePacket {
        aux = aux == null ? new int[0] : aux.clone();
        displayItem = displayItem == null ? ItemStack.EMPTY : displayItem.copy();
    }

    public static void encode(MachineRenderStatePacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.working);
        buf.writeVarInt(Math.max(0, msg.progress));
        buf.writeVarInt(Math.max(0, msg.duration));
        buf.writeFloat(msg.lid);
        buf.writeVarInt(msg.speed);
        buf.writeVarInt(msg.aux.length);
        for (int value : msg.aux) buf.writeVarInt(Math.max(0, value));
        buf.writeItem(msg.displayItem);
        buf.writeBoolean(msg.fluidType != null);
        if (msg.fluidType != null) buf.writeResourceLocation(msg.fluidType);
        buf.writeFloat(msg.fill);
        buf.writeInt(msg.fluidColor);
    }

    public static MachineRenderStatePacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean working = buf.readBoolean();
        int progress = buf.readVarInt();
        int duration = buf.readVarInt();
        float lid = buf.readFloat();
        int speed = buf.readVarInt();
        int count = Math.min(64, buf.readVarInt());
        int[] aux = new int[count];
        for (int i = 0; i < count; i++) aux[i] = buf.readVarInt();
        ItemStack displayItem = buf.readItem();
        ResourceLocation fluidType = buf.readBoolean() ? buf.readResourceLocation() : null;
        float fill = buf.readFloat();
        int fluidColor = buf.readInt();
        return new MachineRenderStatePacket(pos, working, progress, duration, lid, speed, aux,
            displayItem, fluidType, fill, fluidColor);
    }

    public static void handle(MachineRenderStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> MachineRenderStateClientHandler.handle(msg)));
        context.setPacketHandled(true);
    }

    /** Client-only indirection so the common packet never loads client classes on a server. */
    private static final class MachineRenderStateClientHandler {
        private static void handle(MachineRenderStatePacket msg) {
            com.fireflytech.core.client.render.state.MachineRenderStateCache.put(
                msg.pos, msg.working, msg.progress, msg.duration, msg.lid, msg.speed, msg.aux,
                msg.displayItem, msg.fluidType, msg.fill, msg.fluidColor);
        }
    }
}
