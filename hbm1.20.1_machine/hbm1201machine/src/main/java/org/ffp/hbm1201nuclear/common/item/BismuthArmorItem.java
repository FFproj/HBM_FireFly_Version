package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ArmorMaterial;

/**
 * Old {@code ArmorBismuth}: a plain {@code ArmorFSB} whose helmet carries
 * {@code setDashCount(3)}. {@code cloneStats} copied the count to every piece, but the old dash
 * handler only read the chestplate, so the value is stored here and only the chest item uses it.
 *
 * <p>The dash itself lives in {@code PlayerPropsEvents}; this class only declares how many dashes
 * the worn piece grants.</p>
 */
public class BismuthArmorItem extends SetBonusArmorItem {

    private final int dashCount;

    public BismuthArmorItem(ArmorMaterial material, Type type, int dashCount,
                            MobEffectInstance... effects) {
        super(material, type, single(), null, false, false, effects);
        this.dashCount = dashCount;
    }

    /** Extracted so the constructor's super() argument holds no inline new (devmonitor trap). */
    private static net.minecraft.world.item.Item.Properties single() {
        return new net.minecraft.world.item.Item.Properties().stacksTo(1);
    }

    public int dashCount() {
        return dashCount;
    }
}
