package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Old {@code RailGeneric}: a vanilla-style rail with a custom maximum minecart speed and a
 * flexibility flag. Forge's {@code IForgeBaseRailBlock} hooks provide both values
 * ({@code getRailMaxSpeed} / {@code isFlexibleRail}), so no mixin is needed.
 *
 * <p>Old values: {@code baseSpeed = 0.4}; wood {@code 0.2}, narrow {@code 0.4} (default),
 * highspeed/booster {@code 1.0} and inflexible ("Cannot be used for turns!").
 */
public class LegacyRailBlock extends RailBlock {

    public static final float BASE_SPEED = 0.4F;

    private final float maxSpeed;
    private final boolean flexible;

    public LegacyRailBlock(BlockBehaviour.Properties properties, float maxSpeed, boolean flexible) {
        super(properties);
        this.maxSpeed = maxSpeed;
        this.flexible = flexible;
    }

    @Override
    public float getRailMaxSpeed(BlockState state, Level level, BlockPos pos,
                                 AbstractMinecart cart) {
        return maxSpeed;
    }

    @Override
    public boolean isFlexibleRail(BlockState state, BlockGetter level, BlockPos pos) {
        return flexible;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level,
                                List<Component> tooltip, TooltipFlag flag) {
        float speed = maxSpeed / BASE_SPEED;
        if (speed != 1.0F) {
            String colour = speed > 1.0F ? "§9" : "§c";
            tooltip.add(Component.literal(colour + "Speed: " + (int) (speed * 100.0F) + "%"));
        }
        if (!flexible) {
            tooltip.add(Component.literal("§cCannot be used for turns!"));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
