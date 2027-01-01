package com.fireflytech.core.api.recipe;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Set;

/**
 * Persistent recipe-selection state for one machine/module.
 *
 * <p>The recipe id is authoritative; indices are display-only. A {@link RecipeSelectionMode#LOCKED}
 * selection survives input changes and datapack reloads as long as the id still exists. A
 * {@link RecipeSelectionMode#FIRST_MATCH} selection never persists its automatically picked id.
 */
public final class SelectedRecipe {

    public static final String DEFAULT_KEY = "selection";

    private RecipeSelectionMode mode = RecipeSelectionMode.FIRST_MATCH;
    @Nullable private ResourceLocation recipeId;

    public SelectedRecipe() {
    }

    public SelectedRecipe(RecipeSelectionMode mode, @Nullable ResourceLocation recipeId) {
        this.mode = mode == null || !mode.selectable() ? RecipeSelectionMode.FIRST_MATCH : mode;
        this.recipeId = this.mode == RecipeSelectionMode.LOCKED ? recipeId : null;
    }

    public static SelectedRecipe auto() {
        return new SelectedRecipe();
    }

    public static SelectedRecipe locked(ResourceLocation id) {
        return new SelectedRecipe(RecipeSelectionMode.LOCKED, id);
    }

    public RecipeSelectionMode mode() {
        return mode;
    }

    @Nullable
    public ResourceLocation recipeId() {
        return recipeId;
    }

    public boolean isLocked() {
        return mode == RecipeSelectionMode.LOCKED;
    }

    public boolean isAuto() {
        return mode == RecipeSelectionMode.FIRST_MATCH;
    }

    /** Lock to a concrete recipe. Returns false for a null/invalid id. */
    public boolean lock(@Nullable ResourceLocation id) {
        if (id == null) return false;
        mode = RecipeSelectionMode.LOCKED;
        recipeId = id;
        return true;
    }

    /** Player clicked Auto / Shift-clicked a row. */
    public void releaseToAuto() {
        mode = RecipeSelectionMode.FIRST_MATCH;
        recipeId = null;
    }

    /**
     * Called after a datapack reload when the available ids are known.
     *
     * @return true when a locked id disappeared and the selection fell back to FIRST_MATCH
     */
    public boolean releaseIfMissing(Set<ResourceLocation> availableIds) {
        if (mode != RecipeSelectionMode.LOCKED || recipeId == null) return false;
        if (availableIds.contains(recipeId)) return false;
        releaseToAuto();
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("mode", mode.name().toLowerCase(Locale.ROOT));
        if (mode == RecipeSelectionMode.LOCKED && recipeId != null) {
            tag.putString("id", recipeId.toString());
        }
        return tag;
    }

    public void save(CompoundTag parent, String key) {
        parent.put(key, save());
    }

    @Nullable
    public static SelectedRecipe load(CompoundTag parent, String key) {
        if (parent == null || !parent.contains(key)) return null;
        CompoundTag tag = parent.getCompound(key);
        RecipeSelectionMode mode = RecipeSelectionMode.parse(
            tag.getString("mode"), RecipeSelectionMode.FIRST_MATCH);
        ResourceLocation id = tag.contains("id")
            ? ResourceLocation.tryParse(tag.getString("id")) : null;
        if (mode == RecipeSelectionMode.RANDOM
            || (mode == RecipeSelectionMode.LOCKED && id == null)) {
            mode = RecipeSelectionMode.FIRST_MATCH;
            id = null;
        }
        if (mode == RecipeSelectionMode.LOCKED) {
            return new SelectedRecipe(mode, id);
        }
        return new SelectedRecipe();
    }

    /**
     * Loads the new {@code selection} compound, falling back to the pre-P1 fields
     * ({@code legacyId} + {@code legacyAuto}) when it is absent.
     */
    public static SelectedRecipe load(CompoundTag parent, String key,
                                      @Nullable String legacyId, boolean legacyAuto) {
        SelectedRecipe loaded = load(parent, key);
        if (loaded != null) return loaded;
        if (legacyAuto) return new SelectedRecipe();
        if (legacyId != null && !legacyId.isEmpty()) {
            ResourceLocation id = ResourceLocation.tryParse(legacyId);
            if (id != null) return new SelectedRecipe(RecipeSelectionMode.LOCKED, id);
        }
        return new SelectedRecipe();
    }

    @Override
    public String toString() {
        return mode + (recipeId == null ? "" : "(" + recipeId + ")");
    }
}
