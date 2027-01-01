package com.fireflytech.core.api.rbmk;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Global RBMK fuel type registry. Registration is normally done once during setup (code or the
 * R1 JSON loader); the registry is read-only during reactor ticks.
 */
public final class RbmkFuels {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ResourceLocation, RbmkFuelDefinition> FUELS = new LinkedHashMap<>();

    /** Optional bridge from an item stack (a fuel rod item) to its fuel definition. */
    private static volatile Function<ItemStack, RbmkFuelDefinition> stackLookup = stack -> null;

    private RbmkFuels() {}

    /** Registers or replaces a fuel definition. */
    public static void register(RbmkFuelDefinition definition) {
        if (definition == null) {
            LOGGER.warn("[fireflytechcore][rbmk] ignoring null fuel definition");
            return;
        }
        RbmkFuelDefinition previous = FUELS.put(definition.id(), definition);
        if (previous != null && previous != definition) {
            LOGGER.warn("[fireflytechcore][rbmk] fuel {} registered twice; the later definition wins",
                definition.id());
        }
    }

    /** Convenience overload. */
    public static void register(ResourceLocation id, RbmkFuelDefinition definition) {
        if (definition == null) return;
        register(new RbmkFuelDefinition(id, definition.totalYield(), definition.reactivity(),
            definition.selfRate(), definition.burnFunction(), definition.depletionFunction(),
            definition.xenonGen(), definition.xenonBurn(), definition.heatPerFlux(),
            definition.diffusion(), definition.meltingPoint(), definition.splitsWith(),
            definition.splitsInto(), definition.color(), definition.heatCoeffStart(),
            definition.heatCoeffLength()));
    }

    public static @Nullable RbmkFuelDefinition get(ResourceLocation id) {
        return id == null ? null : FUELS.get(id);
    }

    public static boolean contains(ResourceLocation id) {
        return id != null && FUELS.containsKey(id);
    }

    public static Collection<RbmkFuelDefinition> all() {
        return Collections.unmodifiableCollection(FUELS.values());
    }

    public static int size() {
        return FUELS.size();
    }

    /** Installs the item-stack bridge used by consoles and recipe viewers. */
    public static void setStackLookup(Function<ItemStack, RbmkFuelDefinition> lookup) {
        stackLookup = lookup == null ? stack -> null : lookup;
    }

    /** Fuel definition carried by an item stack, or null when it is not a fuel rod. */
    public static @Nullable RbmkFuelDefinition fromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return stackLookup.apply(stack);
    }

    /** Test/loader hook: drops every registered fuel. */
    public static void clear() {
        FUELS.clear();
    }
}
