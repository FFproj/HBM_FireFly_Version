package org.ffp.hbm1201resource.common.item;

import com.fireflytech.core.api.machine.MachineTool;
import com.fireflytech.core.api.machine.MachineToolType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ported legacy {@code ItemWrench} (and its archineer / flipped variants).
 *
 * <p>The old wrench was a steel sword that linked legacy pipe anchors. The port's fluid pipes
 * connect automatically and have no anchor concept, so the right-click is mapped to machine
 * rotation instead (documented deviation, 分析/515): rotating a one-block machine updates its
 * {@code FACING} state, which also moves the render and the fluid port cells. Sliced/multiblock
 * machines refuse rotation because their shell footprint is fixed at placement time.
 */
public class WrenchItem extends SwordItem implements MachineTool {

    public WrenchItem(Properties properties, int durability, float attackDamage) {
        // The tier must be built by a static helper: constructing it inside the super(...) argument
        // list leaves an uninitialized `this` in the frame, which the dev monitor's constructor
        // transformer turns into a VerifyError (same trap as CMD-300 / [[hbm-devmonitor-verifyerror]]).
        super(tier(durability, attackDamage), 0, -2.4F, properties);
    }

    private static Tier tier(int durability, float attackDamage) {
        return new WrenchTier(durability, attackDamage);
    }

    @Override
    public MachineToolType machineToolType() {
        return MachineToolType.WRENCH;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201resource.tool.wrench")
            .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    /** The old wrench material (steel) with per-variant durability and damage. */
    private record WrenchTier(int uses, float damage) implements Tier {

        @Override
        public int getUses() {
            return uses;
        }

        @Override
        public float getSpeed() {
            return 6.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return damage;
        }

        @Override
        public int getLevel() {
            return 2;
        }

        @Override
        public int getEnchantmentValue() {
            return 14;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(Items.IRON_INGOT);
        }
    }
}
