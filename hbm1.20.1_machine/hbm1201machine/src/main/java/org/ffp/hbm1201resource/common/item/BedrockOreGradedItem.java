package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201resource.common.ore.BedrockOreData;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** One flattened variant of the old {@code ItemBedrockOreNew} (grade x type). */
public class BedrockOreGradedItem extends Item {

    private final BedrockOreData.Grade grade;
    private final BedrockOreData.Type type;

    public BedrockOreGradedItem(Properties properties, BedrockOreData.Grade grade,
                                BedrockOreData.Type type) {
        super(properties);
        this.grade = grade;
        this.type = type;
    }

    public BedrockOreData.Grade grade() {
        return grade;
    }

    public BedrockOreData.Type type() {
        return type;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(grade.translationKey(),
            Component.translatable(type.translationKey()));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        for (BedrockOreData.Trait trait : grade.traits()) {
            tooltip.add(Component.translatable(
                "item.hbm1201resource.bedrock_ore.trait." + trait.name().toLowerCase())
                .withStyle(ChatFormatting.GRAY));
        }
    }
}
