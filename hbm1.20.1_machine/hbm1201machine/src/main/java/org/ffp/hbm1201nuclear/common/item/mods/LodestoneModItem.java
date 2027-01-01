package org.ffp.hbm1201nuclear.common.item.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201nuclear.common.armor.ArmorModType;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.capability.PlayerPropsCapability;
import org.ffp.hbm1201nuclear.common.item.ArmorModItem;

import java.util.List;

/**
 * Old {@code ItemModLodestone}: pulls nearby dropped items while the player's magnet toggle is on
 * (old {@code enableMagnet}, key {@code Z}).
 */
public class LodestoneModItem extends ArmorModItem {

    private final int range;

    public LodestoneModItem(int range) {
        super(ArmorModType.EXTRA, true, true, true, true);
        this.range = range;
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (entity.level().isClientSide || !(entity instanceof Player player)) return;
        HbmPlayerProps props = PlayerPropsCapability.get(player);
        if (props == null || !props.magnetEnabled()) return;

        List<ItemEntity> items = player.level().getEntitiesOfClass(ItemEntity.class,
            player.getBoundingBox().inflate(range));
        for (ItemEntity item : items) {
            Vec3 pull = new Vec3(player.getX() - item.getX(), player.getY() - item.getY(),
                player.getZ() - item.getZ());
            if (pull.lengthSqr() < 1.0E-4D) continue;
            Vec3 dir = pull.normalize();
            Vec3 motion = item.getDeltaMovement().add(dir.scale(0.75D));
            if (dir.y > 0.0D && motion.y < 0.04D) motion = motion.add(0.0D, 0.2D, 0.0D);
            item.setDeltaMovement(motion);
            item.hurtMarked = true;
        }
    }

    @Override
    public List<Component> describe(ItemStack mod) {
        return List.of(
            Component.translatable("tooltip.hbm1201nuclear.armor_mod.lodestone.attracts").withStyle(ChatFormatting.DARK_GRAY),
            Component.translatable("tooltip.hbm1201nuclear.armor_mod.lodestone.range", range)
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
