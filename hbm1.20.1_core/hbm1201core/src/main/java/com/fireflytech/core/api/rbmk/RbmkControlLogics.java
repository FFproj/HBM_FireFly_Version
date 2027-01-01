package com.fireflytech.core.api.rbmk;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Registry for named {@link RbmkControlLogic} implementations. */
public final class RbmkControlLogics {

    private static final Map<ResourceLocation, RbmkControlLogic> LOGICS = new LinkedHashMap<>();

    /** Built-in manual logic: holds the rod where it is. */
    public static final RbmkControlLogic MANUAL = (view, rod) -> { };

    /** Built-in full-insertion logic, useful for SCRAM. */
    public static final RbmkControlLogic SCRAM = (view, rod) -> rod.setTarget(1.0D);

    private RbmkControlLogics() {}

    public static void register(ResourceLocation id, RbmkControlLogic logic) {
        if (id == null || logic == null) return;
        LOGICS.put(id, logic);
    }

    public static @Nullable RbmkControlLogic get(ResourceLocation id) {
        return id == null ? null : LOGICS.get(id);
    }

    public static Collection<RbmkControlLogic> all() {
        return Collections.unmodifiableCollection(LOGICS.values());
    }
}
