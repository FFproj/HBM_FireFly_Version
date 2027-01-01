package org.ffp.hbm1201resource.common.item;

import com.fireflytech.core.api.machine.MachineTool;
import com.fireflytech.core.api.machine.MachineToolType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ported legacy {@code ItemTooling} for the screwdriver / hand-drill family.
 *
 * <p>The old items carried a {@code ToolType} and a durability value ({@code 0} = never wears,
 * used by the desh variants). There is no tool-item base class in this port, so the category and
 * durability come from the item properties; machine blocks damage the stack on a successful
 * {@link com.fireflytech.core.api.machine.MachineBehavior#onToolUse} call.
 */
public class LegacyToolItem extends Item implements MachineTool {

    private final MachineToolType toolType;
    private final String toolKey;

    public LegacyToolItem(Properties properties, MachineToolType toolType, String toolKey) {
        super(properties);
        this.toolType = toolType;
        this.toolKey = toolKey;
    }

    @Override
    public MachineToolType machineToolType() {
        return toolType;
    }

    public String toolKey() {
        return toolKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201resource.tool." + toolKey)
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm1201resource.tool.reference")
            .withStyle(ChatFormatting.DARK_GRAY));
    }
}
