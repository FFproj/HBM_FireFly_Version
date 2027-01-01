package com.fireflytech.core.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import com.fireflytech.core.FireFlyTechCore;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Central network channel for the core ({@code fireflytechcore:main}, protocol {@code 1}).
 *
 * <p>The core registers packets 0–3 here. The content module also shares this channel through
 * {@link #registerMessage}; because Forge allocates ids in registration order, any module that
 * uses it must register from {@code FMLCommonSetupEvent} in a deterministic order and accept
 * that its protocol version is tied to the core channel. Independently released addons should
 * open their own {@code SimpleChannel} instead (see {@code docs/API.md}).</p>
 */
public final class Network {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(FireFlyTechCore.MODID, "main"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );

    private static int nextId = 0;

    private Network() {}

    /** Registers all core packets. Call once during FMLCommonSetupEvent. */
    public static void register() {
        registerMessage(TestPacket.class, TestPacket::encode, TestPacket::decode, TestPacket::handle);
        registerMessage(MachineRenderStatePacket.class, MachineRenderStatePacket::encode,
            MachineRenderStatePacket::decode, MachineRenderStatePacket::handle);
        registerMessage(MachineStatusPacket.class, MachineStatusPacket::encode,
            MachineStatusPacket::decode, MachineStatusPacket::handle);
        registerMessage(RadarDataPacket.class, RadarDataPacket::encode,
            RadarDataPacket::decode, RadarDataPacket::handle);
    }

    /** Sends a packet to every player tracking the chunk that contains {@code pos}. */
    public static void sendToTracking(ServerLevel level, BlockPos pos, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)), packet);
    }

    /**
     * Registers a content-module packet on the shared channel. Ids are allocated in call
     * order and never reused (code-structure spec §6.3); both sides run the same
     * registration sequence during setup so the ids stay in sync.
     */
    public static <MSG> void registerMessage(Class<MSG> type,
                                             BiConsumer<MSG, FriendlyByteBuf> encoder,
                                             Function<FriendlyByteBuf, MSG> decoder,
                                             BiConsumer<MSG, Supplier<NetworkEvent.Context>> handler) {
        CHANNEL.registerMessage(nextId++, type, encoder, decoder, handler);
    }
}
