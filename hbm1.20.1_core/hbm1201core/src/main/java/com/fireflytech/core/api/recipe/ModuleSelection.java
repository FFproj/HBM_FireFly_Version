package com.fireflytech.core.api.recipe;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** One module's current selection inside a {@link RecipeCatalog} sync packet. */
public record ModuleSelection(int module, RecipeSelectionMode mode,
                              @Nullable ResourceLocation recipeId) {

    public ModuleSelection {
        mode = mode == null || !mode.selectable() ? RecipeSelectionMode.FIRST_MATCH : mode;
        recipeId = mode == RecipeSelectionMode.LOCKED ? recipeId : null;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(module);
        buf.writeUtf(mode.name(), 32);
        buf.writeBoolean(recipeId != null);
        if (recipeId != null) buf.writeResourceLocation(recipeId);
    }

    public static ModuleSelection read(FriendlyByteBuf buf) {
        int module = buf.readVarInt();
        RecipeSelectionMode mode = RecipeSelectionMode.parse(buf.readUtf(32),
            RecipeSelectionMode.FIRST_MATCH);
        ResourceLocation id = buf.readBoolean() ? buf.readResourceLocation() : null;
        return new ModuleSelection(module, mode, id);
    }
}
