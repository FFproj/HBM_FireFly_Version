package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import com.fireflytech.core.api.render.MachineRenderState;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import org.ffp.hbm1201machine.Hbm1201machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Orbus fluid sphere, ported from the old {@code RenderOrbus}: the tank contents were drawn as a
 * flat coloured ball inside the cage — radius scaled by the fill, tinted with the fluid colour,
 * bobbing on a sine, unlit.
 *
 * <p>The sphere geometry ({@code sphere_uv.obj}, radius 1 around the machine centre) is the
 * {@code Fluid} group appended to {@code machine_orbus.obj} by
 * {@code hbm_work/gen/gen_storage_render_groups.mjs}. A flat white texture plus the fluid tint
 * reproduces the old "no texture, GL colour" look.
 */
public final class FluidSphereController implements AnimationController {

    /**
     * Sphere centre in model space: the Orbus model is centred on the master block corner (its
     * footprint is x/z -2..2), matching the old {@code glTranslated(0, 2.5, 0)}.
     */
    private static final float CENTRE_X = 0.0F;
    private static final float CENTRE_Y = 2.5F;
    private static final float CENTRE_Z = 0.0F;
    private static final float BOB = 0.125F;

    private static final ResourceLocation WHITE = new ResourceLocation(Hbm1201machine.MODID,
        "textures/models/misc/fluid_white.png");
    private static final RenderType TYPE = RenderType.entitySolid(WHITE);
    private static final Map<BakedModel, List<BakedQuad>> QUADS =
        Collections.synchronizedMap(new WeakHashMap<>());

    @Override
    public void render(AnimationContext context) {
        MachineRenderState state = context.state();
        float fill = Math.min(1.0F, Math.max(0.0F, state.fill()));
        if (fill <= 0.001F) return;
        BakedModel group = MachineGroupModels.of(context, "Fluid");
        if (group == null) return;

        int color = state.fluidColor() & 0xFFFFFF;
        float red = ((color >> 16) & 0xFF) / 255.0F;
        float green = ((color >> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        double bob = Math.sin((context.time() * 0.1D) % (Math.PI * 2.0D)) * BOB * fill;

        VertexConsumer out = context.buffers().getBuffer(TYPE);
        PoseStack pose = context.pose();
        pose.pushPose();
        try {
            pose.translate(CENTRE_X, CENTRE_Y + (float) bob, CENTRE_Z);
            pose.scale(fill, fill, fill);
            pose.translate(-CENTRE_X, -CENTRE_Y, -CENTRE_Z);
            PoseStack.Pose entry = pose.last();
            for (BakedQuad quad : quads(group, context.blockEntity().getBlockState())) {
                out.putBulkData(entry, quad, red, green, blue, 1.0F,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, false);
            }
        } finally {
            pose.popPose();
        }
    }

    private static List<BakedQuad> quads(BakedModel model, BlockState state) {
        List<BakedQuad> cached = QUADS.get(model);
        if (cached != null) return cached;
        List<BakedQuad> out = new ArrayList<>();
        RandomSource random = RandomSource.create(42L);
        out.addAll(model.getQuads(state, null, random, ModelData.EMPTY, TYPE));
        for (Direction direction : Direction.values()) {
            out.addAll(model.getQuads(state, direction, random, ModelData.EMPTY, TYPE));
        }
        List<BakedQuad> result = List.copyOf(out);
        QUADS.put(model, result);
        return result;
    }
}
