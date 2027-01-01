package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import org.ffp.hbm1201machine.client.network.RecipeCatalogClientHandler;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Server confirms/rejects a selection and returns the authoritative current selection. */
public record RecipeSelectionAckPacket(int containerId, int module,
                                       @Nullable ResourceLocation recipeId,
                                       RecipeSelectionMode mode, boolean accepted) {

    public static void encode(RecipeSelectionAckPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        buf.writeVarInt(msg.module);
        buf.writeUtf(msg.mode.name(), 32);
        buf.writeBoolean(msg.recipeId != null);
        if (msg.recipeId != null) buf.writeResourceLocation(msg.recipeId);
        buf.writeBoolean(msg.accepted);
    }

    public static RecipeSelectionAckPacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int module = buf.readVarInt();
        RecipeSelectionMode mode = RecipeSelectionMode.parse(buf.readUtf(32),
            RecipeSelectionMode.FIRST_MATCH);
        ResourceLocation id = buf.readBoolean() ? buf.readResourceLocation() : null;
        boolean accepted = buf.readBoolean();
        return new RecipeSelectionAckPacket(containerId, module, id, mode, accepted);
    }

    public static void handle(RecipeSelectionAckPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> RecipeCatalogClientHandler.handleAck(msg)));
        context.setPacketHandled(true);
    }
}
