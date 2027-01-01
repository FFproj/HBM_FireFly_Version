package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201resource.common.ore.BedrockOreData;
import org.ffp.hbm1201resource.common.ore.BedrockOreDensity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code bedrock_ore_base}: raw bedrock ore sample carrying the six channel densities
 * (Perlin values at the mined column, multiplied by the drill's fortune bonus). Extends the old
 * 0..2 per-channel range.
 */
public class BedrockOreBaseItem extends Item {

    public static final String DENSITY_TAG = "Density";

    public BedrockOreBaseItem(Properties properties) {
        super(properties);
    }

    public static double getAmount(ItemStack stack, BedrockOreData.Type type) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(DENSITY_TAG)) return 0D;
        CompoundTag density = tag.getCompound(DENSITY_TAG);
        return density.contains(type.id()) ? density.getDouble(type.id()) : 0D;
    }

    public static void setAmounts(ItemStack stack, double[] amounts) {
        CompoundTag density = new CompoundTag();
        for (int i = 0; i < BedrockOreData.ALL.size() && i < amounts.length; i++) {
            density.putDouble(BedrockOreData.ALL.get(i).id(), amounts[i]);
        }
        stack.getOrCreateTag().put(DENSITY_TAG, density);
    }

    /** Old {@code ItemBedrockOreBase.setOreAmount(stack, x, z, multiplier)}. */
    public static void setColumnAmounts(ItemStack stack, int x, int z, double multiplier) {
        double[] amounts = new double[BedrockOreData.ALL.size()];
        for (int i = 0; i < amounts.length; i++) {
            amounts[i] = BedrockOreDensity.getOreLevel(x, z, BedrockOreData.ALL.get(i)) * multiplier;
        }
        setAmounts(stack, amounts);
    }

    public static ItemStack create(int x, int z, double multiplier) {
        ItemStack stack = new ItemStack(org.ffp.hbm1201resource.common.init.ModItems.BEDROCK_ORE_BASE.get());
        setColumnAmounts(stack, x, z, multiplier);
        return stack;
    }

    /** Old {@code translateDensity(double)}. */
    public static String densityKey(double density) {
        if (density <= 0.1D) return "item.hbm1201resource.ore_density_scanner.verypoor";
        if (density <= 0.35D) return "item.hbm1201resource.ore_density_scanner.poor";
        if (density <= 0.75D) return "item.hbm1201resource.ore_density_scanner.low";
        if (density >= 1.9D) return "item.hbm1201resource.ore_density_scanner.excellent";
        if (density >= 1.65D) return "item.hbm1201resource.ore_density_scanner.veryhigh";
        if (density >= 1.25D) return "item.hbm1201resource.ore_density_scanner.high";
        return "item.hbm1201resource.ore_density_scanner.moderate";
    }

    public static ChatFormatting densityColor(double density) {
        if (density <= 0.1D) return ChatFormatting.DARK_RED;
        if (density <= 0.35D) return ChatFormatting.RED;
        if (density <= 0.75D) return ChatFormatting.GOLD;
        if (density >= 1.9D) return ChatFormatting.AQUA;
        if (density >= 1.65D) return ChatFormatting.BLUE;
        if (density >= 1.25D) return ChatFormatting.GREEN;
        return ChatFormatting.YELLOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        boolean any = false;
        for (BedrockOreData.Type type : BedrockOreData.ALL) {
            double amount = getAmount(stack, type);
            any = true;
            tooltip.add(Component.translatable(type.translationKey())
                .append(": " + (((int) (amount * 100D)) / 100D) + " (")
                .append(Component.translatable(densityKey(amount)).withStyle(densityColor(amount)))
                .append(")"));
        }
        if (!any) tooltip.add(Component.translatable("item.hbm1201resource.bedrock_ore_base.empty")
            .withStyle(ChatFormatting.DARK_GRAY));
    }
}
