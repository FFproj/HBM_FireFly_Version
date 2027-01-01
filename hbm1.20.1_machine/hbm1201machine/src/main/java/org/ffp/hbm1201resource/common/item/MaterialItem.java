package org.ffp.hbm1201resource.common.item;

import net.minecraft.world.item.Item;
import com.fireflytech.core.api.material.MaterialShape;
import org.ffp.hbm1201resource.common.material.MaterialInfo;

/** A generated material item (ingot/dust/plate/...); identity for future tags/recipes. */
public class MaterialItem extends Item {

    private final MaterialInfo material;
    private final MaterialShape shape;

    public MaterialItem(Properties properties, MaterialInfo material, MaterialShape shape) {
        super(properties);
        this.material = material;
        this.shape = shape;
    }

    public MaterialInfo material() {
        return material;
    }

    public MaterialShape shape() {
        return shape;
    }
}
