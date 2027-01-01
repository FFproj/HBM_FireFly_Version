package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.FuelType;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.PartSize;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.WarheadType;
import org.ffp.hbm1201machine.common.missile.MissileItems;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemCustomMissile}: a missile assembled from five parts. 1.7.10 stored numeric item
 * ids; 1.20.1 stores the registry name of each part, which survives remapping and mod updates.
 */
public class ItemCustomMissile extends Item {

    public static final String CHIP = "chip";
    public static final String WARHEAD = "warhead";
    public static final String FUSELAGE = "fuselage";
    public static final String STABILITY = "stability";
    public static final String THRUSTER = "thruster";

    public ItemCustomMissile(Properties properties) {
        super(properties);
    }

    /** Builds the assembled missile from the five part stacks (stability may be empty). */
    public static ItemStack build(ItemStack chip, ItemStack warhead, ItemStack fuselage,
                                  @Nullable ItemStack stability, ItemStack thruster) {
        ItemStack missile = new ItemStack(MissileItems.MISSILE_CUSTOM.get());
        CompoundTag tag = missile.getOrCreateTag();
        tag.putString(CHIP, keyOf(chip));
        tag.putString(WARHEAD, keyOf(warhead));
        tag.putString(FUSELAGE, keyOf(fuselage));
        tag.putString(THRUSTER, keyOf(thruster));
        if (stability != null && !stability.isEmpty()) {
            tag.putString(STABILITY, keyOf(stability));
        }
        return missile;
    }

    private static String keyOf(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** Resolves one part of an assembled missile, or {@code null} when absent. */
    @Nullable
    public static ItemMissilePart part(ItemStack missile, String key) {
        CompoundTag tag = missile.getTag();
        if (tag == null || !tag.contains(key)) return null;
        String name = tag.getString(key);
        if (name.isEmpty()) return null;
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(name));
        return item instanceof ItemMissilePart part ? part : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        ItemMissilePart chip = part(stack, CHIP);
        ItemMissilePart warhead = part(stack, WARHEAD);
        ItemMissilePart fuselage = part(stack, FUSELAGE);
        ItemMissilePart stability = part(stack, STABILITY);
        ItemMissilePart thruster = part(stack, THRUSTER);
        if (chip == null || warhead == null || fuselage == null || thruster == null) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.custom.unassembled")
                .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.translatable("tooltip.hbm1201machine.custom.warhead",
            Component.translatable("tooltip.hbm1201machine.warhead."
                + String.valueOf(warhead.attributes[0]).toLowerCase(java.util.Locale.ROOT)))
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.custom.strength",
            number(warhead.attributes[1])).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.custom.fuel",
            Component.translatable("tooltip.hbm1201machine.fueltype."
                + ((FuelType) fuselage.attributes[0]).name().toLowerCase(java.util.Locale.ROOT)))
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.custom.fuel_amount",
            number(fuselage.attributes[1])).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.custom.chip_inaccuracy",
            Math.round(percent(chip.attributes[0]))).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.custom.fin_inaccuracy",
            stability == null ? 100 : Math.round(percent(stability.attributes[0])))
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.custom.size",
            ItemMissilePart.sizeComponent(fuselage.top),
            ItemMissilePart.sizeComponent(fuselage.bottom)).withStyle(ChatFormatting.GRAY));
    }

    private static String fuelName(FuelType fuel) {
        return switch (fuel) {
            case KEROSENE -> "Kerosene";
            case SOLID -> "Solid";
            case HYDROGEN -> "Hydrogen";
            case XENON -> "Xenon";
            case BALEFIRE -> "Balefire";
        };
    }

    private static float percent(Object value) {
        return value instanceof Float f ? f * 100.0F : 0.0F;
    }

    private static String number(Object value) {
        if (value instanceof Float f) {
            return f == Math.round(f) ? String.valueOf(f.intValue()) : String.valueOf(f);
        }
        return String.valueOf(value);
    }

    @SuppressWarnings("unused")
    private static PartSize sizeOf(ItemMissilePart part) {
        return part.type == ItemMissilePart.PartType.WARHEAD ? part.bottom : part.top;
    }

    @SuppressWarnings("unused")
    private static WarheadType warheadType(ItemMissilePart part) {
        return (WarheadType) part.attributes[0];
    }
}
