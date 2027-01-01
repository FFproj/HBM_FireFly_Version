package org.ffp.hbm1201machine.common.item.ability;

import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import org.jetbrains.annotations.Nullable;
import org.ffp.hbm1201machine.common.item.ToolTier;

/**
 * Pickaxe with the old ability presets. Extends {@link DiggerItem} rather than
 * {@code PickaxeItem} because the old tool damage values include halves (e.g. 4.5).
 */
public class AbilityPickaxeItem extends DiggerItem implements AbilityTool {

    private final ToolAbilitySpec spec;
    private final boolean miner;

    public AbilityPickaxeItem(ToolTier tier, float oldDamage, boolean miner,
                              ToolAbilitySpec spec, Item.Properties properties) {
        super(oldDamage - tier.getAttackDamageBonus(), -2.8F, tier,
            BlockTags.MINEABLE_WITH_PICKAXE, properties);
        this.spec = spec;
        this.miner = miner;
    }

    @Override
    public ToolAbilitySpec abilitySpec() {
        return spec;
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction toolAction) {
        if (ToolActions.PICKAXE_DIG.equals(toolAction)) {
            return true;
        }
        if (miner && ToolActions.SHOVEL_DIG.equals(toolAction)) {
            return true;
        }
        return super.canPerformAction(stack, toolAction);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        if (!AbilityToolLogic.canOperate(spec, stack)) {
            return false;
        }
        return isCorrectToolForDrops(state);
    }

    @Override
    public boolean isCorrectToolForDrops(BlockState state) {
        if (miner && state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) {
                return getTier().getLevel() >= 3;
            }
            return true;
        }
        return super.isCorrectToolForDrops(state);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (!AbilityToolLogic.canOperate(spec, stack)) {
            return 1.0F;
        }
        if (miner && state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return getTier().getSpeed();
        }
        return super.getDestroySpeed(stack, state);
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
    public boolean isFoil(ItemStack stack) {
        return AbilityToolLogic.isFoil(spec, stack) || super.isFoil(stack);
    }
}
