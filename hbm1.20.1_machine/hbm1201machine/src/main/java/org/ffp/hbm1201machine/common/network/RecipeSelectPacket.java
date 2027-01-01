package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Client selects a concrete recipe id (LOCKED) or releases back to Auto. */
public record RecipeSelectPacket(int containerId, int module,
                                 @Nullable ResourceLocation recipeId,
                                 RecipeSelectionMode mode) {

    public static void encode(RecipeSelectPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        buf.writeVarInt(msg.module);
        buf.writeUtf(msg.mode.name(), 32);
        buf.writeBoolean(msg.recipeId != null);
        if (msg.recipeId != null) buf.writeResourceLocation(msg.recipeId);
    }

    public static RecipeSelectPacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int module = buf.readVarInt();
        RecipeSelectionMode mode = RecipeSelectionMode.parse(buf.readUtf(32),
            RecipeSelectionMode.FIRST_MATCH);
        ResourceLocation id = buf.readBoolean() ? buf.readResourceLocation() : null;
        return new RecipeSelectPacket(containerId, module, id, mode);
    }

    public static void handle(RecipeSelectPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> RecipeCatalogServerHandler.handleSelect(context.getSender(), msg));
        context.setPacketHandled(true);
    }
}
