package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.ffp.hbm1201machine.common.block.CompactLauncherBlock;
import org.ffp.hbm1201machine.common.block.LaunchPadBlock;
import org.ffp.hbm1201machine.common.block.LaunchPadLargeBlock;
import org.ffp.hbm1201machine.common.block.LaunchPadRustedBlock;
import org.ffp.hbm1201machine.common.block.LaunchTableBlock;

/**
 * Old inventory renderers for the launcher family: the silo pad, the 9x9 erector (Pad + Atlas
 * arm), the launch table (base + platform + tower) and the compact launcher. All models are
 * normalised to roughly one block so the shared {@code builtin/entity} display transforms fit.
 */
public final class LaunchPadItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static LaunchPadItemRenderer instance;

    private static final ResourceLocation SILO =
        model("launch_pad_silo.obj");
    private static final ResourceLocation SILO_TEXTURE = tex("launchpad/silo.png");
    private static final ResourceLocation SILO_RUSTED_TEXTURE =
        tex("launchpad/silo_rusted.png");
    private static final ResourceLocation ERECTOR =
        model("launch_pad_erector.obj");
    private static final ResourceLocation ERECTOR_PAD_TEXTURE = tex("launchpad/pad.png");
    private static final ResourceLocation ERECTOR_ATLAS_TEXTURE =
        tex("launchpad/erector_atlas.png");
    private static final ResourceLocation COMPACT =
        model("compact_launcher.obj");
    private static final ResourceLocation COMPACT_TEXTURE = tex("compact_launcher.png");
    private static final ResourceLocation TABLE_BASE =
        new ResourceLocation("hbm1201machine", "models/missile/launch_table_base.obj");
    private static final ResourceLocation TABLE_PAD =
        new ResourceLocation("hbm1201machine", "models/missile/launch_table_small_pad.obj");
    private static final ResourceLocation TABLE_SCAFFOLD_BASE =
        new ResourceLocation("hbm1201machine",
            "models/missile/launch_table_small_scaffold_base.obj");
    private static final ResourceLocation TABLE_SCAFFOLD_CONNECTOR =
        new ResourceLocation("hbm1201machine",
            "models/missile/launch_table_small_scaffold_connector.obj");
    private static final ResourceLocation TABLE_TEXTURE = tex("missile/launch_table.png");
    private static final ResourceLocation TABLE_PAD_TEXTURE =
        tex("missile/launch_table_small_pad.png");
    private static final ResourceLocation TABLE_SCAFFOLD_BASE_TEXTURE =
        tex("missile/launch_table_small_scaffold_base.png");
    private static final ResourceLocation TABLE_SCAFFOLD_CONNECTOR_TEXTURE =
        tex("missile/launch_table_small_scaffold_connector.png");

    private LaunchPadItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
            Minecraft.getInstance().getEntityModels());
    }

    public static LaunchPadItemRenderer instance() {
        if (instance == null) instance = new LaunchPadItemRenderer();
        return instance;
    }

    private static ResourceLocation model(String name) {
        return new ResourceLocation("hbm1201machine", "models/machines/" + name);
    }

    private static ResourceLocation tex(String path) {
        return new ResourceLocation("hbm1201machine", "textures/models/" + path);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof BlockItem item)) return;
        Block block = item.getBlock();
        pose.pushPose();
        if (block instanceof LaunchPadLargeBlock) {
            pose.scale(0.095F, 0.095F, 0.095F);
            pose.translate(0.0D, -0.6D, 0.0D);
            PanelObj obj = PanelObj.get(ERECTOR);
            draw(obj, "Pad", ERECTOR_PAD_TEXTURE, pose, buffers);
            draw(obj, "Atlas_Pad", ERECTOR_ATLAS_TEXTURE, pose, buffers);
            draw(obj, "Atlas_Pivot", ERECTOR_ATLAS_TEXTURE, pose, buffers);
            draw(obj, "Atlas_Erector", ERECTOR_ATLAS_TEXTURE, pose, buffers);
        } else if (block instanceof LaunchPadRustedBlock) {
            pose.scale(0.28F, 0.28F, 0.28F);
            pose.translate(0.0D, -0.35D, 0.0D);
            drawAll(PanelObj.get(SILO), SILO_RUSTED_TEXTURE, pose, buffers);
        } else if (block instanceof LaunchPadBlock) {
            pose.scale(0.28F, 0.28F, 0.28F);
            pose.translate(0.0D, -0.35D, 0.0D);
            drawAll(PanelObj.get(SILO), SILO_TEXTURE, pose, buffers);
        } else if (block instanceof CompactLauncherBlock) {
            pose.scale(0.28F, 0.28F, 0.28F);
            pose.translate(0.0D, -0.4D, 0.0D);
            drawAll(PanelObj.get(COMPACT), COMPACT_TEXTURE, pose, buffers);
        } else if (block instanceof LaunchTableBlock) {
            pose.scale(0.095F, 0.095F, 0.095F);
            pose.translate(0.0D, -0.55D, 0.0D);
            drawAll(PanelObj.get(TABLE_BASE), TABLE_TEXTURE, pose, buffers);
            drawAll(PanelObj.get(TABLE_PAD), TABLE_PAD_TEXTURE, pose, buffers);
            for (int i = 0; i < 4; i++) {
                drawAll(PanelObj.get(i == 3 ? TABLE_SCAFFOLD_CONNECTOR : TABLE_SCAFFOLD_BASE),
                    i == 3 ? TABLE_SCAFFOLD_CONNECTOR_TEXTURE : TABLE_SCAFFOLD_BASE_TEXTURE,
                    pose, buffers);
                pose.translate(0.0D, 1.0D, 0.0D);
            }
        }
        pose.popPose();
    }

    private static void draw(PanelObj obj, String group, ResourceLocation texture,
                             PoseStack pose, MultiBufferSource buffers) {
        if (obj.isEmpty()) return;
        obj.renderShaded(group, pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(texture)),
            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F);
    }

    private static void drawAll(PanelObj obj, ResourceLocation texture, PoseStack pose,
                                MultiBufferSource buffers) {
        if (obj.isEmpty()) return;
        obj.renderAllShaded(pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(texture)),
            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
