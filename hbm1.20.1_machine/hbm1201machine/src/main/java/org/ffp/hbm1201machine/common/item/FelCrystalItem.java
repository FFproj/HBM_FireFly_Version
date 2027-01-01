package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * FEL laser crystal, ported from {@code ItemFELCrystal}: the wavelength it carries is the laser
 * strength used by SILEX recipes. Ordinal order matters — a SILEX only runs a recipe when the
 * beam strength is at least the recipe's.
 */
public class FelCrystalItem extends Item {

    public enum Wavelength {
        NULL("None", "—", 0x010101, 0x010101, ChatFormatting.WHITE),
        IR("Infrared", "780 nm – 1 mm", 0xBB1010, 0xCC4040, ChatFormatting.RED),
        VISIBLE("Visible", "380 – 780 nm", 0x00FF00, 0x00FF00, ChatFormatting.GREEN),
        UV("Ultraviolet", "10 – 380 nm", 0x0A1FC4, 0x00EFFF, ChatFormatting.AQUA),
        GAMMA("Gamma", "< 10 pm", 0x150560, 0xEF00FF, ChatFormatting.LIGHT_PURPLE),
        DRX("Digamma", "??", 0xFF0000, 0xFF0000, ChatFormatting.DARK_RED);

        private final String display;
        private final String range;
        private final int beamColor;
        private final int guiColor;
        private final ChatFormatting textColor;

        Wavelength(String display, String range, int beamColor, int guiColor,
                   ChatFormatting textColor) {
            this.display = display;
            this.range = range;
            this.beamColor = beamColor;
            this.guiColor = guiColor;
            this.textColor = textColor;
        }

        public String display() {
            return Component.translatable("tooltip.hbm1201machine.fel.wavelength."
                + name().toLowerCase(java.util.Locale.ROOT)).getString();
        }
        public String range() { return range; }
        public int beamColor() { return beamColor; }
        public int guiColor() { return guiColor; }
        public ChatFormatting textColor() { return textColor; }

        public static Wavelength byOrdinal(int ordinal) {
            Wavelength[] values = values();
            return ordinal < 0 || ordinal >= values.length ? NULL : values[ordinal];
        }
    }

    private final Wavelength wavelength;

    public FelCrystalItem(Wavelength wavelength) {
        super(properties());
        this.wavelength = wavelength;
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(1);
    }

    public Wavelength wavelength() {
        return wavelength;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.literal("§7" + wavelength.range()));
        tooltip.add(Component.literal("").append(Component.literal(wavelength.display())
            .withStyle(wavelength.textColor())));
    }
}
