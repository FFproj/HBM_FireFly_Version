package org.ffp.hbm1201machine.common.item.ability;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The 1.20.1 equivalent of the old {@code ItemToolAbility} configuration: which area/harvest
 * abilities a tool has, plus the always-on weapon modifiers.
 *
 * <p>Old tools cycled a preset list (none, each area ability, each harvest ability) with a
 * keybind; the port uses right-click in air and sneak-right-click to reset. The old custom
 * preset GUI (combining one area with one harvest ability) is not ported yet.
 */
public final class ToolAbilitySpec {

    public enum Area { RECURSION, HAMMER, HAMMER_FLAT, EXPLOSION }

    public enum Harvest { SILK, LUCK, SMELTER, SHREDDER, CENTRIFUGE, CRYSTALLIZER, MERCURY }

    public record AreaEntry(Area area, int level) {}

    public record HarvestEntry(Harvest harvest, int level) {}

    public record Preset(AreaEntry area, HarvestEntry harvest) {
        public boolean isNone() {
            return area == null && harvest == null;
        }
    }

    private static final String PRESET_KEY = "ToolPreset";

    private static final int[] RECURSION_RADIUS = {3, 4, 5, 6, 7, 9, 10};
    private static final int[] HAMMER_RANGE = {1, 2, 3, 4};
    private static final int[] LUCK_POWER = {1, 2, 3, 4, 5, 9};
    private static final float[] EXPLOSION_STRENGTH = {2.5F, 5.0F, 10.0F, 15.0F};
    private static final float[] VAMPIRE_AMOUNT = {2.0F, 3.0F, 5.0F, 10.0F, 50.0F};
    private static final int[] FIRE_SECONDS = {5, 10};
    private static final int[] PHOSPHORUS_SECONDS = {60, 90};

    private final List<AreaEntry> areas;
    private final List<HarvestEntry> harvests;
    private final int stunSeconds;
    private final int vampireLevel;
    private final int fireLevel;
    private final int phosphorusLevel;
    private final boolean beheader;
    private final int powerCapacity;
    private final int powerChargeRate;
    private final int powerConsumption;
    private final int fuelCapacity;
    private final int fuelConsumption;
    private final int fuelFillRate;
    private final List<String> acceptedFuels;
    private final List<Preset> presets;

    public ToolAbilitySpec(List<AreaEntry> areas, List<HarvestEntry> harvests,
                           int stunSeconds, int vampireLevel, int fireLevel,
                           int phosphorusLevel, boolean beheader) {
        this(areas, harvests, stunSeconds, vampireLevel, fireLevel, phosphorusLevel, beheader,
            0, 0, 0);
    }

    public ToolAbilitySpec(List<AreaEntry> areas, List<HarvestEntry> harvests,
                           int stunSeconds, int vampireLevel, int fireLevel,
                           int phosphorusLevel, boolean beheader, int powerCapacity,
                           int powerChargeRate, int powerConsumption) {
        this(areas, harvests, stunSeconds, vampireLevel, fireLevel, phosphorusLevel, beheader,
            powerCapacity, powerChargeRate, powerConsumption, 0, 0, 0, List.of());
    }

    /** Fueled tools (old {@code ItemToolAbilityFueled}); the fluid handler lives in the spec. */
    public ToolAbilitySpec(List<AreaEntry> areas, List<HarvestEntry> harvests,
                           int stunSeconds, int vampireLevel, int fireLevel,
                           int phosphorusLevel, boolean beheader, int fuelCapacity,
                           int fuelConsumption, int fuelFillRate,
                           List<String> acceptedFuels) {
        this(areas, harvests, stunSeconds, vampireLevel, fireLevel, phosphorusLevel, beheader,
            0, 0, 0, fuelCapacity, fuelConsumption, fuelFillRate, acceptedFuels);
    }

    private ToolAbilitySpec(List<AreaEntry> areas, List<HarvestEntry> harvests,
                            int stunSeconds, int vampireLevel, int fireLevel,
                            int phosphorusLevel, boolean beheader, int powerCapacity,
                            int powerChargeRate, int powerConsumption, int fuelCapacity,
                            int fuelConsumption, int fuelFillRate,
                            List<String> acceptedFuels) {
        this.areas = List.copyOf(areas);
        this.harvests = List.copyOf(harvests);
        this.stunSeconds = stunSeconds;
        this.vampireLevel = vampireLevel;
        this.fireLevel = fireLevel;
        this.phosphorusLevel = phosphorusLevel;
        this.beheader = beheader;
        this.powerCapacity = powerCapacity;
        this.powerChargeRate = powerChargeRate;
        this.powerConsumption = powerConsumption;
        this.fuelCapacity = fuelCapacity;
        this.fuelConsumption = fuelConsumption;
        this.fuelFillRate = fuelFillRate;
        this.acceptedFuels = List.copyOf(acceptedFuels);
        List<Preset> list = new ArrayList<>();
        list.add(new Preset(null, null));
        for (AreaEntry area : this.areas) {
            list.add(new Preset(area, null));
        }
        for (HarvestEntry harvest : this.harvests) {
            list.add(new Preset(null, harvest));
        }
        this.presets = Collections.unmodifiableList(list);
    }

