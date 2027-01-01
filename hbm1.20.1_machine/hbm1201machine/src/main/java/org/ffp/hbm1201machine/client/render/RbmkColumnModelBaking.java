package org.ffp.hbm1201machine.client.render;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Bakes the fuel channel's static {@code Cap}/{@code Inner} groups into the block model so the
 * chunk mesh carries them. The old HBM renderer did the same through
 * {@code ISimpleBlockRenderingHandler}; the block-entity renderer then only has to draw the
 * tinted rod bundle (and nothing at all for covered or interior blocks).
 *
 * <p>The baking map in 1.20.1 is keyed by {@code ModelResourceLocation}s (the {@code #variant}
 * suffix is part of the path), so the block variant and its inventory model are matched by name.
 * Sprites are resolved lazily by {@link RbmkColumnBakedModel}; the old top/inner textures are not
 * referenced by any model and are only available once the block atlas is stitched.</p>
 */
@Mod.EventBusSubscriber(modid = "hbm1201machine", value = Dist.CLIENT,
    bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RbmkColumnModelBaking {

    /** Fuel channel block name -> old texture prefix. */
    private static final String[][] MODELS = {
        {"rbmk_rod", "rbmk_element"},
        {"rbmk_rod_mod", "rbmk_element_mod"},
        {"rbmk_rod_reasim", "rbmk_element_reasim"},
        {"rbmk_rod_reasim_mod", "rbmk_element_reasim_mod"}
    };

    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<ResourceLocation, BakedModel> models = event.getModels();
        List<ResourceLocation> keys = new ArrayList<>(models.keySet());
        for (String[] entry : MODELS) {
            ResourceLocation top = new ResourceLocation("hbm1201machine",
                "block/rbmk/" + entry[1] + "_top");
            ResourceLocation inner = new ResourceLocation("hbm1201machine",
                "block/rbmk/" + entry[1] + "_inner");
            for (ResourceLocation key : keys) {
                if (!key.getNamespace().equals("hbm1201machine")) continue;
                // World models are ModelResourceLocations; the variant lives outside getPath().
                if (!(key instanceof net.minecraft.client.resources.model
                    .ModelResourceLocation mrl)) continue;
                if (!mrl.getPath().equals(entry[0]) || !mrl.getVariant().isEmpty()) continue;
                BakedModel base = models.get(key);
                if (base == null || base instanceof RbmkColumnBakedModel) continue;
                models.put(key, new RbmkColumnBakedModel(base, RbmkColumnModels.ELEMENT,
                    top, inner));
            }
        }
    }

    private RbmkColumnModelBaking() {
    }
}
