package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201resource.common.init.ModItems;

/**
 * Old {@code ItemConserve}: eating a can returns a can key; a few joke variants add their own
 * effect (recursion duplicates itself, fist damages the eater, black hole vortex not ported).
 */
public class ConserveItem extends Item {

    public static final String RECURSION = "recursion";
    public static final String FIST = "fist";

    private final String type;

    public ConserveItem(String type, int nutrition, float saturation) {
        super(properties(nutrition, saturation));
        this.type = type;
    }

    private static Properties properties(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder()
            .nutrition(nutrition)
            .saturationMod(saturation)
            .build());
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof Player player) {
            player.getInventory().add(new ItemStack(ModItems.CAN_KEY.get()));
            if (RECURSION.equals(type) && level.random.nextInt(10) != 0) {
                player.getInventory().add(new ItemStack(this));
            } else if (FIST.equals(type)) {
                player.hurt(level.damageSources().magic(), 2.0F);
            }
        }
        return result;
    }
}
