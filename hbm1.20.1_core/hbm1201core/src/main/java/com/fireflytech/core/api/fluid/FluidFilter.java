package com.fireflytech.core.api.fluid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/**
 * Whitelist / blacklist for what may be <em>filled into</em> a machine.
 *
 * <p>Modern-mod style endpoint filter: pipes stay universal, the restriction lives on the receiver.
 * A filter is either an exact fluid, a fluid tag (any liquid, {@code forge:water}, ...) or empty
 * ("no filter"). Only the fill direction is filtered; draining is never restricted.
 */
public final class FluidFilter {

    public enum Kind {
        NONE, FLUID, TAG
    }

    private static final String FLUID_TAG = "Fluid";
    private static final String TAG_TAG = "Tag";
    private static final String BLACKLIST_TAG = "Blacklist";

    private final Kind kind;
    @Nullable private final ResourceLocation id;
    private final boolean blacklist;

    private FluidFilter(Kind kind, @Nullable ResourceLocation id, boolean blacklist) {
        this.kind = kind;
        this.id = id;
        this.blacklist = blacklist;
    }

    public static FluidFilter none() {
        return new FluidFilter(Kind.NONE, null, false);
    }

    public static FluidFilter ofFluid(ResourceLocation fluidId, boolean blacklist) {
        return new FluidFilter(Kind.FLUID, fluidId, blacklist);
    }

    public static FluidFilter ofTag(ResourceLocation tagId, boolean blacklist) {
        return new FluidFilter(Kind.TAG, tagId, blacklist);
    }

    public Kind kind() { return kind; }
    @Nullable public ResourceLocation id() { return id; }
    public boolean blacklist() { return blacklist; }
    public boolean isEmpty() { return kind == Kind.NONE; }

    /** Same filter with the other white/black direction. */
    public FluidFilter flipped() {
        return new FluidFilter(kind, id, !blacklist);
    }

    /** True when {@code fluid} may enter. An empty filter accepts everything. */
    public boolean test(@Nullable Fluid fluid) {
        if (kind == Kind.NONE || fluid == null) return true;
        boolean matches;
        if (kind == Kind.FLUID) {
            matches = FluidIds.isSame(fluid, FluidIds.byName(id == null ? null : id.toString()));
        } else {
            TagKey<Fluid> tag = id == null ? null : FluidTags.byId(id.toString());
            matches = tag != null && fluid.is(tag);
        }
        return blacklist != matches;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Kind", kind.name());
        if (id != null) {
            tag.putString(kind == Kind.TAG ? TAG_TAG : FLUID_TAG, id.toString());
        }
        tag.putBoolean(BLACKLIST_TAG, blacklist);
        return tag;
    }

    public static FluidFilter load(@Nullable CompoundTag tag) {
        if (tag == null || !tag.contains("Kind")) return none();
        Kind kind;
        try {
            kind = Kind.valueOf(tag.getString("Kind"));
        } catch (IllegalArgumentException e) {
            return none();
        }
        boolean blacklist = tag.getBoolean(BLACKLIST_TAG);
        String raw = kind == Kind.TAG ? tag.getString(TAG_TAG) : tag.getString(FLUID_TAG);
        ResourceLocation id = raw.isBlank() ? null : ResourceLocation.tryParse(raw);
        if (kind == Kind.NONE || id == null) return none();
        return new FluidFilter(kind, id, blacklist);
    }
}
