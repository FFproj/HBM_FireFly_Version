package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.block.LaunchTableBlock;
import org.ffp.hbm1201machine.common.blockentity.LaunchTableBlockEntity;
import org.ffp.hbm1201machine.common.item.ItemCustomMissile;
import org.ffp.hbm1201machine.common.item.ItemMissilePart;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.PartSize;

/**
 * Old {@code RenderLaunchTable}: the 9x9 base frame, the 5x5/7x7 pad and the scaffold tower.
 *
 * <p>The old renderer picked the pad and tower from the GUI's {@code padSize} (default SIZE_10).
 * This port derives it from the loaded missile's fuselage: size 20 uses the large pad, size 10
 * uses the small tower, size 15/20 use the large tower. The loaded missile itself is not drawn
 * yet; that needs the per-part OBJ models (same dependency as the assembly preview).</p>
 */
public final class LaunchTableRenderer
    implements BlockEntityRenderer<LaunchTableBlockEntity> {

    private static final ResourceLocation BASE_MODEL = model("launch_table_base");
    private static final ResourceLocation SMALL_PAD_MODEL = model("launch_table_small_pad");
    private static final ResourceLocation LARGE_PAD_MODEL = model("launch_table_large_pad");
    private static final ResourceLocation SMALL_SCAFFOLD_BASE_MODEL =
        model("launch_table_small_scaffold_base");
    private static final ResourceLocation SMALL_SCAFFOLD_CONNECTOR_MODEL =
        model("launch_table_small_scaffold_connector");
    private static final ResourceLocation SMALL_SCAFFOLD_EMPTY_MODEL =
        model("launch_table_small_scaffold_empty");
    private static final ResourceLocation LARGE_SCAFFOLD_BASE_MODEL =
        model("launch_table_large_scaffold_base");
    private static final ResourceLocation LARGE_SCAFFOLD_CONNECTOR_MODEL =
        model("launch_table_large_scaffold_connector");
    private static final ResourceLocation LARGE_SCAFFOLD_EMPTY_MODEL =
        model("launch_table_large_scaffold_empty");

    private static final ResourceLocation BASE_TEXTURE = tex("launch_table");
    private static final ResourceLocation SMALL_PAD_TEXTURE = tex("launch_table_small_pad");
    private static final ResourceLocation LARGE_PAD_TEXTURE = tex("launch_table_large_pad");
    private static final ResourceLocation SMALL_SCAFFOLD_BASE_TEXTURE =
        tex("launch_table_small_scaffold_base");
    private static final ResourceLocation SMALL_SCAFFOLD_CONNECTOR_TEXTURE =
        tex("launch_table_small_scaffold_connector");
    private static final ResourceLocation LARGE_SCAFFOLD_BASE_TEXTURE =
        tex("launch_table_large_scaffold_base");
    private static final ResourceLocation LARGE_SCAFFOLD_CONNECTOR_TEXTURE =
        tex("launch_table_large_scaffold_connector");
    /** Plain steel for the underside filler; the base sheet's corners carry debug text/QR. */
    private static final ResourceLocation UNDERSIDE_TEXTURE = new ResourceLocation(
        "hbm1201resource", "textures/block/block_steel.png");
    private static final ResourceLocation STEEL = UNDERSIDE_TEXTURE;

    /** Old {@code TileEntityLaunchTable.height} default. */
    private static final int DEFAULT_HEIGHT = 10;

    public LaunchTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation model(String name) {
        return new ResourceLocation("hbm1201machine", "models/missile/" + name + ".obj");
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("hbm1201machine", "textures/models/missile/" + name + ".png");
    }

    @Override
    public void render(LaunchTableBlockEntity table, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj base = PanelObj.get(BASE_MODEL);
        if (base.isEmpty()) return;

        // The tree is built from invisible full-cube blocks; the dispatcher's packedLight for an
        // INVISIBLE block is 0, which renders the whole model black. Sample the air cell above
        // the master instead (same fix as MissileAssemblyRenderer).
        int light = table.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(table.getLevel(), table.getBlockPos().above());
        Direction facing = table.getBlockState().getValue(LaunchTableBlock.FACING);
        // The tower sits on the model's +Z side; keep it behind the table's facing.
        float yaw = switch (facing) {
            case NORTH -> 0.0F;
            case SOUTH -> 180.0F;
            case EAST -> 270.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };

        ItemMissilePart fuselage = loadedFuselage(table);
        PartSize padSize = fuselage == null ? PartSize.SIZE_10 : padSizeOf(fuselage);
        boolean largePad = padSize == PartSize.SIZE_20;
        boolean smallScaffold = padSize == PartSize.SIZE_10;

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));

        draw(base, BASE_TEXTURE, pose, buffers, light, packedOverlay);
        drawUnderside(pose, buffers, light, packedOverlay);
        draw(PanelObj.get(largePad ? LARGE_PAD_MODEL : SMALL_PAD_MODEL),
            largePad ? LARGE_PAD_TEXTURE : SMALL_PAD_TEXTURE,
            pose, buffers, light, packedOverlay);

        PanelObj baseSegment = PanelObj.get(smallScaffold
            ? SMALL_SCAFFOLD_BASE_MODEL : LARGE_SCAFFOLD_BASE_MODEL);
        PanelObj emptySegment = PanelObj.get(smallScaffold
            ? SMALL_SCAFFOLD_EMPTY_MODEL : LARGE_SCAFFOLD_EMPTY_MODEL);
        PanelObj connector = PanelObj.get(smallScaffold
            ? SMALL_SCAFFOLD_CONNECTOR_MODEL : LARGE_SCAFFOLD_CONNECTOR_MODEL);
        ResourceLocation baseTexture = smallScaffold
            ? SMALL_SCAFFOLD_BASE_TEXTURE : LARGE_SCAFFOLD_BASE_TEXTURE;
        ResourceLocation connectorTexture = smallScaffold
            ? SMALL_SCAFFOLD_CONNECTOR_TEXTURE : LARGE_SCAFFOLD_CONNECTOR_TEXTURE;

        int height = DEFAULT_HEIGHT;
        int loaded = (int) (height * 0.75D);
        boolean connected = fuselage != null && padSizeOf(fuselage) == padSize;

        pose.pushPose();
        // The small tower is one block closer to the centre (old renderer's -1 before +3.5).
        pose.translate(0.0D, 1.0D, smallScaffold ? 2.5D : 3.5D);
        for (int i = 0; i <= height; i++) {
            if (i < loaded) {
                draw(baseSegment, baseTexture, pose, buffers, light, packedOverlay);
            } else if (i > loaded) {
                draw(emptySegment, baseTexture, pose, buffers, light, packedOverlay);
            } else if (connected) {
                draw(connector, connectorTexture, pose, buffers, light, packedOverlay);
            } else {
                draw(baseSegment, baseTexture, pose, buffers, light, packedOverlay);
            }
            pose.translate(0.0D, 1.0D, 0.0D);
        }
        pose.popPose();

        // New body animation: a red beacon at the tower top blinks while a missile is loaded.
        if (!table.visualFuselage().isEmpty() && table.getLevel() != null) {
            float time = table.getLevel().getGameTime() + partialTick;
            boolean blink = time % 20.0F < 10.0F;
            pose.pushPose();
            pose.translate(0.0D, 12.15D, smallScaffold ? 2.5D : 3.5D);
            SimpleBoxRenderer.box(pose, buffers, STEEL,
                blink ? LightTexture.FULL_BRIGHT : light, packedOverlay,
                blink ? 1.0F : 0.15F, blink ? 0.05F : 0.0F, blink ? 0.05F : 0.0F, 0.11F);
            pose.popPose();
        }

        // Old RenderLaunchTable: the loaded missile stands on the pad at y+2.0625.
        ItemStack vWarhead = stack(table.visualWarhead());
        ItemStack vFuselage = stack(table.visualFuselage());
        ItemStack vFins = stack(table.visualStability());
        ItemStack vThruster = stack(table.visualThruster());
        if (MissilePreviewRenderer.height(vWarhead, vFuselage, vThruster) > 0.0F) {
            pose.pushPose();
            pose.translate(0.0D, 2.0625D, 0.0D);
            MissilePreviewRenderer.renderStacks(vWarhead, vFuselage, vFins, vThruster, pose,
                buffers, light, packedOverlay);
            pose.popPose();
        } else {
            // Pre-built missiles are a single item, not visual parts; draw their OBJ hull.
            ItemStack prebuilt = table.renderMissile();
            if (MissilePreviewRenderer.height(prebuilt) > 0.0F) {
                pose.pushPose();
                pose.translate(0.0D, 2.0625D, 0.0D);
                MissilePreviewRenderer.render(prebuilt, pose, buffers, light, packedOverlay);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    /**
     * The old base OBJ has holes in its underside (the central arm row has no bottom faces);
     * with the platform cubes hidden that let players see through the deck from below. This
     * plane sits 0.002 below the model so it fills the holes without z-fighting the real faces.
     */
    private static void drawUnderside(PoseStack pose, MultiBufferSource buffers, int light,
                                      int overlay) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(UNDERSIDE_TEXTURE));
        Matrix4f m = pose.last().pose();
        float y = -0.002F;
        float c = 0.6F;
        quad(vc, m, -4.5F, y, -4.5F, 0.0F, 0.0F, c, overlay, light);
        quad(vc, m, 4.5F, y, -4.5F, 1.0F, 0.0F, c, overlay, light);
        quad(vc, m, 4.5F, y, 4.5F, 1.0F, 1.0F, c, overlay, light);
        quad(vc, m, -4.5F, y, 4.5F, 0.0F, 1.0F, c, overlay, light);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float x, float y, float z,
                             float u, float v, float shade, int overlay, int light) {
        vc.vertex(m, x, y, z).color(shade, shade, shade, 1.0F).uv(u, v)
            .overlayCoords(overlay).uv2(light).normal(0.0F, -1.0F, 0.0F).endVertex();
    }

    private static void draw(PanelObj obj, ResourceLocation texture, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        if (obj.isEmpty()) return;
        obj.renderAllShaded(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)),
            light, overlay);
    }

    private static ItemStack stack(String name) {
        if (name == null || name.isEmpty()) return ItemStack.EMPTY;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
            new ResourceLocation(name));
        return item == net.minecraft.world.item.Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static ItemMissilePart loadedFuselage(LaunchTableBlockEntity table) {
        ItemStack stack = table.inventory().getStackInSlot(0);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemCustomMissile)) return null;
        return ItemCustomMissile.part(stack, ItemCustomMissile.FUSELAGE);
    }

    private static PartSize padSizeOf(ItemMissilePart fuselage) {
        return fuselage.top == PartSize.SIZE_10 || fuselage.top == PartSize.SIZE_15
            || fuselage.top == PartSize.SIZE_20 ? fuselage.top : PartSize.SIZE_10;
    }
}
