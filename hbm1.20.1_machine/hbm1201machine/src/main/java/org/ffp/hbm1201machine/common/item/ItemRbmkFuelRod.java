package org.ffp.hbm1201machine.common.item;

import com.fireflytech.core.api.rbmk.RbmkFuelDefinition;
import com.fireflytech.core.api.rbmk.RbmkRules;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * RBMK fuel rod item. The immutable statistics live in the {@link RbmkFuelDefinition}; the
 * per-stack burn state (remaining yield, xenon, core/hull heat) lives in NBT so a rod keeps its
 * history when moved between channels.
 *
 * <p>Port of the old {@code ItemRBMKRod}'s burn/updateHeat/provideHeat trio; the formulas are the
 * 1.7.10 ones, including the {@code 20..1_000_000} heat clamp.</p>
 */
public class ItemRbmkFuelRod extends Item {

    public static final String TAG_YIELD = "rbmkYield";
    public static final String TAG_POISON = "rbmkPoison";
    public static final String TAG_CORE = "rbmkCoreHeat";
    public static final String TAG_HULL = "rbmkHullHeat";

    private final RbmkFuelDefinition definition;

    public ItemRbmkFuelRod(RbmkFuelDefinition definition, Properties properties) {
        super(properties);
        this.definition = definition;
    }

    public RbmkFuelDefinition definition() {
        return definition;
    }

