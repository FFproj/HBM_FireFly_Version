package com.fireflytech.core.api.render;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/** One OBJ material: texture, optional explicit render type, and the old renderer's cull flag. */
public record MaterialSpec(String name, ResourceLocation texture,
                           @Nullable ResourceLocation renderType, boolean cull) {

    public MaterialSpec {
        Objects.requireNonNull(name, "material name");
        Objects.requireNonNull(texture, "material texture");
    }
}
