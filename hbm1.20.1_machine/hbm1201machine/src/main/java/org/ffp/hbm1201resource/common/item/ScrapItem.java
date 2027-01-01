package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.material.MoltenMaterial;
import com.fireflytech.core.api.material.MoltenMaterials;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Foundry scrap: a generic item carrying a material id and an amount in quanta (old
 * {@code ItemScraps}). Produced when molten material is shoveled out of a crucible/strand caster/
 * tank, and melted back by the crucible.
 */
public class ScrapItem extends Item {

    public ScrapItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(MaterialStack stack, boolean liquid) {
        ItemStack scrap = new ItemStack(org.ffp.hbm1201resource.common.init.ModItems.SCRAPS.get());
        CompoundTag tag = new CompoundTag();
        tag.putString("Material", stack.material().toString());
        tag.putInt("Amount", stack.amount());
        if (liquid) tag.putBoolean("Liquid", true);
        scrap.setTag(tag);
        return scrap;
    }

    @Nullable
    public static MaterialStack contents(ItemStack stack) {
        if (!(stack.getItem() instanceof ScrapItem)) return null;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("Material")) return null;
        ResourceLocation material = ResourceLocation.tryParse(tag.getString("Material"));
        if (material == null) return null;
        int amount = tag.contains("Amount") ? tag.getInt("Amount") : MaterialShape.INGOT.quanta();
        return new MaterialStack(material, amount);
    }

    public static boolean isLiquid(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("Liquid");
    }

    @Override
    public Component getName(ItemStack stack) {
        MaterialStack contents = contents(stack);
        if (contents == null) return super.getName(stack);
        return Component.translatable(isLiquid(stack)
            ? "item.hbm1201resource.scraps_liquid"
            : "item.hbm1201resource.scraps_named",
            MaterialItemLookup.display(contents.material()));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        MaterialStack contents = contents(stack);
        if (contents == null) return;
        tooltip.add(Component.literal(format(contents.amount())).withStyle(ChatFormatting.GRAY));
        MoltenMaterial material = MoltenMaterials.get(contents.material());
        if (material != null && material.isAdditive()) {
            tooltip.add(Component.translatable("item.hbm1201resource.scraps_additive")
                .withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** Old {@code Mats.formatAmount} without mB: blocks / ingots / nuggets / quanta. */
    public static String format(int amount) {
        int blocks = amount / MaterialShape.BLOCK.quanta();
        amount -= blocks * MaterialShape.BLOCK.quanta();
        int ingots = amount / MaterialShape.INGOT.quanta();
        amount -= ingots * MaterialShape.INGOT.quanta();
        int nuggets = amount / MaterialShape.NUGGET.quanta();
        amount -= nuggets * MaterialShape.NUGGET.quanta();

        StringBuilder out = new StringBuilder();
        if (blocks > 0) out.append(blocks).append(" blocks ");
        if (ingots > 0) out.append(ingots).append(" ingots ");
        if (nuggets > 0) out.append(nuggets).append(" nuggets ");
        if (amount > 0) out.append(amount).append(" quanta");
        return out.toString().trim();
    }
}
