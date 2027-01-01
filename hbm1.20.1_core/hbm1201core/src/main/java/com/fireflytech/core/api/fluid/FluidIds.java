package com.fireflytech.core.api.fluid;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Registry helpers for fluid types. Lives in core (which is not instrumented by devmonitor):
 * generic Registry returns in instrumented machine classes produced a runtime VerifyError, so
 * machine code calls these plain helpers instead of touching {@code BuiltInRegistries.FLUID}
 * directly.
 */
public final class FluidIds {

    private FluidIds() {
    }

    @Nullable
    public static Fluid byId(int id) {
        return BuiltInRegistries.FLUID.byId(id);
    }

    public static int id(@Nullable Fluid fluid) {
        return fluid == null ? 0 : BuiltInRegistries.FLUID.getId(fluid);
    }

    public static Fluid byIdOrWater(int id) {
        Fluid fluid = byId(id);
        return fluid == null ? Fluids.WATER : fluid;
    }

    @Nullable
    public static Fluid byName(@Nullable String name) {
        if (name == null) return null;
        ResourceLocation id = ResourceLocation.tryParse(name);
        if (id == null) return null;
        // BuiltInRegistries.FLUID is a DefaultedRegistry: get() returns Fluids.EMPTY for unknown
        // keys instead of null. Without containsKey the bare-name retry in
        // byNameOrWaterWithNamespace() never ran ("steam" -> minecraft:steam -> EMPTY), which left
        // machine tanks typed EMPTY and broke pipe export. Check existence first.
        if (!BuiltInRegistries.FLUID.containsKey(id)) return null;
        return BuiltInRegistries.FLUID.get(id);
    }

    /** Registry-name lookup with a water fallback (single-return helper for instrumented callers). */
    public static Fluid byNameOrWater(@Nullable String name) {
        Fluid fluid = byName(name);
        return fluid == null ? Fluids.WATER : fluid;
    }

    /**
     * Like {@link #byNameOrWater(String)}, but accepts a bare path and retries with
     * {@code defaultNamespace} (e.g. {@code "petroleum"} -> {@code "hbm1201resource:petroleum"}).
     * Kept in core so devmonitor-instrumented modules only make one typed call.
     */
    public static Fluid byNameOrWaterWithNamespace(@Nullable String name, String defaultNamespace) {
        Fluid fluid = byName(name);
        if (fluid == null && name != null && !name.isBlank() && !name.contains(":")) {
            fluid = byName(defaultNamespace + ":" + name);
        }
        return fluid == null ? Fluids.WATER : fluid;
    }

    public static String nameOf(Fluid fluid) {
        ResourceLocation key = BuiltInRegistries.FLUID.getKey(fluid);
        return key == null ? "" : key.toString();
    }

    /**
     * Normalises flowing variants to their still/source fluid, so water and flowing water compare
     * equal on the network (the old mod had one fluid identity). Unknown fluids pass through.
     */
    public static Fluid canonical(Fluid fluid) {
        if (fluid == Fluids.FLOWING_WATER) return Fluids.WATER;
        if (fluid == Fluids.FLOWING_LAVA) return Fluids.LAVA;
        return fluid;
    }

    public static boolean isSame(@Nullable Fluid first, @Nullable Fluid second) {
        if (first == second) return true;
        if (first == null || second == null) return false;
        return canonical(first) == canonical(second);
    }

    /**
     * Forge's room-temperature gas classification (lighter than air). This is a content/UI hint —
     * the network itself does not branch on it; a future dedicated gas net is reserved via
     * {@code NodeKind.GAS}.
     */
    public static boolean isGaseous(@Nullable Fluid fluid) {
        return fluid != null && fluid != Fluids.EMPTY && fluid.getFluidType().isLighterThanAir();
    }

    /** All registered still/source fluids (flowing variants and the empty fluid excluded). */
    public static List<Fluid> sourceFluids() {
        List<Fluid> fluids = new ArrayList<>();
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (fluid == Fluids.EMPTY) continue;
            FluidState state = fluid.defaultFluidState();
            if (!state.isSource()) continue;
            fluids.add(fluid);
        }
        return fluids;
    }

    /** Next source fluid after {@code current}; wraps, and falls back to the first entry. */
    public static Fluid nextSourceFluid(Fluid current) {
        List<Fluid> fluids = sourceFluids();
        if (fluids.isEmpty()) return Fluids.WATER;
        int index = fluids.indexOf(current);
        return fluids.get((index + 1) % fluids.size());
    }
}
