package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.ffp.hbm1201machine.common.rbmk.RbmkAutoControlBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkAutoloaderBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkControlBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkDisplayBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkGaugeBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkGraphBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkIndicatorBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkKeypadBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkLeverBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkNumitronBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkRodBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkTerminalBlock;
import org.joml.Matrix4f;

/**
 * Old HBM inventory renderers for the RBMK family: columns are shown as a 3-high stack with
 * their cap and sleeve (the old GUI showed about three of its four segments), mini panels as
 * the 3/4 housing with their dials/buttons, and the two consoles as their full models. Items
 * opt in through {@code RbmkBlockItem} + a {@code builtin/entity} item model.
 */
public final class RbmkItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static RbmkItemRenderer instance;

    public static RbmkItemRenderer instance() {
        if (instance == null) instance = new RbmkItemRenderer();
        return instance;
    }

    private RbmkItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
            Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof BlockItem item)) return;
        Block block = item.getBlock();
        // GUI slots are redrawn every frame. The full old icons are several hundred quads each
        // (the console alone is 5,148), so a screen full of RBMK items can spend tens of
        // milliseconds per frame. Keep the detailed model for the hand/ground and draw a
        // recognisable low-poly icon in GUI/hotbar slots.
        boolean fast = context == ItemDisplayContext.GUI;

        if (block instanceof RbmkRodBlock rod) {
            renderColumn(pose, buffers, light, overlay,
                RbmkColumnModels.fuelPrefix(rod.moderated(), rod.reaSim()), false, null, fast);
            return;
        }
        if (block instanceof RbmkControlBlock || block instanceof RbmkAutoControlBlock) {
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
            renderColumn(pose, buffers, light, overlay, path, true,
                block instanceof RbmkAutoControlBlock ? "rbmk_control_auto" : "rbmk_control",
                fast);
            return;
        }
        if (block instanceof RbmkConsoleBlock) {
            renderConsole(pose, buffers, light, overlay, fast);
            return;
        }
        if (block instanceof RbmkCraneConsoleBlock) {
            renderCraneConsole(pose, buffers, light, overlay, fast);
            return;
        }
        if (block instanceof RbmkAutoloaderBlock) {
            renderAutoloader(pose, buffers, light, overlay, fast);
            return;
        }
        if (block instanceof RbmkGaugeBlock) {
            renderMiniPanel(pose, buffers, light, overlay, PanelKind.GAUGE, fast);
            return;
        }
        if (block instanceof RbmkIndicatorBlock) {
            renderMiniPanel(pose, buffers, light, overlay, PanelKind.INDICATOR, fast);
            return;
        }
        if (block instanceof RbmkNumitronBlock) {
            renderMiniPanel(pose, buffers, light, overlay, PanelKind.NUMITRON, fast);
            return;
        }
        if (block instanceof RbmkGraphBlock) {
            renderMiniPanel(pose, buffers, light, overlay, PanelKind.GRAPH, fast);
            return;
        }
        if (block instanceof RbmkKeypadBlock) {
            renderMiniPanel(pose, buffers, light, overlay, PanelKind.KEYPAD, fast);
            return;
        }
        if (block instanceof RbmkLeverBlock) {
            renderMiniPanel(pose, buffers, light, overlay, PanelKind.LEVER, fast);
            return;
        }
        if (block instanceof RbmkTerminalBlock) {
            renderMiniPanel(pose, buffers, light, overlay, PanelKind.TERMINAL, fast);
            return;
        }
        if (block instanceof RbmkDisplayBlock) {
            renderMiniPanel(pose, buffers, light, overlay, PanelKind.DISPLAY, fast);
            return;
        }
        if (block instanceof RbmkColumnBlock) {
            // Remaining passive columns (blank/moderator/reflector/absorber/cooler/outgasser/
            // storage/boiler/heater): the old four-cube inventory icon, plus corner pipes for
            // the piped bases.
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
            boolean pipes = path.equals("rbmk_boiler") || path.equals("rbmk_heater");
            renderPassiveColumn(pose, buffers, light, overlay, path, pipes, fast);
        }
    }

    // --- columns -------------------------------------------------------------------------------

    /**
     * Old inventory draws a tall stack, but the old GUI viewport only ever showed about three
     * segments (its four-segment stack overflowed the icon cube). The icon is therefore built
     * as three segments, centred on the item origin.
     */
    private static final int ICON_SEGMENTS = 3;

    private static void renderColumn(PoseStack pose, MultiBufferSource buffers, int light,
                                     int overlay, String prefix, boolean control,
                                     String lidTexture, boolean fast) {
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.scale(0.30F, 0.30F, 0.30F);
        pose.translate(0.0D, -ICON_SEGMENTS / 2.0D, 0.0D);

        RenderType side = RbmkColumnModels.type(RbmkColumnModels.texture(prefix + "_side"));
        RenderType top = RbmkColumnModels.type(RbmkColumnModels.texture(prefix + "_top"));
        // One texture (side | top side-by-side) keeps the GUI icon at a single draw call.
        VertexConsumer fastCube = fast
            ? buffers.getBuffer(RbmkColumnModels.type(
                RbmkColumnModels.texture(prefix + "_fast")))
            : null;
        for (int i = 0; i < ICON_SEGMENTS; i++) {
            pose.pushPose();
            pose.translate(0.0D, i, 0.0D);
            if (fast) {
                columnCubeFast(pose, fastCube, light, overlay);
                if (i == ICON_SEGMENTS - 1) {
                    cubeTopBottomFast(pose, fastCube, light, overlay);
                }
            } else {
                columnCube(pose, buffers.getBuffer(side), light, overlay);
                if (control) {
                    // Old control inventory cubes are closed, so the head inside only shows
                    // its cap.
                    cubeTopBottom(pose, buffers.getBuffer(top), light, overlay);
                } else {
                    RbmkColumnModels.ELEMENT.render("Cap", pose, buffers.getBuffer(top),
                        light, overlay);
                    RbmkColumnModels.ELEMENT.render("Inner", pose,
                        buffers.getBuffer(RbmkColumnModels.type(
                            RbmkColumnModels.texture(prefix + "_inner"))), light, overlay);
                    // Old inventory tints the rod bundle with 0x304825.
                    RbmkColumnModels.ELEMENT_RODS.render("Rods", pose,
                        buffers.getBuffer(RbmkColumnModels.type(
                            RbmkColumnModels.texture(prefix + "_fuel"))),
                        light, overlay, 0x30 / 255.0F, 0x48 / 255.0F, 0x25 / 255.0F);
                }
            }
            pose.popPose();
        }
        if (control && !fast) {
            // Old inventory: pipes sit on the top surface, the Lid starts at the last cube's
            // base, so only the head's 0.25 cap protrudes above the stack.
            pose.pushPose();
            pose.translate(0.0D, ICON_SEGMENTS, 0.0D);
            pipeLayer(pose, buffers, prefix, light, overlay);
            pose.popPose();
            pose.translate(0.0D, ICON_SEGMENTS - 1, 0.0D);
            RbmkColumnModels.ROD_HEAD.render("Lid", pose,
                buffers.getBuffer(RbmkColumnModels.type(
                    RbmkColumnModels.texture(lidTexture == null ? "rbmk_control"
                        : lidTexture))), light, overlay);
        }
        pose.popPose();
    }

    /**
     * Old passive inventory: four full cubes (side texture on the sides, top texture above and
     * below). Boilers/heaters add the four corner pipes on top.
     */
    private static void renderPassiveColumn(PoseStack pose, MultiBufferSource buffers,
                                            int light, int overlay, String path,
                                            boolean pipes, boolean fast) {
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.scale(0.30F, 0.30F, 0.30F);
        pose.translate(0.0D, -2.0D, 0.0D);
        RenderType side = RbmkColumnModels.type(RbmkColumnModels.texture(path + "_side"));
        RenderType top = RbmkColumnModels.type(RbmkColumnModels.texture(path + "_top"));
        VertexConsumer fastCube = fast
            ? buffers.getBuffer(RbmkColumnModels.type(
                RbmkColumnModels.texture(path + "_fast")))
            : null;
        int segments = fast ? 2 : 4;
        for (int i = 0; i < segments; i++) {
            pose.pushPose();
            pose.translate(0.0D, i, 0.0D);
            if (fast) {
                columnCubeFast(pose, fastCube, light, overlay);
                cubeTopBottomFast(pose, fastCube, light, overlay);
            } else {
                columnCube(pose, buffers.getBuffer(side), light, overlay);
                cubeTopBottom(pose, buffers.getBuffer(top), light, overlay);
            }
            pose.popPose();
        }
        if (pipes && !fast) {
            pose.translate(0.0D, 4.0D, 0.0D);
            pipeLayer(pose, buffers, path, light, overlay);
        }
        pose.popPose();
    }

    private static void cubeTopBottom(PoseStack pose, VertexConsumer vc, int light,
                                      int overlay) {
        Matrix4f m = pose.last().pose();
        face(vc, m, -0.5F, 1.0F, -0.5F, 0.5F, 1.0F, -0.5F, 0.5F, 1.0F, 0.5F, -0.5F, 1.0F, 0.5F,
            0.0F, 1.0F, 0.0F, light, overlay);
        face(vc, m, -0.5F, 0.0F, 0.5F, 0.5F, 0.0F, 0.5F, 0.5F, 0.0F, -0.5F, -0.5F, 0.0F, -0.5F,
            0.0F, -1.0F, 0.0F, light, overlay);
    }

    /** Four 6x2x6 corner pipes around the column centre (item space is centred). */
    private static void pipeLayer(PoseStack pose, MultiBufferSource buffers, String prefix,
                                  int light, int overlay) {
        VertexConsumer side = buffers.getBuffer(RbmkColumnModels.type(
            RbmkColumnModels.texture(prefix + "_pipe_side")));
        VertexConsumer top = buffers.getBuffer(RbmkColumnModels.type(
            RbmkColumnModels.texture(prefix + "_pipe_top")));
        Matrix4f m = pose.last().pose();
        float[] offsets = {-7.0F / 16.0F, 1.0F / 16.0F};
        for (float x0 : offsets) {
            for (float z0 : offsets) {
                float x1 = x0 + 6.0F / 16.0F;
                float z1 = z0 + 6.0F / 16.0F;
                float y1 = 2.0F / 16.0F;
                face(side, m, x0, 0.0F, z0, x1, 0.0F, z0, x1, y1, z0, x0, y1, z0,
                    0.0F, 0.0F, -1.0F, light, overlay);
                face(side, m, x1, 0.0F, z1, x0, 0.0F, z1, x0, y1, z1, x1, y1, z1,
                    0.0F, 0.0F, 1.0F, light, overlay);
                face(side, m, x0, 0.0F, z1, x0, 0.0F, z0, x0, y1, z0, x0, y1, z1,
                    -1.0F, 0.0F, 0.0F, light, overlay);
                face(side, m, x1, 0.0F, z0, x1, 0.0F, z1, x1, y1, z1, x1, y1, z0,
                    1.0F, 0.0F, 0.0F, light, overlay);
                face(top, m, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1,
                    0.0F, 1.0F, 0.0F, light, overlay);
                face(top, m, x0, 0.0F, z1, x1, 0.0F, z1, x1, 0.0F, z0, x0, 0.0F, z0,
                    0.0F, -1.0F, 0.0F, light, overlay);
            }
        }
    }

    /** Four side faces sampling the left half of the combined side|top fast texture. */
    private static void columnCubeFast(PoseStack pose, VertexConsumer vc, int light,
                                       int overlay) {
        Matrix4f m = pose.last().pose();
        faceUV(vc, m, -0.5F, 0.0F, 0.5F, 0.5F, 0.0F, 0.5F, 0.5F, 1.0F, 0.5F, -0.5F, 1.0F, 0.5F,
            0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.5F, 1.0F, light, overlay);
        faceUV(vc, m, 0.5F, 0.0F, -0.5F, -0.5F, 0.0F, -0.5F, -0.5F, 1.0F, -0.5F, 0.5F, 1.0F, -0.5F,
            0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.5F, 1.0F, light, overlay);
        faceUV(vc, m, -0.5F, 0.0F, -0.5F, -0.5F, 0.0F, 0.5F, -0.5F, 1.0F, 0.5F, -0.5F, 1.0F, -0.5F,
            -1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.5F, 1.0F, light, overlay);
        faceUV(vc, m, 0.5F, 0.0F, 0.5F, 0.5F, 0.0F, -0.5F, 0.5F, 1.0F, -0.5F, 0.5F, 1.0F, 0.5F,
            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.5F, 1.0F, light, overlay);
    }

    /** Top/bottom faces sampling the right half of the combined fast texture. */
    private static void cubeTopBottomFast(PoseStack pose, VertexConsumer vc, int light,
                                          int overlay) {
        Matrix4f m = pose.last().pose();
        faceUV(vc, m, -0.5F, 1.0F, -0.5F, 0.5F, 1.0F, -0.5F, 0.5F, 1.0F, 0.5F, -0.5F, 1.0F, 0.5F,
            0.0F, 1.0F, 0.0F, 0.5F, 0.0F, 1.0F, 1.0F, light, overlay);
        faceUV(vc, m, -0.5F, 0.0F, 0.5F, 0.5F, 0.0F, 0.5F, 0.5F, 0.0F, -0.5F, -0.5F, 0.0F, -0.5F,
            0.0F, -1.0F, 0.0F, 0.5F, 0.0F, 1.0F, 1.0F, light, overlay);
    }

    private static void columnCube(PoseStack pose, VertexConsumer vc, int light, int overlay) {
        Matrix4f m = pose.last().pose();
        // Four side faces only; the Cap group supplies the top and bottom grates.
        face(vc, m, -0.5F, 0.0F, 0.5F, 0.5F, 0.0F, 0.5F, 0.5F, 1.0F, 0.5F, -0.5F, 1.0F, 0.5F,
            0.0F, 0.0F, 1.0F, light, overlay);
        face(vc, m, 0.5F, 0.0F, -0.5F, -0.5F, 0.0F, -0.5F, -0.5F, 1.0F, -0.5F, 0.5F, 1.0F, -0.5F,
            0.0F, 0.0F, -1.0F, light, overlay);
        face(vc, m, -0.5F, 0.0F, -0.5F, -0.5F, 0.0F, 0.5F, -0.5F, 1.0F, 0.5F, -0.5F, 1.0F, -0.5F,
            -1.0F, 0.0F, 0.0F, light, overlay);
        face(vc, m, 0.5F, 0.0F, 0.5F, 0.5F, 0.0F, -0.5F, 0.5F, 1.0F, -0.5F, 0.5F, 1.0F, 0.5F,
            1.0F, 0.0F, 0.0F, light, overlay);
    }

    // --- mini panels ---------------------------------------------------------------------------

    private enum PanelKind { GAUGE, INDICATOR, NUMITRON, GRAPH, KEYPAD, LEVER, TERMINAL, DISPLAY }

    /** Old mini-panel housing sheet (block texture, not a GUI texture). */
    private static final String HOUSING_TEXTURE = "rbmk_display";

    /** Old inventory: 3/4 housing plus the static instrument parts on the exposed face. */
    private static void renderMiniPanel(PoseStack pose, MultiBufferSource buffers, int light,
                                        int overlay, PanelKind kind, boolean fast) {
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);

        // 3/4 housing, gap on +X.
        VertexConsumer housing = buffers.getBuffer(RbmkColumnModels.type(
            RbmkColumnModels.texture(HOUSING_TEXTURE)));
        texturedBox(pose, housing, light, overlay,
            -0.5F, 0.0F, -0.5F, 0.25F, 1.0F, 0.5F);
        if (fast) {
            pose.popPose();
            return;
        }

        float depth = 0.25F;
        switch (kind) {
            case GAUGE -> {
                for (int i = 0; i < 4; i++) {
                    pose.pushPose();
                    pose.translate(depth, (i / 2) * -0.5D + 0.25D,
                        (i % 2) * -0.5D + 0.25D);
                    RbmkPanelModels.GAUGE.render("Gauge", pose,
                        buffers.getBuffer(RbmkPanelModels.GAUGE_TYPE), light, overlay);
                    pose.popPose();
                }
            }
            case INDICATOR -> {
                for (int i = 0; i < 6; i++) {
                    pose.pushPose();
                    pose.translate(depth, (i / 2) * -0.3125D + 0.3125D,
                        (i % 2) * 0.5D - 0.25D);
                    RbmkPanelModels.INDICATOR.render("Base", pose,
                        buffers.getBuffer(RbmkPanelModels.INDICATOR_TYPE), light, overlay);
                    pose.popPose();
                }
            }
            case NUMITRON -> {
                for (int i = 0; i < 2; i++) {
                    pose.pushPose();
                    pose.translate(depth, i * -0.5D + 0.25D, 0.0D);
                    RbmkPanelModels.NUMITRON.render("Plane", pose,
                        buffers.getBuffer(RbmkPanelModels.NUMITRON_TYPE), light, overlay);
                    pose.popPose();
                }
            }
            case GRAPH -> {
                // Old inventory drew only the housing for the graph panel.
            }
            case KEYPAD -> {
                for (int i = 0; i < 4; i++) {
                    pose.pushPose();
                    pose.translate(depth, (i / 2) * -0.5D + 0.25D,
                        (i % 2) * -0.5D + 0.25D);
                    RbmkPanelModels.KEYPAD.render("Socket", pose,
                        buffers.getBuffer(RbmkPanelModels.KEYPAD_TYPE), light, overlay);
                    RbmkPanelModels.KEYPAD.render("Button", pose,
                        buffers.getBuffer(RbmkPanelModels.KEYPAD_TYPE), light, overlay,
                        1.0F, 1.0F, 1.0F);
                    pose.popPose();
                }
            }
            case LEVER -> {
                for (int i = 0; i < 2; i++) {
                    pose.pushPose();
                    pose.translate(depth, 0.0D, i * -0.5D + 0.25D);
                    RbmkPanelModels.LEVER.render("Base", pose,
                        buffers.getBuffer(RbmkPanelModels.LEVER_TYPE), light, overlay);
                    RbmkPanelModels.LEVER.render("Lever", pose,
                        buffers.getBuffer(RbmkPanelModels.LEVER_TYPE), light, overlay);
                    pose.popPose();
                }
            }
            case TERMINAL, DISPLAY -> {
                // Dark screen plate on the exposed face.
                VertexConsumer screen = buffers.getBuffer(RbmkColumnRenderer.PANEL_TYPE);
                face(screen, pose.last().pose(), depth, 0.08F, 0.44F,
                    depth, 0.08F, -0.44F, depth, 0.92F, -0.44F, depth, 0.92F, 0.44F,
                    1.0F, 0.0F, 0.0F, LightTexture.FULL_BRIGHT, overlay);
            }
        }
        pose.popPose();
    }

    // --- consoles ------------------------------------------------------------------------------

    private static void renderConsole(PoseStack pose, MultiBufferSource buffers, int light,
                                      int overlay, boolean fast) {
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.scale(0.22F, 0.22F, 0.22F);
        pose.translate(0.0D, -2.0D, 0.0D);
        if (fast) {
            // 5,148-face OBJ icon replaced by its block silhouette for GUI slots.
            texturedBox(pose, buffers.getBuffer(RbmkColumnModels.type(
                    RbmkColumnModels.blockTexture("rbmk_console"))),
                light, overlay, -1.0F, 0.0F, -2.5F, 1.0F, 4.0F, 2.5F);
        } else {
            RbmkColumnModels.CONSOLE.renderAll(pose,
                buffers.getBuffer(RbmkColumnModels.type(RbmkColumnModels.CONSOLE_TEX)),
                light, overlay);
        }
        pose.popPose();
    }

    private static void renderCraneConsole(PoseStack pose, MultiBufferSource buffers,
                                           int light, int overlay, boolean fast) {
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.scale(0.35F, 0.35F, 0.35F);
        pose.translate(0.0D, -0.75D, 0.0D);
        if (fast) {
            texturedBox(pose, buffers.getBuffer(RbmkColumnModels.type(
                    RbmkColumnModels.blockTexture("rbmk_crane_console"))),
                light, overlay, -1.0F, 0.0F, -1.5F, 1.0F, 2.0F, 1.5F);
        } else {
            RenderType type = RbmkColumnModels.type(RbmkColumnModels.CRANE_CONSOLE_TEX);
            for (String group : new String[] {"Console_Coonsole", "Joystick", "Meter1",
                "Meter2"}) {
                RbmkColumnModels.CRANE_CONSOLE.render(group, pose, buffers.getBuffer(type),
                    light, overlay);
            }
        }
        pose.popPose();
    }

    /** Old autoloader inventory icon: the nine-block rack with the piston at rest. */
    private static void renderAutoloader(PoseStack pose, MultiBufferSource buffers,
                                         int light, int overlay, boolean fast) {
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.scale(0.14F, 0.14F, 0.14F);
        pose.translate(0.0D, -4.5D, 0.0D);
        if (fast) {
            texturedBox(pose, buffers.getBuffer(RbmkColumnModels.type(
                    RbmkColumnModels.blockTexture("rbmk_autoloader"))),
                light, overlay, -0.5F, 0.0F, -0.5F, 0.5F, 9.0F, 0.5F);
        } else {
            VertexConsumer vc = buffers.getBuffer(
                RbmkColumnModels.type(RbmkColumnModels.AUTOLOADER_TEX));
            RbmkColumnModels.AUTOLOADER.render("Base", pose, vc, light, overlay);
            pose.pushPose();
            pose.translate(0.0D, 4.0D, 0.0D);
            RbmkColumnModels.AUTOLOADER.render("Piston", pose, vc, light, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    // --- helpers -------------------------------------------------------------------------------

    private static void texturedBox(PoseStack pose, VertexConsumer vc, int light, int overlay,
                                    float x0, float y0, float z0, float x1, float y1, float z1) {
        Matrix4f m = pose.last().pose();
        face(vc, m, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1,
            0.0F, 1.0F, 0.0F, light, overlay);
        face(vc, m, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0,
            0.0F, -1.0F, 0.0F, light, overlay);
        face(vc, m, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0,
            0.0F, 0.0F, -1.0F, light, overlay);
        face(vc, m, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1,
            0.0F, 0.0F, 1.0F, light, overlay);
        face(vc, m, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1,
            -1.0F, 0.0F, 0.0F, light, overlay);
        face(vc, m, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0,
            1.0F, 0.0F, 0.0F, light, overlay);
    }

    private static void faceUV(VertexConsumer vc, Matrix4f m,
                               float ax, float ay, float az, float bx, float by, float bz,
                               float cx, float cy, float cz, float dx, float dy, float dz,
                               float nx, float ny, float nz,
                               float u0, float v0, float u1, float v1,
                               int light, int overlay) {
        vertex(vc, m, ax, ay, az, u0, v0, nx, ny, nz, light, overlay);
        vertex(vc, m, bx, by, bz, u1, v0, nx, ny, nz, light, overlay);
        vertex(vc, m, cx, cy, cz, u1, v1, nx, ny, nz, light, overlay);
        vertex(vc, m, dx, dy, dz, u0, v1, nx, ny, nz, light, overlay);
    }

    private static void face(VertexConsumer vc, Matrix4f m,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float nx, float ny, float nz, int light, int overlay) {
        vertex(vc, m, ax, ay, az, 0.0F, 0.0F, nx, ny, nz, light, overlay);
        vertex(vc, m, bx, by, bz, 1.0F, 0.0F, nx, ny, nz, light, overlay);
        vertex(vc, m, cx, cy, cz, 1.0F, 1.0F, nx, ny, nz, light, overlay);
        vertex(vc, m, dx, dy, dz, 0.0F, 1.0F, nx, ny, nz, light, overlay);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z,
                               float u, float v, float nx, float ny, float nz,
                               int light, int overlay) {
        vc.vertex(m, x, y, z).color(1.0F, 1.0F, 1.0F, 1.0F).uv(u, v)
            .overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
    }
}
