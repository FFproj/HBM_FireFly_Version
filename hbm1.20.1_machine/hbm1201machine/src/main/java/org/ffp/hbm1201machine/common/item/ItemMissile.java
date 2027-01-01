package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Old {@code ItemMissile}: a complete, pre-assembled missile. Form factor decides the launch pad
 * it fits; tier is the old progression gate; fuel is prefilled (solid) or loaded at the pad.
 *
 * <p>Flight and impact arrive with the entity batch; this class only carries the identity and
 * the tooltip lines the old item showed.</p>
 */
public class ItemMissile extends Item {

    public enum MissileFormFactor {
        ABM(MissileFuel.SOLID),
        MICRO(MissileFuel.SOLID),
        V2(MissileFuel.ETHANOL_PEROXIDE),
        STRONG(MissileFuel.KEROSENE_PEROXIDE),
        HUGE(MissileFuel.KEROSENE_LOXY),
        ATLAS(MissileFuel.JETFUEL_LOXY),
        OTHER(MissileFuel.KEROSENE_PEROXIDE);

        public final MissileFuel defaultFuel;

        MissileFormFactor(MissileFuel defaultFuel) {
            this.defaultFuel = defaultFuel;
        }
    }

    public enum MissileTier {
        TIER0("Tier 0"),
        TIER1("Tier 1"),
        TIER2("Tier 2"),
        TIER3("Tier 3"),
        TIER4("Tier 4");

        public final String display;

        MissileTier(String display) {
            this.display = display;
        }
    }

    public enum MissileFuel {
        SOLID("Prefueled", 0),
        ETHANOL_PEROXIDE("Ethanol + Peroxide", 4_000),
        KEROSENE_PEROXIDE("Kerosene + Peroxide", 8_000),
        KEROSENE_LOXY("Kerosene + Liquid Oxygen", 12_000),
        JETFUEL_LOXY("Jet Fuel + Liquid Oxygen", 16_000);

        public final String display;
        public final int defaultCap;

        MissileFuel(String display, int defaultCap) {
            this.display = display;
            this.defaultCap = defaultCap;
        }
    }

    public final MissileFormFactor formFactor;
    public final MissileTier tier;
    public final MissileFuel fuel;
    public int fuelCap;
    public boolean launchable = true;

    public ItemMissile(Properties properties, MissileFormFactor form, MissileTier tier) {
        this(properties, form, tier, form.defaultFuel);
    }

    public ItemMissile(Properties properties, MissileFormFactor form, MissileTier tier,
                       @Nullable MissileFuel fuel) {
        super(properties);
        this.formFactor = form;
        this.tier = tier;
        this.fuel = fuel == null ? form.defaultFuel : fuel;
        this.fuelCap = this.fuel.defaultCap;
    }

    public ItemMissile notLaunchable() {
        this.launchable = false;
        return this;
    }

    public ItemMissile fuelCap(int cap) {
        this.fuelCap = cap;
        return this;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201machine.missile.tier",
            Component.translatable("tooltip.hbm1201machine.tier."
                + tier.name().toLowerCase(Locale.ROOT)))
            .withStyle(ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.missile.form",
            Component.translatable("tooltip.hbm1201machine.form."
                + formFactor.name().toLowerCase(Locale.ROOT)))
            .withStyle(ChatFormatting.GRAY));
        if (!launchable) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.missile.not_launchable")
                .withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.add(Component.translatable("tooltip.hbm1201machine.missile.fuel",
            Component.translatable("tooltip.hbm1201machine.fueltype."
                + fuel.name().toLowerCase(Locale.ROOT))).withStyle(ChatFormatting.GRAY));
        if (fuelCap > 0) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.missile.fuel_capacity",
                fuelCap).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.hbm1201machine.missile.form_line",
            Component.translatable("tooltip.hbm1201machine.form."
                + formFactor.name().toLowerCase(Locale.ROOT)))
            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
