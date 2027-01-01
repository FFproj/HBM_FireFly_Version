package com.fireflytech.core.api.recipe;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * Recipe directory sent to the client once when a selection panel opens. The revision lets the
 * server reject stale selections after a datapack reload.
 */
public record RecipeCatalog(int revision, List<RecipeChoice> choices) {

    public static final int MAX_CHOICES = 512;

    public RecipeCatalog {
        choices = choices == null ? List.of() : List.copyOf(choices);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(revision);
        int count = Math.min(MAX_CHOICES, choices.size());
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) choices.get(i).write(buf);
    }

    public static RecipeCatalog read(FriendlyByteBuf buf) {
        int revision = buf.readVarInt();
        int count = Math.min(MAX_CHOICES, buf.readVarInt());
        List<RecipeChoice> choices = new ArrayList<>(count);
        for (int i = 0; i < count; i++) choices.add(RecipeChoice.read(buf));
        return new RecipeCatalog(revision, choices);
    }
}
