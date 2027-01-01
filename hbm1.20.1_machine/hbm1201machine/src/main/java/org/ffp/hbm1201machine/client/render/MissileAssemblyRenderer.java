package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.block.MissileAssemblyBlock;
import org.ffp.hbm1201machine.common.blockentity.MissileAssemblyBlockEntity;

/**
 * Old {@code RenderMissileAssembly}: the bench model from {@code missile_assembly.obj}. The old
 * renderer also drew the five installed parts as a stack on the bench; that preview needs the
 * per-part OBJ models, which are not ported yet.
 */
public final class MissileAssemblyRenderer
    implements BlockEntityRenderer<MissileAssemblyBlockEntity> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/missile/missile_assembly.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/missile/missile_assembly.png");
    private static final ResourceLocation STEEL = new ResourceLocation(
        "hbm1201resource", "textures/block/block_steel.png");

    private static PanelObj model;

    public MissileAssemblyRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static PanelObj model() {
        if (model == null) model = PanelObj.get(MODEL);
        return model;
    }

    @Override
    public void render(MissileAssemblyBlockEntity bench, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj obj = model();
        if (obj.isEmpty()) return;

        Direction facing = bench.getBlockState().getValue(MissileAssemblyBlock.FACING);
        // Old metadata 3/5/2/4 -> 0/90/180/270; SOUTH keeps the model's +Z front.
        float yaw = switch (facing) {
            case SOUTH -> 0.0F;
            case NORTH -> 180.0F;
            case EAST -> 90.0F;
            case WEST -> 270.0F;
            default -> 0.0F;
        };

        // RenderShape.INVISIBLE gives the dispatcher a packedLight of 0; sample the air cell
        // above the bench instead, otherwise the whole model is drawn black.
        int light = bench.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(bench.getLevel(), bench.getBlockPos().above());

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        obj.renderAllShaded(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
            light, packedOverlay);

        ItemStack warhead = stack(bench.visualWarhead());
        ItemStack fuselage = stack(bench.visualFuselage());
        ItemStack fins = stack(bench.visualStability());
        ItemStack thruster = stack(bench.visualThruster());
        boolean hasParts = !warhead.isEmpty() || !fuselage.isEmpty()
            || !fins.isEmpty() || !thruster.isEmpty();
        if (hasParts && bench.getLevel() != null) {
            // New body animation: the two top clamps close in while a stack is being worked on.
            float time = bench.getLevel().getGameTime() + partialTick;
            float phase = net.minecraft.util.Mth.sin(time * 0.15F) * 0.03F;
            pose.pushPose();
            pose.translate(-0.33D + phase, 1.04D, 0.18D);
            SimpleBoxRenderer.box(pose, buffers, STEEL, light, packedOverlay,
                0.30F, 0.30F, 0.30F, 0.06F);
            pose.popPose();
            pose.pushPose();
            pose.translate(0.33D - phase, 1.04D, 0.18D);
            SimpleBoxRenderer.box(pose, buffers, STEEL, light, packedOverlay,
                0.30F, 0.30F, 0.30F, 0.06F);
            pose.popPose();

            // A thin scan bar sweeps across the stack while the bench is working.
            double scan = net.minecraft.util.Mth.sin(time * 0.25F) * 0.30D;
            pose.pushPose();
            pose.translate(0.0D, 1.02D, scan);
            SimpleBoxRenderer.box(pose, buffers, STEEL, net.minecraft.client.renderer
                .LightTexture.FULL_BRIGHT, packedOverlay, 0.9F, 0.75F, 0.2F, 0.025F);
            pose.popPose();
        }
        if (!warhead.isEmpty() || !fuselage.isEmpty() || !thruster.isEmpty()) {
            float height = MissilePreviewRenderer.height(warhead, fuselage, thruster);
            pose.pushPose();
            pose.translate(0.0D, 1.5D, 0.0D);
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            pose.translate(-height / 2.0D, 0.0D, 0.0D);
            pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(-90.0F));
            MissilePreviewRenderer.renderStacks(warhead, fuselage, fins, thruster, pose,
                buffers, light, packedOverlay);
            pose.popPose();
        }
        pose.popPose();
    }

    private static ItemStack stack(String name) {
        if (name == null || name.isEmpty()) return ItemStack.EMPTY;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
            new ResourceLocation(name));
        return item == net.minecraft.world.item.Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
}
