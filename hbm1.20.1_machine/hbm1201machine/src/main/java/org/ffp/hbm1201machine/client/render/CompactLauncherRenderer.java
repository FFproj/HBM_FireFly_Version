package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.blockentity.CompactLauncherBlockEntity;

/**
 * Old {@code RenderCompactLauncher}: the static 3x3 pad/rails OBJ plus the loaded missile at
 * y+1.0625. The OBJ has no mtllib/usemtl, so it is drawn through {@link PanelObj} instead of the
 * baked OBJ loader.
 */
public final class CompactLauncherRenderer
    implements BlockEntityRenderer<CompactLauncherBlockEntity> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/machines/compact_launcher.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/compact_launcher.png");

    public CompactLauncherRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CompactLauncherBlockEntity launcher, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;

        int light = launcher.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(launcher.getLevel(),
                launcher.getBlockPos().above());
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        model.renderAllShaded(pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, packedOverlay);
        pose.popPose();

        // Old RenderCompactLauncher drew the multipart missile on the deck top.
        ItemStack warhead = stack(launcher.visualWarhead());
        ItemStack fuselage = stack(launcher.visualFuselage());
        ItemStack fins = stack(launcher.visualStability());
        ItemStack thruster = stack(launcher.visualThruster());
        if (MissilePreviewRenderer.height(warhead, fuselage, thruster) > 0.0F) {
            pose.pushPose();
            // Old renderer kept the x+0.5/z+0.5 matrix when drawing the missile on the deck.
            pose.translate(0.5D, 1.0625D, 0.5D);
            MissilePreviewRenderer.renderStacks(warhead, fuselage, fins, thruster, pose,
                buffers, light, packedOverlay);
            pose.popPose();
        } else {
            ItemStack prebuilt = launcher.inventory().getStackInSlot(0);
            if (MissilePreviewRenderer.height(prebuilt) > 0.0F) {
                pose.pushPose();
                pose.translate(0.5D, 1.0625D, 0.5D);
                MissilePreviewRenderer.render(prebuilt, pose, buffers, light, packedOverlay);
                pose.popPose();
            }
        }
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    /** Resource-reload check: the OBJ has no mtllib, so the gate would not notice a bad copy. */
    public static void validate() {
        try {
            if (PanelObj.get(MODEL).isEmpty()) {
                org.slf4j.LoggerFactory.getLogger("hbm1201machine/compact")
                    .warn("[compact-launcher] missing OBJ {}", MODEL);
            }
            if (net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResource(TEXTURE).isEmpty()) {
                org.slf4j.LoggerFactory.getLogger("hbm1201machine/compact")
                    .warn("[compact-launcher] missing texture {}", TEXTURE);
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("hbm1201machine/compact")
                .warn("[compact-launcher] validation failed: {}", e.toString());
        }
    }

    private static ItemStack stack(String name) {
        if (name == null || name.isEmpty()) return ItemStack.EMPTY;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
            new ResourceLocation(name));
        return item == net.minecraft.world.item.Items.AIR ? ItemStack.EMPTY
            : new ItemStack(item);
    }
}
