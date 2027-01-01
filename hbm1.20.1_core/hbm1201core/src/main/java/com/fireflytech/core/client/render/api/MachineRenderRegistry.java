package com.fireflytech.core.client.render.api;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Client-side registries for addon controllers and whole-pipeline renderers. Descriptors are
 * resource-driven (see RenderDescriptorRegistry); these maps are populated once during client setup
 * and are not cleared by resource reloads.
 */
public final class MachineRenderRegistry {

    private static final Map<ResourceLocation, Supplier<AnimationController>> CONTROLLERS =
        new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Supplier<AbstractMachineRenderer<?>>> RENDERERS =
        new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Supplier<MachineOverlayRenderer>> OVERLAYS =
        new ConcurrentHashMap<>();

    private MachineRenderRegistry() {}

    public static void registerController(ResourceLocation id,
                                          Supplier<AnimationController> factory) {
        if (CONTROLLERS.putIfAbsent(id, factory) != null) {
            throw new IllegalStateException("Duplicate machine render controller " + id);
        }
    }

    @Nullable
    public static AnimationController createController(ResourceLocation id) {
        Supplier<AnimationController> factory = CONTROLLERS.get(id);
        return factory == null ? null : factory.get();
    }

    public static void registerRenderer(ResourceLocation id,
                                        Supplier<AbstractMachineRenderer<?>> factory) {
        if (RENDERERS.putIfAbsent(id, factory) != null) {
            throw new IllegalStateException("Duplicate machine renderer " + id);
        }
    }

    @Nullable
    public static AbstractMachineRenderer<?> createRenderer(ResourceLocation id) {
        Supplier<AbstractMachineRenderer<?>> factory = RENDERERS.get(id);
        return factory == null ? null : factory.get();
    }

    /** Procedural overlay drawn after the descriptor groups (forcefield sphere, beams, ...). */
    public static void registerOverlay(ResourceLocation id,
                                       Supplier<MachineOverlayRenderer> factory) {
        if (OVERLAYS.putIfAbsent(id, factory) != null) {
            throw new IllegalStateException("Duplicate machine render overlay " + id);
        }
    }

    @Nullable
    public static MachineOverlayRenderer createOverlay(ResourceLocation id) {
        Supplier<MachineOverlayRenderer> factory = OVERLAYS.get(id);
        return factory == null ? null : factory.get();
    }

    public static Map<ResourceLocation, Supplier<AnimationController>> controllers() {
        return Map.copyOf(CONTROLLERS);
    }

    public static Map<ResourceLocation, Supplier<AbstractMachineRenderer<?>>> renderers() {
        return Map.copyOf(RENDERERS);
    }
}
