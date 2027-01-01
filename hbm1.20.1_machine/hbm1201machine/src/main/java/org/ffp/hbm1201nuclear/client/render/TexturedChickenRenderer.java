package org.ffp.hbm1201nuclear.client.render;

import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Chicken;

/** Vanilla chicken model with a nuclear-module texture (wildfire / SA328 variants). */
public class TexturedChickenRenderer extends ChickenRenderer {

    private final ResourceLocation texture;

    public TexturedChickenRenderer(EntityRendererProvider.Context context, String texturePath) {
        super(context);
        this.texture = new ResourceLocation("hbm1201nuclear", "textures/entity/" + texturePath + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(Chicken entity) {
        return texture;
    }
}
