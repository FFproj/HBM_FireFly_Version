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
 * Old {@code ItemCustomMissilePart}: one stackable part of a custom missile. The values are
 * carried on the item itself (not NBT) because the part identity is the item; a missile assembled
 * from parts stores the part stacks in its own NBT.
 *
 * <p>Numbers and enum names mirror the 1.0.27 source so the stats stay comparable; behaviour
 * (assembly, flight, impact) lands with the missile entity batch.</p>
 */
public class ItemMissilePart extends Item {

    public enum PartType {
        CHIP,
        WARHEAD,
        FUSELAGE,
        FINS,
        THRUSTER
    }

    public enum PartSize {
        /** Chips fit anywhere. */
        ANY,
        /** Tips and thrusters that terminate a stack. */
        NONE,
        SIZE_10,
        SIZE_15,
        SIZE_20
    }

    public enum WarheadType {
        HE,
        INC,
        BUSTER,
        CLUSTER,
        NUCLEAR,
        TX,
        N2,
        BALEFIRE,
        SCHRAB,
        TAINT,
        CLOUD,
        TURBINE,
        CUSTOM0, CUSTOM1, CUSTOM2, CUSTOM3, CUSTOM4,
        CUSTOM5, CUSTOM6, CUSTOM7, CUSTOM8, CUSTOM9
    }

    public enum FuelType {
        KEROSENE,
        SOLID,
        HYDROGEN,
        XENON,
        BALEFIRE
    }

    public enum Rarity {
        COMMON,
        UNCOMMON,
        RARE,
        EPIC,
        LEGENDARY,
        SEWS_CLOTHES_AND_SUCKS_HORSE_COCK
    }

    public PartType type;
    public PartSize top;
    public PartSize bottom;
    public float health;
    /** Chip: {inaccuracy}. Warhead: {type, punch, weight}. Fuselage: {fuel, fuelAmount}. */
    public Object[] attributes;
    public Rarity rarity;
    public String author;
    public String title;
    public String witty;

    public ItemMissilePart(Properties properties) {
        super(properties);
    }

    public ItemMissilePart chip(float inaccuracy) {
        this.type = PartType.CHIP;
        this.top = PartSize.ANY;
        this.bottom = PartSize.ANY;
        this.attributes = new Object[]{inaccuracy};
        return this;
    }

    public ItemMissilePart warhead(WarheadType warhead, float punch, float weight, PartSize size) {
        this.type = PartType.WARHEAD;
        this.top = PartSize.NONE;
        this.bottom = size;
        this.attributes = new Object[]{warhead, punch, weight};
        return this;
    }

    public ItemMissilePart fuselage(FuelType fuel, float fuelAmount, PartSize sizeTop,
                                    PartSize sizeBottom) {
        this.type = PartType.FUSELAGE;
        this.top = sizeTop;
        this.bottom = sizeBottom;
        this.attributes = new Object[]{fuel, fuelAmount};
        return this;
    }

    public ItemMissilePart fins(float inaccuracy, PartSize size) {
        this.type = PartType.FINS;
        this.top = size;
        this.bottom = size;
        this.attributes = new Object[]{inaccuracy};
        return this;
    }

    public ItemMissilePart thruster(FuelType fuel, float consumption, float lift, PartSize size) {
        this.type = PartType.THRUSTER;
        this.top = size;
        this.bottom = PartSize.NONE;
        this.attributes = new Object[]{fuel, consumption, lift};
        return this;
    }

    public ItemMissilePart health(float value) {
        this.health = value;
        return this;
    }

    public ItemMissilePart meta(Rarity rarity, String author, String title, String witty) {
        this.rarity = rarity;
        this.author = author;
        this.title = title;
        this.witty = witty;
        return this;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        if (type == null) return;
        PartSize displaySize = type == PartType.WARHEAD ? bottom
            : type == PartType.THRUSTER ? top : top;
        tooltip.add(Component.translatable("tooltip.hbm1201machine.part.type",
            Component.translatable("tooltip.hbm1201machine.part.type."
                + type.name().toLowerCase(Locale.ROOT)),
            sizeComponent(displaySize)).withStyle(ChatFormatting.GRAY));

        if (attributes != null) {
            switch (type) {
                case CHIP, FINS -> tooltip.add(line("inaccuracy", number(attributes[0])));
                case WARHEAD -> {
                    tooltip.add(line("type", Component.translatable(
                        "tooltip.hbm1201machine.warhead."
                            + String.valueOf(attributes[0]).toLowerCase(Locale.ROOT))));
                    tooltip.add(line("punch", number(attributes[1])));
                    tooltip.add(line("weight", number(attributes[2])));
                }
                case FUSELAGE -> {
                    tooltip.add(line("fuel", Component.translatable(
                        "tooltip.hbm1201machine.fueltype."
                            + String.valueOf(attributes[0]).toLowerCase(Locale.ROOT))));
                    tooltip.add(line("capacity", number(attributes[1]) + " mB"));
                }
                case THRUSTER -> {
                    tooltip.add(line("fuel", Component.translatable(
                        "tooltip.hbm1201machine.fueltype."
                            + String.valueOf(attributes[0]).toLowerCase(Locale.ROOT))));
                    tooltip.add(line("consumption", number(attributes[1])));
                    tooltip.add(line("lift", number(attributes[2])));
                }
                default -> { }
            }
        }
        if (health > 0.0F) tooltip.add(line("durability", number(health)));
        if (rarity != null) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.part.rarity",
                Component.translatable("tooltip.hbm1201machine.rarity."
                    + rarity.name().toLowerCase(Locale.ROOT)))
                .withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (author != null && !author.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.part.author", author)
                .withStyle(ChatFormatting.GRAY));
        }
        if (title != null && !title.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.part.title", title)
                .withStyle(ChatFormatting.GOLD));
        }
        if (witty != null && !witty.isEmpty()) {
            tooltip.add(Component.literal(witty)
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
    }

    private static Component line(String label, Object value) {
        Component display;
        if (value instanceof Component component) {
            display = component;
        } else {
            display = Component.literal(String.valueOf(value));
        }
        return Component.translatable("tooltip.hbm1201machine.part.line",
            Component.translatable("tooltip.hbm1201machine.part.label." + label), display)
            .withStyle(ChatFormatting.GRAY);
    }

    public static Component sizeComponent(PartSize size) {
        return Component.translatable("tooltip.hbm1201machine.size."
            + (size == null ? "none" : size.name().toLowerCase(Locale.ROOT)));
    }

    private static String number(Object value) {
        if (value instanceof Float f) {
            return f == Math.round(f) ? String.valueOf(f.intValue()) : String.valueOf(f);
        }
        return String.valueOf(value);
    }

    public static String sizeName(PartSize size) {
        if (size == null) return "any";
        return switch (size) {
            case ANY -> "any";
            case NONE -> "-";
            case SIZE_10 -> "1.0m";
            case SIZE_15 -> "1.5m";
            case SIZE_20 -> "2.0m";
        };
    }
}