    public List<AreaEntry> areas() {
        return areas;
    }

    public List<HarvestEntry> harvests() {
        return harvests;
    }

    public int stunSeconds() {
        return stunSeconds;
    }

    public int vampireLevel() {
        return vampireLevel;
    }

    public int fireLevel() {
        return fireLevel;
    }

    public int phosphorusLevel() {
        return phosphorusLevel;
    }

    public boolean beheader() {
        return beheader;
    }

    public int powerCapacity() {
        return powerCapacity;
    }

    public int powerChargeRate() {
        return powerChargeRate;
    }

    public int powerConsumption() {
        return powerConsumption;
    }

    public boolean powered() {
        return powerCapacity > 0;
    }

    public int fuelCapacity() {
        return fuelCapacity;
    }

    public int fuelConsumption() {
        return fuelConsumption;
    }

    public int fuelFillRate() {
        return fuelFillRate;
    }

    public List<String> acceptedFuels() {
        return acceptedFuels;
    }

    public boolean fueled() {
        return fuelCapacity > 0;
    }

    public boolean acceptsFuel(String fluidId) {
        return acceptedFuels.contains(fluidId);
    }

    public int presetCount() {
        return presets.size();
    }

    public Preset presetAt(int index) {
        return presets.get(clamp(index));
    }

    public int presetIndex(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(PRESET_KEY)) {
            return 0;
        }
        return clamp(tag.getInt(PRESET_KEY));
    }

    public void setPresetIndex(ItemStack stack, int index) {
        stack.getOrCreateTag().putInt(PRESET_KEY, clamp(index));
    }

    private int clamp(int index) {
        if (index < 0) {
            return 0;
        }
        if (index >= presets.size()) {
            return presets.size() - 1;
        }
        return index;
    }

    public static int recursionRadius(int level) {
        return index(RECURSION_RADIUS, level);
    }

    public static int hammerRange(int level) {
        return index(HAMMER_RANGE, level);
    }

    public static int luckPower(int level) {
        return index(LUCK_POWER, level);
    }

    public static float explosionStrength(int level) {
        return floatIndex(EXPLOSION_STRENGTH, level);
    }

    public static float vampireAmount(int level) {
        return floatIndex(VAMPIRE_AMOUNT, level);
    }

    public static int fireSeconds(int level) {
        return index(FIRE_SECONDS, level);
    }

    public static int phosphorusSeconds(int level) {
        return index(PHOSPHORUS_SECONDS, level);
    }

    public static boolean isConversion(Harvest harvest) {
        return harvest == Harvest.SMELTER || harvest == Harvest.SHREDDER
            || harvest == Harvest.CENTRIFUGE || harvest == Harvest.CRYSTALLIZER
            || harvest == Harvest.MERCURY;
    }

    private static int index(int[] values, int level) {
        if (level < 0) {
            return values[0];
        }
        if (level >= values.length) {
            return values[values.length - 1];
        }
        return values[level];
    }

    private static float floatIndex(float[] values, int level) {
        if (level < 0) {
            return values[0];
        }
        if (level >= values.length) {
            return values[values.length - 1];
        }
        return values[level];
    }

    public static Component describe(Preset preset) {
        if (preset == null || preset.isNone()) {
            return Component.translatable("tooltip.hbm1201machine.ability.none");
        }
        if (preset.area() != null) {
            AreaEntry area = preset.area();
            String key;
            if (area.area() == Area.RECURSION) {
                key = "tooltip.hbm1201machine.ability.recursion";
            } else if (area.area() == Area.HAMMER) {
                key = "tooltip.hbm1201machine.ability.hammer";
            } else if (area.area() == Area.HAMMER_FLAT) {
                key = "tooltip.hbm1201machine.ability.hammer_flat";
            } else {
                key = "tooltip.hbm1201machine.ability.explosion";
            }
            return Component.translatable(key, extension(area));
        }
        HarvestEntry harvest = preset.harvest();
        if (harvest.harvest() == Harvest.SILK) {
            return Component.translatable("tooltip.hbm1201machine.ability.silk");
        }
        if (harvest.harvest() == Harvest.LUCK) {
            return Component.translatable("tooltip.hbm1201machine.ability.luck",
                luckPower(harvest.level()));
        }
        if (harvest.harvest() == Harvest.SMELTER) {
            return Component.translatable("tooltip.hbm1201machine.ability.smelter");
        }
        if (harvest.harvest() == Harvest.SHREDDER) {
            return Component.translatable("tooltip.hbm1201machine.ability.shredder");
        }
        if (harvest.harvest() == Harvest.CENTRIFUGE) {
            return Component.translatable("tooltip.hbm1201machine.ability.centrifuge");
        }
        if (harvest.harvest() == Harvest.CRYSTALLIZER) {
            return Component.translatable("tooltip.hbm1201machine.ability.crystallizer");
        }
        return Component.translatable("tooltip.hbm1201machine.ability.mercury");
    }

    private static String extension(AreaEntry area) {
        if (area.area() == Area.EXPLOSION) {
            return Float.toString(explosionStrength(area.level()));
        }
        if (area.area() == Area.RECURSION) {
            return Integer.toString(recursionRadius(area.level()));
        }
        return Integer.toString(hammerRange(area.level()));
    }
}
