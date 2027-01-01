package org.ffp.hbm1201machine.common.network;

import com.fireflytech.core.common.network.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.MissileAssemblyBlockEntity;

import java.util.function.Supplier;

/**
 * Server → client: the four part registry names a bench/pad should draw. Vanilla block-entity
 * data packets were not reaching already-tracked clients in the dev client, so the previews use
 * this dedicated packet (small, sent on slot changes and once per second).
 */
public record MissileVisualPacket(BlockPos pos, String warhead, String fuselage,
                                  String stability, String thruster) {

    public static void encode(MissileVisualPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.warhead);
        buf.writeUtf(msg.fuselage);
        buf.writeUtf(msg.stability);
        buf.writeUtf(msg.thruster);
    }

    public static MissileVisualPacket decode(FriendlyByteBuf buf) {
        return new MissileVisualPacket(buf.readBlockPos(), buf.readUtf(), buf.readUtf(),
            buf.readUtf(), buf.readUtf());
    }

    public static void handle(MissileVisualPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
            net.minecraftforge.api.distmarker.Dist.CLIENT,
            () -> () -> org.ffp.hbm1201machine.client.MissileVisualClient.apply(msg)));
        context.setPacketHandled(true);
    }

    public static String key(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
            stack.getItem());
        return id == null ? "" : id.toString();
    }
}
