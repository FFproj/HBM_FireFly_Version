package org.ffp.hbm1201machine.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.network.NetworkEvent;
import org.ffp.hbm1201machine.common.recipe.AnvilConstructionCrafting;
import org.ffp.hbm1201machine.common.recipe.AnvilConstructionRecipe;
import org.ffp.hbm1201nuclear.common.menu.AnvilMenu;

import java.util.function.Supplier;

/**
 * Client asks the server to craft one anvil construction recipe from the player's inventory.
 * Old {@code AnvilCraftPacket}: the server validates the open anvil container, the recipe's tier
 * range and then consumes/produces from the inventory.
 */
public record AnvilCraftPacket(ResourceLocation recipeId, int mode) {

    public static void encode(AnvilCraftPacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.recipeId);
        buf.writeVarInt(msg.mode);
    }

    public static AnvilCraftPacket decode(FriendlyByteBuf buf) {
        return new AnvilCraftPacket(buf.readResourceLocation(), buf.readVarInt());
    }

    public static void handle(AnvilCraftPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            if (!(player.containerMenu instanceof AnvilMenu menu)) return;
            Recipe<?> raw = player.serverLevel().getRecipeManager()
                .byKey(msg.recipeId()).orElse(null);
            if (!(raw instanceof AnvilConstructionRecipe recipe)) return;
            if (!recipe.isTierValid(menu.tier())) return;
            AnvilConstructionCrafting.craft(player, recipe, msg.mode(), player.getRandom());
            player.containerMenu.broadcastChanges();
        });
        context.setPacketHandled(true);
    }
}
