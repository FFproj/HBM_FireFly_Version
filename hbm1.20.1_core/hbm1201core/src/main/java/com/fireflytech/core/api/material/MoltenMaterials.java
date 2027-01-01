package com.fireflytech.core.api.material;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Registry of {@link MoltenMaterial} entries for the foundry. Content modules register their
 * materials during setup; the machine module only reads this table, so the foundry works with
 * any module's materials (including addons).
 */
public final class MoltenMaterials {

    private static final Map<ResourceLocation, MoltenMaterial> REGISTRY = new LinkedHashMap<>();

    private MoltenMaterials() {}

    /** Registers a material; a duplicate id replaces nothing and is rejected. */
    public static MoltenMaterial register(MoltenMaterial material) {
        Objects.requireNonNull(material, "material");
        MoltenMaterial previous = REGISTRY.putIfAbsent(material.id(), material);
        if (previous != null) {
            throw new IllegalStateException("Duplicate molten material '" + material.id() + "'");
        }
        return material;
    }

    @Nullable
    public static MoltenMaterial get(@Nullable ResourceLocation id) {
        return id == null ? null : REGISTRY.get(id);
    }

    public static boolean has(ResourceLocation id) {
        return REGISTRY.containsKey(id);
    }

    public static Collection<MoltenMaterial> all() {
        return Collections.unmodifiableCollection(REGISTRY.values());
    }

    public static int count() {
        return REGISTRY.size();
    }

    /**
     * Stable registration index of a material, or {@code -1}. GUIs use this to carry a material
     * through the int-only container data slots.
     */
    public static int indexOf(@Nullable ResourceLocation id) {
        if (id == null) return -1;
        int i = 0;
        for (ResourceLocation key : REGISTRY.keySet()) {
            if (key.equals(id)) return i;
            i++;
        }
        return -1;
    }

    /** Material id at a registration index, or {@code null}. */
    @Nullable
    public static ResourceLocation idAt(int index) {
        if (index < 0) return null;
        int i = 0;
        for (ResourceLocation key : REGISTRY.keySet()) {
            if (i++ == index) return key;
        }
        return null;
    }

    /** Molten colour for a material id, or {@code 0xFFFFFF} when unknown. */
    public static int colorOf(@Nullable ResourceLocation id) {
        MoltenMaterial material = get(id);
        return material == null ? 0xFFFFFF : material.moltenColor();
    }
}
