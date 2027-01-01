package org.ffp.hbm1201nuclear.client.render;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.PhantomRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Phantom;

/** Vanilla phantom model with a nuclear-module texture (wildfire / SA328 variants). */
public class TexturedPhantomRenderer extends PhantomRenderer {

    private final ResourceLocation texture;

    public TexturedPhantomRenderer(EntityRendererProvider.Context context, String texturePath) {
        super(context);
        this.texture = new ResourceLocation("hbm1201nuclear", "textures/entity/" + texturePath + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(Phantom entity) {
        return texture;
    }
}
