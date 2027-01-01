package org.ffp.hbm1201nuclear.common.item.mods;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/**
 * Old {@code ItemModRevive} / {@code ItemModShackles}: spend a charge to survive a lethal hit.
 *
 * <p>The old item used durability as the counter; this port stores the used count in the mod
 * stack's NBT so the infinite shackles variant behaves the same way (old shackles had
 * {@code maxDamage = 0} but still counted hits for the radiation penalty).</p>
 */
public class ReviveModItem extends ArmorModItem {

    private static final String NBT_USED = "hbm_revives_used";

    private final int maxRevives;
    private final boolean shackles;

    public ReviveModItem(int maxRevives, boolean shackles) {
        super(ArmorModType.EXTRA, false, false, true, false);
        this.maxRevives = maxRevives;
        this.shackles = shackles;
    }

    public boolean shackles() {
        return shackles;
    }

    public int used(ItemStack mod) {
        return mod.hasTag() ? mod.getTag().getInt(NBT_USED) : 0;
    }

    public int remaining(ItemStack mod) {
        return shackles ? Integer.MAX_VALUE : Math.max(0, maxRevives - used(mod));
    }

    /** Marks one charge spent; returns the new used count. */
    public int consume(ItemStack mod) {
        int used = used(mod) + 1;
        mod.getOrCreateTag().putInt(NBT_USED, used);
        return used;
    }

    /** Shackles only trigger below 1000 RAD and add {@code used²} radiation each time. */
    public boolean canTrigger(net.minecraft.world.entity.LivingEntity entity, ItemStack mod) {
        if (!shackles) return true;
        return RadiationSystem.dose(entity) < 1000.0D;
    }

    public void onTriggered(net.minecraft.world.entity.LivingEntity entity, ItemStack mod,
                            int used) {
        if (!shackles) return;
        RadiationSystem.addDose(entity, (double) used * used);
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        if (shackles) {
            return List.of(
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.revive.speak")
                    .withStyle(ChatFormatting.RED),
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.revive.die")
                    .withStyle(ChatFormatting.RED),
                Component.translatable("tooltip.hbm1201nuclear.armor_mod.revive.inf").withStyle(ChatFormatting.GOLD));
        }
        return List.of(Component.translatable("tooltip.hbm1201nuclear.armor_mod.revive.left", remaining(mod))
            .withStyle(ChatFormatting.GOLD));
    }
}
