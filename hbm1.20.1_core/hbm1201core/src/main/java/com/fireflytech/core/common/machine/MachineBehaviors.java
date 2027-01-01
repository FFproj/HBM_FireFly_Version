package com.fireflytech.core.common.machine;

import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.machine.MachineBehavior;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Extension-visible registry of machine behaviours keyed by machine id. Each factory returns a
 * fresh behaviour per block entity.
 *
 * <p>Content modules register their first-party behaviours during their own setup; addons call
 * {@link #register(String, Supplier)} from {@code FMLCommonSetupEvent}. Duplicate ids are rejected.
 */
public final class MachineBehaviors {

    private static final Map<String, Supplier<MachineBehavior>> FACTORIES = new HashMap<>();

    private MachineBehaviors() {}

    public static void register(String machine, Supplier<MachineBehavior> factory) {
        Objects.requireNonNull(machine, "machine");
        Objects.requireNonNull(factory, "factory");
        Supplier<MachineBehavior> previous = FACTORIES.putIfAbsent(machine, factory);
        if (previous != null) {
            throw new IllegalStateException("Duplicate machine behaviour for '" + machine + "'");
        }
    }

    public static boolean has(String machine) {
        return FACTORIES.containsKey(machine);
    }

    /** A new behaviour instance for this block entity, or {@code null} for a passive skeleton. */
    @Nullable
    public static MachineBehavior create(String machine) {
        Supplier<MachineBehavior> factory = FACTORIES.get(machine);
        return factory == null ? null : factory.get();
    }

    /** Which primary fluid network this machine belongs to, or null. */
    @Nullable
    public static Fluid fluidTypeOf(String machine) {
        MachineBehavior behavior = create(machine);
        return behavior == null ? null : behavior.fluidType();
    }

    /** All fluid networks this machine should register; empty for non-fluid machines. */
    public static List<Fluid> fluidTypesOf(String machine) {
        MachineBehavior behavior = create(machine);
        return behavior == null ? List.of() : behavior.fluidTypes();
    }
}
