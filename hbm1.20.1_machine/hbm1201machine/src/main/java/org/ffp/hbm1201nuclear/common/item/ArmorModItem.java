package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code ItemArmorMod}: an item that installs into one of the nine armor-table slots.
 *
 * <p>Subclasses override the behaviour hooks; the base class owns the applicability flags and the
 * shared tooltip (old {@code armorMod.*} language keys).</p>
 */
public class ArmorModItem extends Item {

    private final ArmorModType type;
    private final boolean helmet;
    private final boolean chestplate;
    private final boolean leggings;
    private final boolean boots;

    public ArmorModItem(ArmorModType type, boolean helmet, boolean chestplate,
                        boolean leggings, boolean boots) {
        this(single(), type, helmet, chestplate, leggings, boots);
    }

    /** Variant for mods with durability (inserts). */
    protected ArmorModItem(Properties properties, ArmorModType type, boolean helmet,
                           boolean chestplate, boolean leggings, boolean boots) {
        super(properties);
        this.type = type;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
    }

    /** No inline new in the super arguments (devmonitor constructor instrumentation). */
    private static Properties single() {
        return new Properties().stacksTo(1);
    }

    public ArmorModType type() {
        return type;
    }

    /** Old {@code isApplicable}'s per-piece test. */
    public boolean fits(ArmorItem.Type armorType) {
        return switch (armorType) {
            case HELMET -> helmet;
            case CHESTPLATE -> chestplate;
            case LEGGINGS -> leggings;
            case BOOTS -> boots;
        };
    }

    // ------------------------------------------------------------------ behaviour hooks

    /** Old {@code modUpdate}: called every tick for each worn armor piece carrying this mod. */
    public void modUpdate(LivingEntity entity, ItemStack armor) {}

    /** Old {@code modDamage}: called from {@code LivingHurtEvent} before vanilla armor applies. */
    public void modDamage(LivingHurtEvent event, ItemStack armor) {}

    /** Old {@code getModifiers}: called by the periodic attribute refresh. */
    public void applyAttributes(Player player, ItemStack armor, int armorSlot) {}

    /** Called after the mod is written into the armor's NBT. */
    public void onInstalled(ItemStack armor, ItemStack mod) {}

    /** Called after the mod is removed from the armor's NBT. */
    public void onRemoved(ItemStack armor, ItemStack mod) {}

    /** Effect lines shown in this item's own tooltip and in the armor's tooltip. */
    public List<Component> describe(ItemStack mod) {
        return List.of();
    }

    /** Old {@code IArmorModDash#getDashes}: extra bismuth-style dashes granted while worn. */
    public int dashes() {
        return 0;
    }

    // ------------------------------------------------------------------ tooltip

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        for (Component line : describe(stack)) tooltip.add(line);
        tooltip.add(Component.translatable("hbm1201nuclear.armor_mod.applicable")
            .withStyle(ChatFormatting.DARK_PURPLE));
        if (helmet && chestplate && leggings && boots) {
            tooltip.add(Component.literal("  " + Component.translatable(
                "hbm1201nuclear.armor_mod.all").getString())
                .withStyle(ChatFormatting.DARK_PURPLE));
        } else {
            if (helmet) addPart(tooltip, "hbm1201nuclear.armor_mod.helmets");
            if (chestplate) addPart(tooltip, "hbm1201nuclear.armor_mod.chestplates");
            if (leggings) addPart(tooltip, "hbm1201nuclear.armor_mod.leggings");
            if (boots) addPart(tooltip, "hbm1201nuclear.armor_mod.boots");
        }
        tooltip.add(Component.translatable("hbm1201nuclear.armor_mod.slot")
            .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.literal("  " + Component.translatable(
            "hbm1201nuclear.armor_mod.slot." + type.name().toLowerCase()).getString())
            .withStyle(ChatFormatting.DARK_PURPLE));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    private static void addPart(List<Component> tooltip, String key) {
        tooltip.add(Component.literal("  " + Component.translatable(key).getString())
            .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
