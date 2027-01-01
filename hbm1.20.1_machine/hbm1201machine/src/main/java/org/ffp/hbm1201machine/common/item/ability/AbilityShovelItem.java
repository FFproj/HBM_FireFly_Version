package org.ffp.hbm1201machine.common.item.ability;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import org.ffp.hbm1201machine.common.item.ToolTier;
import org.jetbrains.annotations.Nullable;

/** Shovel with the old ability presets; keeps vanilla path flattening. */
public class AbilityShovelItem extends ShovelItem implements AbilityTool {

    private final ToolAbilitySpec spec;

    public AbilityShovelItem(ToolTier tier, float oldDamage, ToolAbilitySpec spec,
                             Item.Properties properties) {
        super(tier, oldDamage - tier.getAttackDamageBonus(), -3.0F, properties);
        this.spec = spec;
    }

    @Override
    public ToolAbilitySpec abilitySpec() {
        return spec;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player,
            InteractionHand hand) {
        return AbilityToolLogic.cycle(spec, level, player, hand);
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        return AbilityToolLogic.onBlockStartBreak(spec, stack, player.level(), pos, player);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (!AbilityToolLogic.canOperate(spec, stack)) {
            return 1.0F;
        }
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        if (!AbilityToolLogic.canOperate(spec, stack)) {
            return false;
        }
        return super.isCorrectToolForDrops(state);
    }

    @Override
    public @Nullable ICapabilityProvider initCapabilities(ItemStack stack,
            @Nullable CompoundTag nbt) {
        return AbilityToolLogic.capabilityProvider(spec, stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return AbilityToolLogic.isBarVisible(spec, stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return AbilityToolLogic.barWidth(spec, stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return AbilityToolLogic.barColor();
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos,
            LivingEntity entity) {
        boolean result = super.mineBlock(stack, level, state, pos, entity);
        AbilityToolLogic.afterMine(spec, stack, level, state, pos, entity);
        return result;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        AbilityToolLogic.onHurt(spec, stack, target, attacker);
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip,
            TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        AbilityToolLogic.appendTooltip(spec, stack, tooltip);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return AbilityToolLogic.isFoil(spec, stack) || super.isFoil(stack);
    }
}
