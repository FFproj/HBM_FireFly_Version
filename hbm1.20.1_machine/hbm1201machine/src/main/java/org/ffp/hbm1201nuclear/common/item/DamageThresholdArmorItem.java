package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ArmorHat} / {@code ArmorNo9}: flat damage threshold (DT) on the helmet slot.
 *
 * <p>The threshold is applied by {@code PoweredArmorEvents}: attacks at or below it are blocked
 * outright and larger hits lose {@code threshold} damage. The hat also deletes itself when
 * dropped, exactly like the old {@code onEntityItemUpdate}.</p>
 */
public class DamageThresholdArmorItem extends LegacyArmorItem {

    private final float threshold;
    private final boolean breakSoundOnBlock;
    private final boolean vanishesWhenDropped;

    public DamageThresholdArmorItem(ArmorMaterial material, Type type, Properties properties,
                                    @Nullable String armorTexture, float threshold,
                                    boolean breakSoundOnBlock, boolean vanishesWhenDropped) {
        super(material, type, properties, armorTexture);
        this.threshold = threshold;
        this.breakSoundOnBlock = breakSoundOnBlock;
        this.vanishesWhenDropped = vanishesWhenDropped;
    }

    public float threshold() {
        return threshold;
    }

    public boolean breakSoundOnBlock() {
        return breakSoundOnBlock;
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        // Old ArmorHat: a dropped hat is deleted immediately.
        if (vanishesWhenDropped) {
            entity.discard();
            return true;
        }
        return false;
    }
}