    public static @Nullable RbmkFuelDefinition definition(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof ItemRbmkFuelRod rod)) {
            return null;
        }
        return rod.definition;
    }

    // --- per-stack state -----------------------------------------------------------------------

    public static void ensureDefaults(ItemStack stack) {
        RbmkFuelDefinition definition = definition(stack);
        if (definition == null) return;
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(TAG_YIELD)) tag.putDouble(TAG_YIELD, definition.totalYield());
        if (!tag.contains(TAG_POISON)) tag.putDouble(TAG_POISON, 0.0D);
        if (!tag.contains(TAG_CORE)) tag.putDouble(TAG_CORE, 20.0D);
        if (!tag.contains(TAG_HULL)) tag.putDouble(TAG_HULL, 20.0D);
    }

    public static double getYield(ItemStack stack) {
        ensureDefaults(stack);
        return stack.getTag() == null ? 0.0D : stack.getTag().getDouble(TAG_YIELD);
    }

    public static double getPoison(ItemStack stack) {
        ensureDefaults(stack);
        return stack.getTag() == null ? 0.0D : stack.getTag().getDouble(TAG_POISON);
    }

    public static double getCoreHeat(ItemStack stack) {
        ensureDefaults(stack);
        return stack.getTag() == null ? 20.0D : stack.getTag().getDouble(TAG_CORE);
    }

    public static double getHullHeat(ItemStack stack) {
        ensureDefaults(stack);
        return stack.getTag() == null ? 20.0D : stack.getTag().getDouble(TAG_HULL);
    }

    public static double getEnrichment(ItemStack stack) {
        RbmkFuelDefinition definition = definition(stack);
        if (definition == null || definition.totalYield() <= 0.0D) return 0.0D;
        return clamp01(getYield(stack) / definition.totalYield());
    }

    // --- burn physics --------------------------------------------------------------------------

    /**
     * Generates/burns xenon, applies the depletion modifier and heat coefficient, depletes the
     * remaining yield and returns the out-flux. Identical structure to
     * {@code ItemRBMKRod#burn}.
     */
    public static double burn(ItemStack stack, double inFlux, RbmkRules rules) {
        RbmkFuelDefinition definition = definition(stack);
        if (definition == null) return 0.0D;
        ensureDefaults(stack);
        CompoundTag tag = stack.getOrCreateTag();

        inFlux += definition.selfRate();

        if (!rules.xenonDisabled()) {
            double xenon = getPoison(stack);
            xenon -= (inFlux * inFlux) / Math.max(1.0E-9D, definition.xenonBurn());
            inFlux *= (1.0D - xenon / 100.0D);
            xenon += inFlux * definition.xenonGen();
            xenon = Math.max(0.0D, Math.min(100.0D, xenon));
            tag.putDouble(TAG_POISON, xenon);
        }

        double heatMult = 1.0D;
        double coreHeat = getCoreHeat(stack);
        if (definition.heatCoeffStart() != 0.0D
            && coreHeat >= definition.heatCoeffStart()) {
            double progress = (coreHeat - definition.heatCoeffStart())
                / Math.max(1.0E-9D, definition.heatCoeffLength());
            progress = Math.min(1.0D, progress);
            heatMult = Math.sin((progress * Math.PI + Math.PI) / 2.0D);
        }

        double outFlux = definition.reactivity(inFlux, getEnrichment(stack) * heatMult)
            * rules.reactivityMod();

        if (!rules.depletionDisabled()) {
            double remaining = getYield(stack) - inFlux;
            tag.putDouble(TAG_YIELD, Math.max(0.0D, remaining));
        }

        coreHeat += outFlux * definition.heatPerFlux();
        tag.putDouble(TAG_CORE, rectify(coreHeat));
        return outFlux;
    }

    /** Moves heat from the core to the hull (old {@code updateHeat}). */
    public static void updateHeat(ItemStack stack, double diffusionMod) {
        RbmkFuelDefinition definition = definition(stack);
        if (definition == null) return;
        ensureDefaults(stack);
        CompoundTag tag = stack.getOrCreateTag();

        double coreHeat = getCoreHeat(stack);
        double hullHeat = getHullHeat(stack);
        if (coreHeat <= hullHeat) return;

        double mid = (coreHeat - hullHeat) / 2.0D;
        double moved = mid * definition.diffusion() * diffusionMod;
        tag.putDouble(TAG_CORE, rectify(coreHeat - moved));
        tag.putDouble(TAG_HULL, rectify(hullHeat + moved));
    }

    /** Lets the fuel pull hull heat into the column (old {@code provideHeat}). */
    public static double provideHeat(ItemStack stack, double columnHeat, RbmkRules rules) {
        RbmkFuelDefinition definition = definition(stack);
        if (definition == null) return 0.0D;
        ensureDefaults(stack);
        CompoundTag tag = stack.getOrCreateTag();

        double hullHeat = getHullHeat(stack);
        double coreHeat = getCoreHeat(stack);
        if (hullHeat > definition.meltingPoint()) {
            double average = (columnHeat + hullHeat + coreHeat) / 3.0D;
            tag.putDouble(TAG_CORE, average);
            tag.putDouble(TAG_HULL, average);
            return average - columnHeat;
        }
        if (hullHeat <= columnHeat) return 0.0D;

        double moved = (hullHeat - columnHeat) / 2.0D;
        moved *= rules.heatProvision();
        tag.putDouble(TAG_HULL, hullHeat - moved);
        return moved;
    }

    private static double rectify(double value) {
        if (!Double.isFinite(value)) return 20.0D;
        if (value > 1_000_000.0D) return 1_000_000.0D;
        if (value < 20.0D) return 20.0D;
        return value;
    }

    private static double clamp01(double value) {
        if (!Double.isFinite(value)) return 0.0D;
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    // --- presentation --------------------------------------------------------------------------

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * (float) getEnrichment(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x4FBF4F;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        RbmkFuelDefinition definition = definition(stack);
        if (definition == null) return;
        ensureDefaults(stack);
        tooltip.add(Component.translatable("tooltip.hbm1201machine.rbmk_fuel_rod.depletion",
            (1.0D - getEnrichment(stack)) * 100.0D).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.rbmk_fuel_rod.xenon", getPoison(stack))
            .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.rbmk_fuel_rod.core_hull",
            getCoreHeat(stack), getHullHeat(stack)).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.rbmk_fuel_rod.melt_heat",
            (int) definition.meltingPoint(), definition.heatPerFlux()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
