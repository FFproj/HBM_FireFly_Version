package org.ffp.hbm1201machine.common.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/**
 * Block item whose icon is a 3D model rendered by {@code RbmkItemRenderer} (old HBM rendered
 * these through its own inventory renderers). The custom renderer is client-only; the item
 * model JSON uses {@code builtin/entity} so {@code ItemRenderer} takes that branch.
 */
public class RbmkBlockItem extends BlockItem {

    public RbmkBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
                getCustomRenderer() {
                return org.ffp.hbm1201machine.client.render.RbmkItemRenderer.instance();
            }
        });
    }
}
