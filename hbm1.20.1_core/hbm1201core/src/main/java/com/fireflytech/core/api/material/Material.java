package com.fireflytech.core.api.material;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A registered material/isotope. Materials are the shared data backbone between
 * resource processing and the radiation/nuclear systems.
 *
 * <p>Materials are not vanilla registry entries (they have no block/item by
 * themselves), so a plain ordered registry is used instead of a DeferredRegister.
 */
public final class Material {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final Map<ResourceLocation, Material> REGISTRY = new LinkedHashMap<>();

    private final ResourceLocation id;
    private final MaterialProps props;

    private Material(ResourceLocation id, MaterialProps props) {
        this.id = id;
        this.props = props;
    }

    /** Register a material. First registration wins; a duplicate id is logged, not silently dropped. */
    public static Material register(ResourceLocation id, MaterialProps props) {
        Material existing = REGISTRY.get(id);
        if (existing != null) {
            LOGGER.warn("[fireflytechcore][material] {} already registered; keeping the existing props", id);
            return existing;
        }
        Material created = new Material(id, props);
        REGISTRY.put(id, created);
        return created;
    }

    public static Material get(ResourceLocation id) {
        return REGISTRY.get(id);
    }

    public static boolean exists(ResourceLocation id) {
        return REGISTRY.containsKey(id);
    }

    public static Collection<Material> all() {
        return REGISTRY.values();
    }

    public ResourceLocation id() {
        return id;
    }

    public MaterialProps props() {
        return props;
    }
}
