package org.ffp.hbm1201machine.common.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/**
 * Block item for the launcher family. The old mod drew these with dedicated inventory renderers;
 * the 3D icon comes from {@code LaunchPadItemRenderer} and the item models use
 * {@code builtin/entity}.
 */
public class LaunchPadItem extends BlockItem {

    public LaunchPadItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
                getCustomRenderer() {
                return org.ffp.hbm1201machine.client.render.LaunchPadItemRenderer.instance();
            }
        });
    }
}
