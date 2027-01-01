package org.ffp.hbm1201machine.common.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** Friendly block item: the 3D icon comes from {@code TurretItemRenderer.FRIENDLY}. */
public class TurretFriendlyItem extends BlockItem {

    public TurretFriendlyItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
                getCustomRenderer() {
                return org.ffp.hbm1201machine.client.render.TurretItemRenderer.FRIENDLY;
            }
        });
    }
}
