package org.ffp.hbm1201machine.common.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/**
 * Block item for the lantern post. Old HBM drew the item with {@code RenderLantern}; the 3D icon
 * comes from {@code LanternItemRenderer} and the item model uses {@code builtin/entity}.
 */
public class LanternItem extends BlockItem {

    public LanternItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
                getCustomRenderer() {
                return org.ffp.hbm1201machine.client.render.LanternItemRenderer.instance();
            }
        });
    }
}
