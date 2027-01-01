package org.ffp.hbm1201machine.common.reactor.pwr;

import com.fireflytech.core.api.fluid.FluidIds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Old {@code FT_Heatable} entries that carry a {@code HeatingType.PWR} efficiency, plus the
 * {@code FT_PWRModerator} multipliers. PWR coolant is one of these fluids; the hot variant and
 * the exchanger figures are fixed per fluid.
 */
public final class PwrHeatTable {

    /**
     * One old heating step. {@code heat} TU converts {@code amountIn} mB of the cold fluid into
     * {@code amountOut} mB of {@code outFluid}. {@code efficiency} is the PWR heating efficiency
     * and {@code moderator} the neutron moderation multiplier (1.0 when the fluid is not a
     * moderator).
     */
    public record Step(int heat, int amountIn, int amountOut, String outFluid,
                       double efficiency, double moderator) {
    }

    private static final Map<String, Step> STEPS = new LinkedHashMap<>();

    static {
        // Fluids.java: addStep(heat, amountIn, produced, amountOut).
        STEPS.put("coolant", new Step(300, 1, 1, "coolant_hot", 1.0D, 1.0D));
        STEPS.put("perfluoromethyl",
            new Step(300, 1, 1, "perfluoromethyl_hot", 1.0D, 1.0D));
        STEPS.put("mug", new Step(400, 1, 1, "mug_hot", 1.0D, 1.15D));
        STEPS.put("heavywater", new Step(300, 1, 1, "heavywater_hot", 1.0D, 1.25D));
        STEPS.put("sodium", new Step(400, 1, 1, "sodium_hot", 2.5D, 1.0D));
        STEPS.put("lead", new Step(800, 1, 1, "lead_hot", 0.75D, 0.75D));
        STEPS.put("thorium_salt",
            new Step(400, 1, 1, "thorium_salt_hot", 1.0D, 2.5D));
    }

    private PwrHeatTable() {
    }

    /** Step for a coolant fluid, or null when it cannot cool a PWR. */
    @Nullable
    public static Step forFluid(@Nullable Fluid fluid) {
        if (fluid == null) return null;
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        if (key == null) return null;
        return STEPS.get(key.getPath());
    }

    /** Produced hot fluid of a step, resolved lazily through the resource namespace. */
    @Nullable
    public static Fluid output(@Nullable Step step) {
        if (step == null) return null;
        return FluidIds.byNameOrWaterWithNamespace(step.outFluid(), "hbm1201resource");
    }

    /** Moderator multiplier of the loaded coolant; 1.0 for non-moderators / no coolant. */
    public static double moderator(@Nullable Fluid fluid) {
        Step step = forFluid(fluid);
        if (step == null) return 1.0D;
        return step.moderator();
    }
}
