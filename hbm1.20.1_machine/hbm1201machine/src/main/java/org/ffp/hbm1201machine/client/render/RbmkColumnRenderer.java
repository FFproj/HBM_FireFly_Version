package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.api.rbmk.RbmkInstrument;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.rbmk.RbmkAutoControlRodBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkAutoloaderBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkControlRodBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkRodBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleCell;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleColumnType;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleScreenType;
import org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkDisplayBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkFuelRodBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkGaugeBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkGaugeUnit;
import org.ffp.hbm1201machine.common.rbmk.RbmkGraphBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkGraphUnit;
import org.ffp.hbm1201machine.common.rbmk.RbmkIndicatorBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkIndicatorUnit;
import org.ffp.hbm1201machine.common.rbmk.RbmkInstrumentBlock;
import org.ffp.hbm1201machine.common.rbmk.RbmkKeypadBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkKeypadUnit;
import org.ffp.hbm1201machine.common.rbmk.RbmkLeverBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkLeverUnit;
import org.ffp.hbm1201machine.common.rbmk.RbmkNumitronBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkNumitronUnit;
import org.ffp.hbm1201machine.common.rbmk.RbmkTerminalBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * RBMK column renderer. Fuel channels keep the tinted rod column; RTTY instrument columns draw a
 * small 3D panel on their facing side with live dials, lights, seven-segment digits, graph lines,
 * keypad buttons, levers and terminal text.
 */
public final class RbmkColumnRenderer implements BlockEntityRenderer<RbmkColumnBlockEntity> {

    private static final ResourceLocation WHITE = new ResourceLocation(
        "hbm1201machine", "textures/models/misc/fluid_white.png");
    static final RenderType PANEL_TYPE = RenderType.entityCutoutNoCull(WHITE);
    /** Old mini panels are 3/4 blocks; the panel sits on the exposed face 0.25 from the centre. */
    private static final float PANEL_DEPTH = 0.25F;
    /** Block entities sync once per twenty ticks, so rod-head motion eases over that window. */
    private static final double SYNC_TICKS = 20.0D;
    private static final Map<BlockEntity, RodAnim> ROD_ANIMS = new WeakHashMap<>();
    private static final Map<BlockEntity, RodAnim> PISTON_ANIMS = new WeakHashMap<>();
    /** Cached "is there a column above" answer, keyed to the client game time. */
    private static final Map<BlockEntity, Long> COLUMN_ABOVE = new WeakHashMap<>();

    // Draw-distance / level-of-detail budget. A full 15x15x4 reactor is 900 columns; drawing
    // every cap, sleeve and rod bundle every frame is what makes it stutter, so distance is
    // spent on the parts that actually read at that range. The numbers are client config values
    // so a weak GPU or a 31x31 reactor can dial them down without a rebuild.
    private static final double CONSOLE_VIEW = 96.0D;
    /** Old Cherenkov effect: additive, no depth write, unlit. */
    private static final RenderType CHERENKOV_TYPE = RenderType.eyes(WHITE);
    /** Consecutive column blocks below a glowing channel, cached per client tick. */
    private static final Map<BlockEntity, Long> COLUMN_HEIGHT = new WeakHashMap<>();
    /** Block -> registry path, so shouldRender does not resolve the registry every frame. */
    private static final Map<Block, String> BLOCK_PATHS = new java.util.concurrent.ConcurrentHashMap<>();

    private static final class RodAnim {
        double from;
        double target;
        long start;
    }

    public RbmkColumnRenderer(BlockEntityRendererProvider.Context context) {
    }



    @Override
    public boolean shouldRender(RbmkColumnBlockEntity blockEntity, Vec3 cameraPos) {
        // Interior cells of a stack draw nothing: the top cell owns the visible cap/rod/lid.
        // This keeps a large reactor from dispatching a BER for every one of its thousands of
        // column blocks; instruments and consoles are not stacked and always pass.
        if (blockEntity instanceof RbmkFuelRodBlockEntity
            || blockEntity instanceof RbmkControlRodBlockEntity
            || blockEntity instanceof RbmkAutoloaderBlockEntity) {
            if (hasColumnAbove(blockEntity)) return false;
        } else if (!(blockEntity instanceof RbmkInstrument)
            && !(blockEntity instanceof RbmkConsoleBlockEntity)) {
            // Passive columns only have a BER-drawn lid (plus the corner pipes on an open
            // boiler/heater); without either the baked cube is enough.
            if (hasColumnAbove(blockEntity)) return false;
            if (!blockEntity.hasLid() && !hasStaticPipes(blockEntity)) return false;
        }

        double limit;
        if (blockEntity instanceof RbmkConsoleBlockEntity) {
            limit = CONSOLE_VIEW;
        } else if (blockEntity instanceof RbmkInstrument) {
            limit = org.ffp.hbm1201machine.common.config.RbmkClientConfig.INSTRUMENT_VIEW.get();
        } else {
            limit = org.ffp.hbm1201machine.common.config.RbmkClientConfig.COLUMN_VIEW.get();
        }
        // Plain arithmetic: Vec3.atCenterOf allocates and this runs for every column every frame.
        BlockPos pos = blockEntity.getBlockPos();
        org.ffp.hbm1201machine.client.RbmkClientStats.countVisible();
        double dx = cameraPos.x - (pos.getX() + 0.5D);
        double dy = cameraPos.y - (pos.getY() + 0.5D);
        double dz = cameraPos.z - (pos.getZ() + 0.5D);
        return dx * dx + dy * dy + dz * dz < limit * limit;
    }

    @Override
    public void render(RbmkColumnBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        org.ffp.hbm1201machine.client.RbmkClientStats.countRendered();
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        BlockPos columnPos = blockEntity.getBlockPos();
        double camDx = camera.x - (columnPos.getX() + 0.5D);
        double camDy = camera.y - (columnPos.getY() + 0.5D);
        double camDz = camera.z - (columnPos.getZ() + 0.5D);
        double distanceSqr = camDx * camDx + camDy * camDy + camDz * camDz;
        if (blockEntity instanceof RbmkFuelRodBlockEntity rod) {
            renderFuelChannel(rod, pose, buffers, packedLight, packedOverlay, distanceSqr);
        } else if (blockEntity instanceof RbmkControlRodBlockEntity rod) {
            renderControlRodHead(rod, partialTick, pose, buffers, packedLight, packedOverlay);
        } else if (blockEntity instanceof RbmkAutoloaderBlockEntity loader) {
            renderAutoloader(loader, partialTick, pose, buffers, packedLight, packedOverlay);
        }
        renderPipes(blockEntity, pose, buffers, packedLight, packedOverlay);
        renderLid(blockEntity, pose, buffers, packedLight, packedOverlay);
        renderPanel(blockEntity, pose, buffers, packedLight, packedOverlay);
    }

    // --- fuel channel -------------------------------------------------------------------------

    /**
     * Old {@code RenderRBMKRod}/{@code RenderRBMKFuelChannel}. The static {@code Cap} grates and
     * {@code Inner} sleeve are baked into the block model now ({@code RbmkColumnModelBaking});
     * the block-entity renderer only draws the fuel-tinted rod bundle, and only where it can be
     * seen: the top of a stack, without a solid lid, within the rod LOD distance.
     */
    private static void renderFuelChannel(RbmkFuelRodBlockEntity rod, PoseStack pose,
                                          MultiBufferSource buffers, int packedLight,
                                          int packedOverlay, double distanceSqr) {
        // Only the top of a stack is visible; a solid lid sits flush on the top grate and hides
        // the whole channel (a glass lid does not).
        if (hasColumnAbove(rod)) return;
        if (rod.hasLid() && !rod.hasGlassLid()) return;

        // Old columns carried one rod at the core for the whole stack; this port has one block
        // entity per cell, so sample the whole column for the rod and flux the top grate shows.
        FuelSample fuel = fuelSample(rod);
        boolean glowing = fuel.flux > 5.0D;
        double rodLod = org.ffp.hbm1201machine.common.config.RbmkClientConfig.ROD_LOD.get();
        boolean drawRods = rodLod > 0.0D && distanceSqr <= rodLod * rodLod && fuel.hasFuel;
        if (!glowing && !drawRods) return;

        if (drawRods) {
            Block block = rod.getBlockState().getBlock();
            boolean moderated = block instanceof RbmkRodBlock channel && channel.moderated();
            boolean reaSim = block instanceof RbmkRodBlock channel && channel.reaSim();
            String prefix = RbmkColumnModels.fuelPrefix(moderated, reaSim);
            int color = fuel.color;
            float red = ((color >> 16) & 0xFF) / 255.0F;
            float green = ((color >> 8) & 0xFF) / 255.0F;
            float blue = (color & 0xFF) / 255.0F;
            pose.pushPose();
            pose.translate(0.5D, 0.0D, 0.5D);
            // Batched through MultiBufferSource: one draw per texture instead of one per column.
            RbmkColumnModels.ELEMENT_RODS.render("Rods", pose,
                buffers.getBuffer(RbmkColumnModels.type(
                    RbmkColumnModels.texture(prefix + "_fuel"))),
                packedLight, packedOverlay, red, green, blue);
            pose.popPose();
        }
        if (glowing && org.ffp.hbm1201machine.common.config.RbmkClientConfig.CHERENKOV.get()) {
            renderCherenkov(rod, pose, buffers);
        }
    }

    /**
     * Old {@code RenderRBMKFuelChannel}'s Cherenkov haze: once the channel sees more than five
     * flux, a stack of horizontal additive planes fills the column (0.75 above the core, one
     * plane every quarter block). Only the top cell is rendered by this port, so the planes are
     * placed relative to the top block using the stack height.
     */
    private static void renderCherenkov(RbmkFuelRodBlockEntity rod, PoseStack pose,
                                        MultiBufferSource buffers) {
        int height = columnHeight(rod);
        int span = Math.max(1, height - 1);
        float base = 0.75F - span;
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        VertexConsumer vc = buffers.getBuffer(CHERENKOV_TYPE);
        Matrix4f matrix = pose.last().pose();
        // Half-block slices instead of quarter-block: half the vertices for the same glow.
        for (int i = 0; i <= span * 2; i++) {
            cherenkovQuad(vc, matrix, base + i * 0.5F);
        }
        pose.popPose();
    }

    private static void cherenkovQuad(VertexConsumer vc, Matrix4f matrix, float y) {
        glowVertex(vc, matrix, -0.5F, y, -0.5F, 0.0F, 0.0F, 1.0F);
        glowVertex(vc, matrix, -0.5F, y, 0.5F, 1.0F, 0.0F, 1.0F);
        glowVertex(vc, matrix, 0.5F, y, 0.5F, 1.0F, 1.0F, 1.0F);
        glowVertex(vc, matrix, 0.5F, y, -0.5F, 0.0F, 1.0F, 1.0F);
    }

    private static void glowVertex(VertexConsumer vc, Matrix4f matrix, float x, float y,
                                   float z, float u, float v, float ny) {
        vc.vertex(matrix, x, y, z)
            .color(0.4F, 0.9F, 1.0F, 0.1F)
            .uv(u, v)
            .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
            .uv2(LightTexture.FULL_BRIGHT)
            .normal(0.0F, ny, 0.0F)
            .endVertex();
    }

    /** Rod presence, tint and peak flux over one column stack, cached per client tick. */
    private static final class FuelSample {
        final boolean hasFuel;
        final int color;
        final double flux;
        final long tick;

        FuelSample(boolean hasFuel, int color, double flux, long tick) {
            this.hasFuel = hasFuel;
            this.color = color;
            this.flux = flux;
            this.tick = tick;
        }
    }

    private static final Map<BlockEntity, FuelSample> FUEL_SAMPLES = new WeakHashMap<>();

    private static FuelSample fuelSample(RbmkFuelRodBlockEntity top) {
        var level = top.getLevel();
        if (level == null) {
            return new FuelSample(top.hasFuel(), top.rodColor(),
                top.receivedFlux().quantity(), 0L);
        }
        // Four-tick bucket: flux/colour change slowly and the scan walks up to sixteen cells.
        long now = level.getGameTime() >> 2;
        FuelSample cached = FUEL_SAMPLES.get(top);
        if (cached != null && cached.tick == now) return cached;
        boolean hasFuel = false;
        int color = top.rodColor();
        double flux = 0.0D;
        for (int i = 0; i < 16; i++) {
            BlockPos pos = top.getBlockPos().below(i);
            if (!(level.getBlockState(pos).getBlock() instanceof RbmkRodBlock)) break;
            if (level.getBlockEntity(pos) instanceof RbmkFuelRodBlockEntity cell) {
                flux = Math.max(flux, cell.receivedFlux().quantity());
                if (!hasFuel && cell.hasFuel()) {
                    hasFuel = true;
                    color = cell.rodColor();
                }
            }
        }
        FuelSample sample = new FuelSample(hasFuel, color, flux, now);
        FUEL_SAMPLES.put(top, sample);
        return sample;
    }

    /** Consecutive RBMK columns below this one, including itself (capped at 16). */
    private static int columnHeight(BlockEntity blockEntity) {
        if (blockEntity.getLevel() == null) return 1;
        // Eight-tick bucket: stack height only changes on placement/removal.
        long now = blockEntity.getLevel().getGameTime() >> 3;
        Long cached = COLUMN_HEIGHT.get(blockEntity);
        if (cached != null && (cached >> 5) == now) return (int) (cached & 0x1FL);
        int height = 1;
        while (height < 16 && blockEntity.getLevel()
            .getBlockState(blockEntity.getBlockPos().below(height))
            .getBlock() instanceof RbmkColumnBlock) {
            height++;
        }
        COLUMN_HEIGHT.put(blockEntity, (now << 5) | height);
        return height;
    }

    /**
     * Old {@code RenderRBMKControl}: four 6x2x6-pixel corner pipes on the column top. Control
     * rods always show them; boilers/heaters only when no cover is attached (the cover takes
     * the same quarter-block layer).
     */
    private static void renderPipes(RbmkColumnBlockEntity column, PoseStack pose,
                                    MultiBufferSource buffers, int packedLight,
                                    int packedOverlay) {
        if (column instanceof RbmkConsoleBlockEntity || column instanceof RbmkInstrument) return;
        if (hasColumnAbove(column)) return;
        String path = blockPath(column.getBlockState().getBlock());
        boolean piped = switch (path) {
            case "rbmk_control", "rbmk_control_auto", "rbmk_control_mod",
                 "rbmk_control_reasim", "rbmk_control_reasim_auto" -> true;
            case "rbmk_boiler", "rbmk_heater" -> !column.hasLid();
            default -> false;
        };
        if (!piped) return;
        VertexConsumer side = buffers.getBuffer(RbmkColumnModels.type(
            RbmkColumnModels.texture(path + "_pipe_side")));
        VertexConsumer top = buffers.getBuffer(RbmkColumnModels.type(
            RbmkColumnModels.texture(path + "_pipe_top")));
        pose.pushPose();
        pose.translate(0.0D, 1.0D, 0.0D);
        Matrix4f matrix = pose.last().pose();
        float[] offsets = {1.0F / 16.0F, 9.0F / 16.0F};
        for (float x0 : offsets) {
            for (float z0 : offsets) {
                float x1 = x0 + 6.0F / 16.0F;
                float z1 = z0 + 6.0F / 16.0F;
                float y0 = 0.0F;
                float y1 = 2.0F / 16.0F;
                face(side, matrix, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0,
                    0.0F, 0.0F, -1.0F, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
                face(side, matrix, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1,
                    0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
                face(side, matrix, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1,
                    -1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
                face(side, matrix, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0,
                    1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
                face(top, matrix, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1,
                    0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
                face(top, matrix, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0,
                    0.0F, -1.0F, 0.0F, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
            }
        }
        pose.popPose();
    }

    // --- control rod head ---------------------------------------------------------------------

    /**
     * Old {@code RenderRBMKControlRod}: the head origin is the core plus the number of column
     * blocks above it, i.e. the base of the top cell, and it rises with the extraction level.
     * The Lid mesh spans 0.125..1.25, so an inserted rod only shows its 0.25 cap above the top
     * surface and the rest is hidden inside the top cell — matching the old flush look.
     */
    private static void renderControlRodHead(RbmkControlRodBlockEntity rod, float partialTick,
                                             PoseStack pose, MultiBufferSource buffers,
                                             int packedLight, int packedOverlay) {
        if (hasColumnAbove(rod)) return;
        double extraction = 1.0D - animateRod(rod, rod.insertion(), partialTick);
        pose.pushPose();
        pose.translate(0.5D, extraction, 0.5D);
        RbmkColumnModels.ROD_HEAD.render("Lid", pose,
            buffers.getBuffer(RbmkColumnModels.type(
                RbmkColumnModels.texture(controlRodTexture(rod)))),
            packedLight, packedOverlay);
        pose.popPose();
    }

    private static String controlRodTexture(RbmkControlRodBlockEntity rod) {
        if (rod instanceof RbmkAutoControlRodBlockEntity) return "rbmk_control_auto";
        int color = rod.color();
        if (color >= 0 && color < RbmkColumnModels.CONTROL_COLORS.length) {
            return RbmkColumnModels.CONTROL_COLORS[color];
        }
        return "rbmk_control";
    }

    // --- autoloader ---------------------------------------------------------------------------

    /**
     * Old {@code RenderRBMKAutoloader}: the nine-block rack is drawn from the master cell; the
     * piston head slides down four blocks with the piston progress (0..1).
     */
    private static void renderAutoloader(RbmkAutoloaderBlockEntity loader, float partialTick,
                                         PoseStack pose, MultiBufferSource buffers,
                                         int packedLight, int packedOverlay) {
        double progress = animatePiston(loader, loader.piston(), partialTick);
        VertexConsumer vc = buffers.getBuffer(
            RbmkColumnModels.type(RbmkColumnModels.AUTOLOADER_TEX));
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        RbmkColumnModels.AUTOLOADER.render("Base", pose, vc, packedLight, packedOverlay);
        pose.pushPose();
        pose.translate(0.0D, 4.0D - 4.0D * progress, 0.0D);
        RbmkColumnModels.AUTOLOADER.render("Piston", pose, vc, packedLight, packedOverlay);
        pose.popPose();
        pose.popPose();
    }

    // --- lids ---------------------------------------------------------------------------------

    /**
     * Old {@code RBMKBase#getIcon}: a standard lid is a quarter slab on top of the column using
     * the cover textures, a glass lid uses the glass textures. Control rods carry their own head
     * instead of a cover.
     */
    private static void renderLid(RbmkColumnBlockEntity column, PoseStack pose,
                                  MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (!column.hasLid() || column instanceof RbmkControlRodBlockEntity) return;
        if (column instanceof RbmkConsoleBlockEntity) return;
        if (hasColumnAbove(column)) return;

        BlockState state = column.getBlockState();
        String prefix;
        if (state.getBlock() instanceof RbmkRodBlock rod) {
            prefix = RbmkColumnModels.fuelPrefix(rod.moderated(), rod.reaSim());
        } else {
            prefix = RbmkColumnModels.lidPrefix(
                BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
        }
        if (prefix == null) return;

        boolean glass = column.hasGlassLid();
        ResourceLocation top = RbmkColumnModels.texture(
            prefix + (glass ? "_glass_top" : "_cover_top"));
        ResourceLocation side = RbmkColumnModels.texture(
            prefix + (glass ? "_glass_side" : "_cover_side"));

        pose.pushPose();
        pose.translate(0.0D, 1.0D, 0.0D);
        lidFaces(pose, buffers, top, true, packedLight, packedOverlay);
        lidFaces(pose, buffers, side, false, packedLight, packedOverlay);
        pose.popPose();
    }

    /** The lid slab: one textured top quad plus four sides, no bottom face. */
    private static void lidFaces(PoseStack pose, MultiBufferSource buffers,
                                 ResourceLocation texture, boolean topOnly,
                                 int light, int overlay) {
        VertexConsumer vc = buffers.getBuffer(RbmkColumnModels.type(texture));
        Matrix4f matrix = pose.last().pose();
        if (topOnly) {
            face(vc, matrix, 0.0F, 0.25F, 0.0F, 1.0F, 0.25F, 0.0F,
                1.0F, 0.25F, 1.0F, 0.0F, 0.25F, 1.0F,
                0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 1.0F, light, overlay);
            return;
        }
        face(vc, matrix, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F,
            1.0F, 0.25F, 0.0F, 0.0F, 0.25F, 0.0F,
            0.0F, 0.0F, -1.0F, 1.0F, 1.0F, 1.0F, light, overlay);
        face(vc, matrix, 1.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F,
            0.0F, 0.25F, 1.0F, 1.0F, 0.25F, 1.0F,
            0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, light, overlay);
        face(vc, matrix, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F,
            0.0F, 0.25F, 0.0F, 0.0F, 0.25F, 1.0F,
            -1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, light, overlay);
        face(vc, matrix, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F,
            1.0F, 0.25F, 1.0F, 1.0F, 0.25F, 0.0F,
            1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, light, overlay);
    }

    private static boolean hasStaticPipes(BlockEntity blockEntity) {
        String path = blockPath(blockEntity.getBlockState().getBlock());
        return path.equals("rbmk_boiler") || path.equals("rbmk_heater");
    }

    /** Cached registry path for a block; the renderer asks this for every visible column. */
    private static String blockPath(Block block) {
        return BLOCK_PATHS.computeIfAbsent(block,
            key -> BuiltInRegistries.BLOCK.getKey(key).getPath());
    }

    private static boolean hasColumnAbove(BlockEntity blockEntity) {
        if (blockEntity.getLevel() == null) return false;
        long now = blockEntity.getLevel().getGameTime();
        Long cached = COLUMN_ABOVE.get(blockEntity);
        if (cached != null && (cached >> 1) == now) return (cached & 1L) != 0L;
        boolean above = blockEntity.getLevel().getBlockState(blockEntity.getBlockPos().above())
            .getBlock() instanceof RbmkColumnBlock;
        COLUMN_ABOVE.put(blockEntity, (now << 1) | (above ? 1L : 0L));
        return above;
    }

    /** Eases the synced insertion over one sync window so the rod head does not jump. */
    private static double animateRod(BlockEntity blockEntity, double target, float partialTick) {
        return animate(blockEntity, ROD_ANIMS, target, partialTick);
    }

    private static double animatePiston(BlockEntity blockEntity, double target,
                                        float partialTick) {
        return animate(blockEntity, PISTON_ANIMS, target, partialTick);
    }

    private static double animate(BlockEntity blockEntity, Map<BlockEntity, RodAnim> map,
                                  double target, float partialTick) {
        if (blockEntity.getLevel() == null) return target;
        long now = blockEntity.getLevel().getGameTime();
        RodAnim anim = map.get(blockEntity);
        if (anim == null) {
            anim = new RodAnim();
            anim.from = target;
            anim.target = target;
            anim.start = now;
            map.put(blockEntity, anim);
            return target;
        }
        if (anim.target != target) {
            anim.from = rodAnimValue(anim, now);
            anim.target = target;
            anim.start = now;
        }
        return rodAnimValue(anim, now + partialTick);
    }

    private static double rodAnimValue(RodAnim anim, double time) {
        double t = (time - anim.start) / SYNC_TICKS;
        if (t <= 0.0D) return anim.from;
        if (t >= 1.0D) return anim.target;
        return anim.from + (anim.target - anim.from) * t;
    }

    // --- RTTY panels --------------------------------------------------------------------------

    static void renderPanel(BlockEntity be, PoseStack pose, MultiBufferSource buffers,
                            int packedLight, int packedOverlay) {
        if (be instanceof RbmkConsoleBlockEntity console) {
            renderConsoleModel(console, pose, buffers, packedLight, packedOverlay);
            return;
        }
        if (be instanceof RbmkCraneConsoleBlockEntity crane) {
            renderCraneConsoleModel(crane, pose, buffers, packedLight, packedOverlay);
            return;
        }
        Direction facing = panelFacing(be);
        if (facing == null) return;

        boolean modelPanel = isModelPanel(be);
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        // The old OBJ panels are modelled with +X as their front; the procedural screens on the
        // console/display/crane use +Z, so the two families need different yaw tables.
        pose.mulPose(Axis.YP.rotationDegrees(
            modelPanel ? modelYaw(facing) : flatYaw(facing)));

        if (!modelPanel) {
            // Lift the procedural screens just outside the 3/4 block face (0.25).
            pose.translate(0.0D, 0.0D, -0.19D);
            VertexConsumer vc = buffers.getBuffer(PANEL_TYPE);
            Matrix4f matrix = pose.last().pose();
            // Housing and inset dark face; local +z points away from the block.
            box(vc, matrix, -0.46F, 0.03F, 0.40F, 0.46F, 0.97F, 0.49F,
                0.10F, 0.10F, 0.11F, packedLight, packedOverlay);
            box(vc, matrix, -0.43F, 0.06F, 0.47F, 0.43F, 0.94F, 0.495F,
                0.02F, 0.02F, 0.025F, LightTexture.FULL_BRIGHT, packedOverlay);
        }

        if (be instanceof RbmkGaugeBlockEntity gauge) {
            renderGauge(gauge, pose, buffers, packedOverlay);
        } else if (be instanceof RbmkIndicatorBlockEntity indicator) {
            renderIndicator(indicator, pose, buffers, packedOverlay);
        } else if (be instanceof RbmkNumitronBlockEntity numitron) {
            renderNumitron(numitron, pose, buffers, packedOverlay);
        } else if (be instanceof RbmkGraphBlockEntity graph) {
            renderGraph(graph, pose, buffers, packedOverlay);
        } else if (be instanceof RbmkKeypadBlockEntity keypad) {
            renderKeypad(keypad, pose, buffers, packedOverlay);
        } else if (be instanceof RbmkLeverBlockEntity lever) {
            renderLevers(lever, pose, buffers, packedOverlay);
        } else if (be instanceof RbmkTerminalBlockEntity terminal) {
            renderTerminal(terminal, pose, buffers, packedOverlay);
        } else if (be instanceof RbmkDisplayBlockEntity display) {
            renderDisplay(display, pose, buffers, packedOverlay);
        }
        pose.popPose();
    }

    private static Direction panelFacing(BlockEntity be) {
        BlockState state = be.getBlockState();
        if (state.hasProperty(RbmkInstrumentBlock.FACING)) {
            return state.getValue(RbmkInstrumentBlock.FACING);
        }
        if (state.hasProperty(RbmkCraneConsoleBlock.FACING)) {
            return state.getValue(RbmkCraneConsoleBlock.FACING);
        }
        return null;
    }

    private static boolean isModelPanel(BlockEntity be) {
        return be instanceof RbmkDisplayBlockEntity
            || be instanceof RbmkGaugeBlockEntity
            || be instanceof RbmkIndicatorBlockEntity
            || be instanceof RbmkNumitronBlockEntity
            || be instanceof RbmkGraphBlockEntity
            || be instanceof RbmkKeypadBlockEntity
            || be instanceof RbmkLeverBlockEntity
            || be instanceof RbmkTerminalBlockEntity;
    }

    /** Old metadata yaw: the OBJ panels front on local +X. */
    private static float modelYaw(Direction facing) {
        if (facing == Direction.NORTH) return 90.0F;
        if (facing == Direction.SOUTH) return 270.0F;
        if (facing == Direction.WEST) return 180.0F;
        return 0.0F;
    }

    /** Procedural screens front on local +Z. */
    private static float flatYaw(Direction facing) {
        if (facing == Direction.EAST) return 90.0F;
        if (facing == Direction.NORTH) return 180.0F;
        if (facing == Direction.WEST) return 270.0F;
        return 0.0F;
    }

    // --- gauge ---------------------------------------------------------------------------------

    private static void renderGauge(RbmkGaugeBlockEntity gauge, PoseStack pose,
                                    MultiBufferSource buffers, int overlay) {
        RbmkGaugeUnit[] units = gauge.gauges();
        for (int i = 0; i < units.length; i++) {
            RbmkGaugeUnit unit = units[i];
            if (!unit.active()) continue;
            pose.pushPose();
            // Old gauge: 4 dials at the four quadrants; the OBJ faces local +X and mounts on
            // the block face (0.5), not the old 3/4 block face (0.25).
            pose.translate(PANEL_DEPTH, (i / 2) * -0.5F + 0.25F,
                (i % 2) * -0.5F + 0.25F);

            RbmkPanelModels.GAUGE.render("Gauge", pose,
                buffers.getBuffer(RbmkPanelModels.GAUGE_TYPE),
                LightTexture.FULL_BRIGHT, overlay);

            long lower = Math.min(unit.min(), unit.max());
            long upper = Math.max(unit.min(), unit.max());
            if (lower == upper) upper = lower + 1;
            long range = upper - lower;
            double angle = (unit.value() - lower) / (double) range * 50.0D;
            if (unit.min() > unit.max()) angle = 50.0D - angle;
            angle = Math.max(0.0D, Math.min(80.0D, angle));

            int color = unit.color();
            float red = ((color >> 16) & 0xFF) / 255.0F;
            float green = ((color >> 8) & 0xFF) / 255.0F;
            float blue = (color & 0xFF) / 255.0F;

            pose.pushPose();
            pose.translate(0.0D, 0.4375D, -0.125D);
            pose.mulPose(Axis.XN.rotationDegrees((float) (angle - 85.0D)));
            pose.translate(0.0D, -0.4375D, 0.125D);
            RbmkPanelModels.GAUGE.render("Needle", pose,
                buffers.getBuffer(RbmkPanelModels.GAUGE_TYPE),
                LightTexture.FULL_BRIGHT, overlay, red, green, blue);
            pose.popPose();

            String minText = shortNumber(unit.min());
            String maxText = shortNumber(unit.max());
            for (int j = 0; j < 2; j++) {
                pose.pushPose();
                pose.translate(0.0D, 0.4375D, -0.125D);
                pose.mulPose(Axis.XN.rotationDegrees(10.0F + j * 50.0F));
                pose.translate(0.0D, -0.4375D, 0.125D);
                panelText(pose, buffers, j == 0 ? minText : maxText,
                    0.032D, 0.4375D, 0.125D, 0.0025F, 0x000000,
                    LightTexture.FULL_BRIGHT, false);
                pose.popPose();
            }

            if (unit.label() != null && !unit.label().isEmpty()) {
                panelText(pose, buffers, unit.label(), 0.01D, 0.3125D, 0.0D,
                    labelScale(unit.label(), 0.4F), 0x00FF00,
                    LightTexture.FULL_BRIGHT, true);
            }
            pose.popPose();
        }
    }

    // --- indicator -----------------------------------------------------------------------------

    private static void renderIndicator(RbmkIndicatorBlockEntity indicator, PoseStack pose,
                                        MultiBufferSource buffers, int overlay) {
        RbmkIndicatorUnit[] units = indicator.indicators();
        for (int i = 0; i < units.length; i++) {
            RbmkIndicatorUnit unit = units[i];
            if (!unit.active()) continue;
            pose.pushPose();
            pose.translate(PANEL_DEPTH, (i / 2) * -0.3125F + 0.3125F,
                (i % 2) * -0.5F + 0.25F);

            RbmkPanelModels.INDICATOR.render("Base", pose,
                buffers.getBuffer(RbmkPanelModels.INDICATOR_TYPE),
                LightTexture.FULL_BRIGHT, overlay);

            int color = unit.color();
            float mult = unit.light() ? 1.0F : 0.35F;
            float red = (((color >> 16) & 0xFF) / 255.0F) * mult;
            float green = (((color >> 8) & 0xFF) / 255.0F) * mult;
            float blue = ((color & 0xFF) / 255.0F) * mult;
            RbmkPanelModels.INDICATOR.render("Light", pose,
                buffers.getBuffer(RbmkPanelModels.INDICATOR_TYPE),
                LightTexture.FULL_BRIGHT, overlay, red, green, blue);

            if (unit.label() != null && !unit.label().isEmpty()) {
                panelText(pose, buffers, unit.label(), 0.0725D, 0.5D, 0.0D,
                    labelScale(unit.label(), 0.3F), 0x000000,
                    LightTexture.FULL_BRIGHT, true);
            }
            pose.popPose();
        }
    }

    // --- numitron ------------------------------------------------------------------------------

    private static void renderNumitron(RbmkNumitronBlockEntity numitron, PoseStack pose,
                                       MultiBufferSource buffers, int overlay) {
        RbmkNumitronUnit[] units = numitron.displays();
        for (int i = 0; i < units.length; i++) {
            RbmkNumitronUnit unit = units[i];
            if (!unit.active()) continue;
            pose.pushPose();
            pose.translate(PANEL_DEPTH, i * -0.5F + 0.25F, 0.0F);

            RbmkPanelModels.NUMITRON.renderAll(pose,
                buffers.getBuffer(RbmkPanelModels.NUMITRON_TYPE),
                LightTexture.FULL_BRIGHT, overlay);

            String value = formatNumitron(unit);
            VertexConsumer lights = buffers.getBuffer(RbmkPanelModels.NUMITRON_LIGHTS_TYPE);
            Matrix4f matrix = pose.last().pose();
            double scale = 200.0D;
            double w = 8.0D / scale;
            double h = 13.0D / scale;
            double yOffset = 0.5625D;
            for (int digit = 0; digit < 7; digit++) {
                if ((unit.activeDigits() & (0x40L >> digit)) == 0L) continue;
                char c = value.charAt(digit);
                if (c == ' ') continue;
                double u;
                double v;
                switch (c) {
                    case '.' -> { u = 0.9D; v = 0.5D; }
                    case '-' -> { u = 0.8D; v = 0.5D; }
                    case 'k' -> { u = 0.0D; v = 0.5D; }
                    case 'M' -> { u = 0.1D; v = 0.5D; }
                    case 'G' -> { u = 0.2D; v = 0.5D; }
                    case 'T' -> { u = 0.3D; v = 0.5D; }
                    case 'P' -> { u = 0.4D; v = 0.5D; }
                    case 'E' -> { u = 0.5D; v = 0.5D; }
                    default -> {
                        int value2 = c - '0';
                        if (value2 >= 0 && value2 <= 9) {
                            u = 0.1D * value2;
                            v = 0.0D;
                        } else {
                            u = 0.8D;
                            v = 0.5D;
                        }
                    }
                }
                double zOffset = (digit - 3) * 0.1D;
                float x = 0.03135F;
                quadUV(lights, matrix,
                    new float[]{x, (float) (-h + yOffset), (float) (w - zOffset)},
                    new float[]{x, (float) (h + yOffset), (float) (w - zOffset)},
                    new float[]{x, (float) (h + yOffset), (float) (-w - zOffset)},
                    new float[]{x, (float) (-h + yOffset), (float) (-w - zOffset)},
                    (float) u, (float) (v + 0.5D), (float) u, (float) v,
                    (float) (u + 0.1D), (float) v,
                    (float) (u + 0.1D), (float) (v + 0.5D),
                    LightTexture.FULL_BRIGHT, overlay);
            }

            if (unit.label() != null && !unit.label().isEmpty()) {
                panelText(pose, buffers, unit.label(), 0.01D, 0.3125D, 0.0D,
                    labelScale(unit.label(), 0.75F), 0x00FF00,
                    LightTexture.FULL_BRIGHT, true);
            }
            pose.popPose();
        }
    }

    private static String formatNumitron(RbmkNumitronUnit unit) {
        String text;
        if (unit.shortenNumber()) {
            text = shortNumber(unit.value());
        } else {
            long value = unit.value();
            if (value > 9_999_999L) value = 9_999_999L;
            if (value < -999_999L) value = -999_999L;
            text = Long.toString(value);
        }
        boolean negative = text.startsWith("-");
        if (negative) text = text.substring(1);
        char fill = unit.leadingZeroes() ? '0' : ' ';
        while (text.length() < (negative ? 6 : 7)) {
            text = fill + text;
        }
        if (negative) text = "-" + text;
        if (text.length() > 7) text = text.substring(text.length() - 7);
        return text;
    }

    // --- graph ---------------------------------------------------------------------------------

    private static void renderGraph(RbmkGraphBlockEntity graph, PoseStack pose,
                                    MultiBufferSource buffers, int overlay) {
        RbmkGraphUnit[] units = graph.graphs();
        for (int i = 0; i < units.length; i++) {
            RbmkGraphUnit unit = units[i];
            if (!unit.active()) continue;
            pose.pushPose();
            pose.translate(PANEL_DEPTH, i * -0.5F + 0.25F, 0.0F);

            RbmkPanelModels.NUMITRON.renderAll(pose,
                buffers.getBuffer(RbmkPanelModels.NUMITRON_TYPE),
                LightTexture.FULL_BRIGHT, overlay);

            long[] values = unit.values();
            long lowest = unit.minBound() ? unit.min() : Long.MAX_VALUE;
            long highest = unit.maxBound() ? unit.max() : Long.MIN_VALUE;
            for (long value : values) {
                lowest = Math.min(lowest, value);
                highest = Math.max(highest, value);
            }
            if (lowest == Long.MAX_VALUE || highest == Long.MIN_VALUE) {
                lowest = 0;
                highest = 1;
            }
            if (lowest == highest) highest = lowest + 1;

            VertexConsumer vc = buffers.getBuffer(PANEL_TYPE);
            Matrix4f matrix = pose.last().pose();
            float dx = 0.03225F;
            long range = Math.max(highest - lowest, 1L);
            float previousY = 0.0F;
            float previousZ = 0.0F;
            for (int j = 0; j < values.length - 1; j++) {
                for (int k = 0; k < 2; k++) {
                    int index = j + k;
                    long flux = Math.max(lowest, Math.min(highest, values[index]));
                    float py = (float) (0.5D - 0.03125D
                        + (flux - lowest) * 0.1875D / range);
                    float pz = (float) (0.375D - index * 0.75D / (values.length - 1));
                    if (k == 0) {
                        previousY = py;
                        previousZ = pz;
                    } else {
                        panelLine(vc, matrix, dx, previousY, previousZ, dx, py, pz,
                            0.004F, 0.0F, 1.0F, 0.0F, overlay);
                    }
                }
            }

            // Scale labels on the left of the graph.
            float lowerY = (float) (0.5D - 0.03125D * 1.5D);
            panelTextAligned(pose, buffers, Long.toString(lowest),
                0.032D, lowerY, -0.34375D, 0.0025F, 0x00FF00,
                LightTexture.FULL_BRIGHT, 1);
            panelTextAligned(pose, buffers, Long.toString(highest),
                0.032D, lowerY + 0.0875F, -0.34375D, 0.0025F, 0x00FF00,
                LightTexture.FULL_BRIGHT, 1);

            if (unit.label() != null && !unit.label().isEmpty()) {
                panelText(pose, buffers, unit.label(), 0.01D, 0.3125D, 0.0D,
                    labelScale(unit.label(), 0.75F), 0x00FF00,
                    LightTexture.FULL_BRIGHT, true);
            }
            pose.popPose();
        }
    }

    // --- keypad --------------------------------------------------------------------------------

    private static void renderKeypad(RbmkKeypadBlockEntity keypad, PoseStack pose,
                                     MultiBufferSource buffers, int overlay) {
        RbmkKeypadUnit[] keys = keypad.keys();
        for (int i = 0; i < keys.length; i++) {
            RbmkKeypadUnit key = keys[i];
            if (!key.active()) continue;
            pose.pushPose();
            pose.translate(PANEL_DEPTH, (i / 2) * -0.5F + 0.25F,
                (i % 2) * -0.5F + 0.25F);

            RbmkPanelModels.KEYPAD.render("Socket", pose,
                buffers.getBuffer(RbmkPanelModels.KEYPAD_TYPE),
                LightTexture.FULL_BRIGHT, overlay);

            int color = key.color();
            float mult = key.pressed() ? 1.0F : 0.65F;
            float red = (((color >> 16) & 0xFF) / 255.0F) * mult;
            float green = (((color >> 8) & 0xFF) / 255.0F) * mult;
            float blue = ((color & 0xFF) / 255.0F) * mult;
            pose.pushPose();
            if (key.pressed()) pose.translate(-0.03125D, 0.0D, 0.0D);
            RbmkPanelModels.KEYPAD.render("Button", pose,
                buffers.getBuffer(RbmkPanelModels.KEYPAD_TYPE),
                LightTexture.FULL_BRIGHT, overlay, red, green, blue);
            pose.popPose();

            if (key.label() != null && !key.label().isEmpty()) {
                panelText(pose, buffers, key.label(), 0.01D, 0.3125D, 0.0D,
                    labelScale(key.label(), 0.4F), 0x00FF00,
                    LightTexture.FULL_BRIGHT, true);
            }
            pose.popPose();
        }
    }

    // --- levers --------------------------------------------------------------------------------

    private static void renderLevers(RbmkLeverBlockEntity leverBlock, PoseStack pose,
                                     MultiBufferSource buffers, int overlay) {
        RbmkLeverUnit[] levers = leverBlock.levers();
        for (int i = 0; i < levers.length; i++) {
            RbmkLeverUnit lever = levers[i];
            if (!lever.active()) continue;
            pose.pushPose();
            pose.translate(PANEL_DEPTH, 0.0F, i * -0.5F + 0.25F);

            RbmkPanelModels.LEVER.render("Base", pose,
                buffers.getBuffer(RbmkPanelModels.LEVER_TYPE),
                LightTexture.FULL_BRIGHT, overlay);

            float progress = Math.max(0.0F, Math.min(1.0F, lever.progress()));
            pose.pushPose();
            pose.translate(0.125D, 0.5625D, 0.0D);
            pose.mulPose(Axis.ZP.rotationDegrees(-180.0F * progress));
            pose.translate(-0.125D, -0.5625D, 0.0D);
            RbmkPanelModels.LEVER.render("Lever", pose,
                buffers.getBuffer(RbmkPanelModels.LEVER_TYPE),
                LightTexture.FULL_BRIGHT, overlay);
            pose.popPose();

            if (lever.label() != null && !lever.label().isEmpty()) {
                panelText(pose, buffers, lever.label(), 0.01D, 0.0625D, 0.0D,
                    labelScale(lever.label(), 0.4F), 0x00FF00,
                    LightTexture.FULL_BRIGHT, true);
            }
            pose.popPose();
        }
    }

    // --- terminal ------------------------------------------------------------------------------

    private static void renderTerminal(RbmkTerminalBlockEntity terminal, PoseStack pose,
                                       MultiBufferSource buffers, int overlay) {
        pose.pushPose();
        // Old terminal translated 0.25 further back than the mini panels.
        pose.translate(PANEL_DEPTH, 0.0D, 0.0D);

        VertexConsumer vc = buffers.getBuffer(PANEL_TYPE);
        Matrix4f matrix = pose.last().pose();
        // Mounting plate and dark CRT face (local +X is the front).
        box(vc, matrix, 0.0F, 0.09F, -0.37F, 0.03F, 0.93F, 0.37F,
            0.12F, 0.12F, 0.13F, LightTexture.FULL_BRIGHT, overlay);
        box(vc, matrix, 0.03F, 0.115F, -0.345F, 0.036F, 0.905F, 0.345F,
            0.01F, 0.05F, 0.02F, LightTexture.FULL_BRIGHT, overlay);

        Font font = Minecraft.getInstance().font;
        String[] history = terminal.history();
        int color = terminal.repeatCommand().isEmpty() ? 0x00FF00 : 0xFF8000;
        for (int i = 0; i < 18; i++) {
            String line = i == 0 ? "" : history[i - 1];
            if (line == null) line = "";
            if (i > 0 && line.isEmpty()) continue;
            String text = i == 0 || !line.isEmpty() ? "> " + line : "";
            while (font.width(text) > 172 && text.length() > 2) {
                text = text.substring(0, text.length() - 1);
            }
            panelText(pose, buffers, text, 0.0635D, 0.125D + i * 0.04D, 0.34375D,
                1.0F / 250.0F, color, LightTexture.FULL_BRIGHT, false);
        }
        pose.popPose();
    }

    // --- 7x7 display ---------------------------------------------------------------------------

    /**
     * Old {@code RenderRBMKDisplay}: 7x7 vertical bars (75% of the cell) with a floating dot for
     * fuel/control columns. Empty cells are skipped; the bar colour is either the tool-set colour
     * tag (red/yellow/green/blue/purple) or the old heat gradient with alternating row brightness.
     */
    private static void renderDisplay(RbmkDisplayBlockEntity display, PoseStack pose,
                                      MultiBufferSource buffers, int overlay) {
        VertexConsumer vc = buffers.getBuffer(PANEL_TYPE);
        Matrix4f matrix = pose.last().pose();
        // Old coordinates: +X is the panel face, ky steps down by 0.125 per row, kz by 0.125
        // per column. The display model is a full cube rotated by the blockstate, so its face
        // sits at local x=0.5; 0.501 keeps the bars just outside it.
        float x = 0.501F;
        float half = 0.046875F;
        for (int index = 0; index < RbmkDisplayBlockEntity.CELLS; index++) {
            RbmkConsoleCell data = display.cell(index);
            if (data == null) continue;
            float y = -(index / RbmkDisplayBlockEntity.GRID) * 0.125F + 0.875F;
            float z = -(index % RbmkDisplayBlockEntity.GRID) * 0.125F + 0.375F;
            float[] color = displayColor(index, data);
            face(vc, matrix, x, y - half, z - half, x, y - half, z + half,
                x, y + half, z + half, x, y + half, z - half,
                1.0F, 0.0F, 0.0F, color[0], color[1], color[2],
                LightTexture.FULL_BRIGHT, overlay);

            float[] dot = displayDotColor(data);
            if (dot != null) {
                displayDot(vc, matrix, x + 0.006F, y, z, 0.03125F, dot, overlay);
            }
        }
    }

    private static float[] displayColor(int index, RbmkConsoleCell cell) {
        int tag = cell.color();
        if (tag >= 0) {
            return switch (tag) {
                case 0 -> new float[] {1.0F, 0.0F, 0.0F};
                case 1 -> new float[] {1.0F, 1.0F, 0.0F};
                case 2 -> new float[] {0.0F, 0.502F, 0.0F};
                case 3 -> new float[] {0.0F, 0.0F, 1.0F};
                case 4 -> new float[] {0.502F, 0.0F, 1.0F};
                default -> new float[] {1.0F, 1.0F, 1.0F};
            };
        }
        float max = cell.maxHeat();
        float heat = max > 0.0F ? clamp01(cell.heat() / max) : 0.0F;
        float base = 0.65F + (index % 2) * 0.05F;
        return new float[] {base + (1.0F - base) * heat, base, base};
    }

    @Nullable
    private static float[] displayDotColor(RbmkConsoleCell cell) {
        float level = clamp01(cell.level());
        return switch (cell.columnType()) {
            case FUEL, FUEL_SIM -> new float[] {0.0F,
                0.25F + 0.75F * clamp01(cell.enrichment()), 0.0F};
            case CONTROL -> new float[] {level, level, 0.0F};
            case CONTROL_AUTO -> new float[] {level, 0.0F, level};
            default -> null;
        };
    }

    /** Flat diamond standing in for the old octahedral {@code drawDot}, on the +X face. */
    private static void displayDot(VertexConsumer vc, Matrix4f matrix, float x, float y,
                                   float z, float radius, float[] color, int overlay) {
        vertex(vc, matrix, x, y + radius, z, 0.5F, 0.0F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], LightTexture.FULL_BRIGHT, overlay);
        vertex(vc, matrix, x, y, z + radius, 1.0F, 0.5F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], LightTexture.FULL_BRIGHT, overlay);
        vertex(vc, matrix, x, y - radius, z, 0.5F, 1.0F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], LightTexture.FULL_BRIGHT, overlay);
        vertex(vc, matrix, x, y, z - radius, 0.0F, 0.5F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], LightTexture.FULL_BRIGHT, overlay);
    }

    // --- old console / crane console models ----------------------------------------------------

    /** Old metadata rotation table: the model's +X front, EAST at yaw 0. */
    private static float oldYaw(Direction facing) {
        return switch (facing) {
            case EAST -> 0.0F;
            case NORTH -> 90.0F;
            case WEST -> 180.0F;
            default -> 270.0F; // SOUTH
        };
    }

    /**
     * Old {@code RenderRBMKConsole}: translate to the master centre, apply the facing rotation,
     * shift by +0.5 on the front axis, then draw the whole 2x4x5 model, the 15x15 heat bars with
     * their fuel/control dots and the six status screens.
     */
    static void renderConsoleModel(RbmkConsoleBlockEntity console, PoseStack pose,
                                   MultiBufferSource buffers, int light, int overlay) {
        Direction facing = panelFacing(console);
        if (facing == null) facing = Direction.SOUTH;
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(oldYaw(facing)));
        pose.translate(0.5D, 0.0D, 0.0D);
        // The body is 5,148 faces; the grid and screens are cheap on paper but scale with the
        // reactor. /rbmkconsole switches the three parts live so a stutter report can be split
        // without a client restart.
        if (org.ffp.hbm1201machine.client.RbmkConsoleDebug.body()) {
            RenderType consoleType = RbmkColumnModels.type(RbmkColumnModels.CONSOLE_TEX);
            // 5,148 faces are identical every frame; the static mesh keeps them on the GPU and
            // returns false when it is disabled, still baking or failed, in which case the
            // immediate path runs exactly as before.
            if (!RbmkStaticMeshes.draw("console", pose.last(), consoleType,
                    light, overlay, 1.0F, 1.0F, 1.0F, 1.0F)) {
                RbmkColumnModels.CONSOLE.renderAll(pose, buffers.getBuffer(consoleType),
                    light, overlay);
            }
        }
        if (org.ffp.hbm1201machine.client.RbmkConsoleDebug.grid()) {
            renderConsoleGrid(console, pose, buffers, overlay);
        }
        if (org.ffp.hbm1201machine.client.RbmkConsoleDebug.screens()) {
            renderConsoleScreens(console, pose, buffers, overlay);
        }
        pose.popPose();
    }

    private static void renderConsoleGrid(RbmkConsoleBlockEntity console, PoseStack pose,
                                          MultiBufferSource buffers, int overlay) {
        VertexConsumer vc = buffers.getBuffer(PANEL_TYPE);
        Matrix4f matrix = pose.last().pose();
        int[] cells = console.syncedCells();
        RbmkConsoleColumnType[] types = RbmkConsoleColumnType.values();
        for (int index = 0; index < RbmkConsoleBlockEntity.GRID_SIZE; index++) {
            int base = index * 4;
            int typeOrdinal = cells[base];
            if (typeOrdinal < 0 || typeOrdinal >= types.length) continue;
            RbmkConsoleColumnType type = types[typeOrdinal];
            float y = 3.625F - (index / RbmkConsoleBlockEntity.GRID_WIDTH) * 0.125F;
            float z = 0.875F - (index % RbmkConsoleBlockEntity.GRID_WIDTH) * 0.125F;
            float[] color = consoleCellColor(index, type, cells[base + 1], cells[base + 3]);
            consoleQuad(vc, matrix, y, z, color);
            float[] dot = consoleDotColor(type, cells[base + 2]);
            if (dot != null) consoleDot(vc, matrix, y, z, dot);
        }
    }

    /** Old heat bar: fixed console colour when assigned, otherwise a heat-scaled grey. */
    private static float[] consoleCellColor(int index, RbmkConsoleColumnType type, int heat,
                                            int aux) {
        if ((type == RbmkConsoleColumnType.CONTROL
            || type == RbmkConsoleColumnType.CONTROL_AUTO) && aux >= 0) {
            return switch (aux) {
                case 0 -> new float[]{1.0F, 0.0F, 0.0F};
                case 1 -> new float[]{1.0F, 1.0F, 0.0F};
                case 2 -> new float[]{0.0F, 0.5F, 0.0F};
                case 3 -> new float[]{0.0F, 0.0F, 1.0F};
                case 4 -> new float[]{0.5F, 0.0F, 1.0F};
                default -> new float[]{0.65F, 0.65F, 0.65F};
            };
        }
        float heatFraction = clamp01(heat / 1_500.0F);
        float grey = 0.65F + (index % 2) * 0.05F;
        return new float[]{grey + (1.0F - grey) * heatFraction, grey, grey};
    }

    /** Old type dot: fuel green by enrichment, control yellow, automatic magenta. */
    private static float[] consoleDotColor(RbmkConsoleColumnType type, int levelPermille) {
        float level = clamp01(levelPermille / 1_000.0F);
        return switch (type) {
            case FUEL, FUEL_SIM -> new float[]{0.0F, 0.25F + level * 0.75F, 0.0F};
            case CONTROL -> new float[]{level, level, 0.0F};
            case CONTROL_AUTO -> new float[]{level, 0.0F, level};
            default -> null;
        };
    }

    private static void consoleQuad(VertexConsumer vc, Matrix4f matrix, float y, float z,
                                    float[] color) {
        float half = 0.046875F;
        float x = -0.370F;
        int light = LightTexture.FULL_BRIGHT;
        vertex(vc, matrix, x, y + half, z - half, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], light, 0);
        vertex(vc, matrix, x, y + half, z + half, 1.0F, 0.0F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], light, 0);
        vertex(vc, matrix, x, y - half, z + half, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], light, 0);
        vertex(vc, matrix, x, y - half, z - half, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], light, 0);
    }

    private static void consoleDot(VertexConsumer vc, Matrix4f matrix, float y, float z,
                                   float[] color) {
        float half = 0.03125F;
        float x = -0.362F;
        int light = LightTexture.FULL_BRIGHT;
        vertex(vc, matrix, x, y + half, z, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], light, 0);
        vertex(vc, matrix, x, y, z + half, 1.0F, 0.0F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], light, 0);
        vertex(vc, matrix, x, y - half, z, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], light, 0);
        vertex(vc, matrix, x, y, z - half, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F,
            color[0], color[1], color[2], light, 0);
    }

    /** Old six status screens: coloured text at 3 rows x 2 columns above the grid. */
    /**
     * The six screen strings arrive from the server at the console's refresh rate, but the
     * renderer used to rebuild a translated string and measure it every frame. Cache the pair
     * per console and invalidate on {@link RbmkConsoleBlockEntity#visualVersion()}.
     */
    private record ScreenText(long version, String[] text, int[] width) {}

    private static final java.util.Map<RbmkConsoleBlockEntity, ScreenText> SCREEN_TEXT =
        new java.util.WeakHashMap<>();

    private static ScreenText screenText(RbmkConsoleBlockEntity console) {
        ScreenText cached = SCREEN_TEXT.get(console);
        if (cached != null && cached.version() == console.visualVersion()) return cached;
        Font font = Minecraft.getInstance().font;
        String[] text = new String[RbmkConsoleBlockEntity.SCREEN_COUNT];
        int[] width = new int[RbmkConsoleBlockEntity.SCREEN_COUNT];
        for (int i = 0; i < RbmkConsoleBlockEntity.SCREEN_COUNT; i++) {
            RbmkConsoleScreenType type =
                RbmkConsoleScreenType.byOrdinal(console.screenTypeOrdinal(i));
            if (type == RbmkConsoleScreenType.NONE) continue;
            String value;
            if (console.screenCount(i) > 0) {
                long number = Math.round(console.screenValue(i));
                String unit = type == RbmkConsoleScreenType.COL_TEMP
                    || type == RbmkConsoleScreenType.FUEL_TEMP ? "°C" : "%";
                value = Component.translatable(type.valueTranslationKey(),
                    shortNumber(number) + unit).getString();
            } else {
                value = Component.translatable(type.valueTranslationKey(), "--").getString();
            }
            text[i] = value;
            width[i] = font.width(value);
        }
        ScreenText fresh = new ScreenText(console.visualVersion(), text, width);
        SCREEN_TEXT.put(console, fresh);
        return fresh;
    }

    private static void renderConsoleScreens(RbmkConsoleBlockEntity console, PoseStack pose,
                                             MultiBufferSource buffers, int overlay) {
        ScreenText texts = screenText(console);
        for (int i = 0; i < RbmkConsoleBlockEntity.SCREEN_COUNT; i++) {
            String text = texts.text()[i];
            if (text == null) continue;
            double y = 3.5D - 0.75D * (i / 2);
            double z = i % 2 == 0 ? 1.75D : -1.75D;
            float scale = Math.min(0.03F, 0.8F / Math.max(texts.width()[i], 1));
            panelText(pose, buffers, text, -0.42D, y, z, scale, 0x00FF00,
                LightTexture.FULL_BRIGHT, true);
        }
    }

    // --- crane console -------------------------------------------------------------------------

    /**
     * Old {@code RenderCraneConsole}: console body, tilting joystick, two gauge needles, the two
     * status lamps and the overhead crane rig (girder span, tube, carriage and lift).
     */
    /** Old crane-console meters jitter by a few degrees instead of sitting still. */
    private static double meterWobble() {
        return Math.sin(System.currentTimeMillis() * 0.01D % 360.0D) * 180.0D / Math.PI * 0.05D;
    }

    static void renderCraneConsoleModel(RbmkCraneConsoleBlockEntity crane, PoseStack pose,
                                        MultiBufferSource buffers, int light, int overlay) {
        Direction facing = crane.facing();
        float yaw = oldYaw(facing);
        RenderType consoleType =
            RbmkColumnModels.type(RbmkColumnModels.CRANE_CONSOLE_TEX);
        // The desk and its four small parts are static per frame (1,744 faces); the joystick and
        // meters move by pose and the lamps by tint, which the static mesh takes as uniforms.
        boolean mesh = RbmkStaticMeshes.ready("crane.console", "crane.joystick",
            "crane.meter1", "crane.meter2", "crane.lamp1", "crane.lamp2");
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(0.5D, 0.0D, 0.0D);

        if (mesh) {
            RbmkStaticMeshes.draw("crane.console", pose.last(), consoleType,
                light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            RbmkColumnModels.CRANE_CONSOLE.render("Console_Coonsole", pose,
                buffers.getBuffer(consoleType), light, overlay);
        }

        float tiltFront = (float) Math.max(-20.0D, Math.min(20.0D, -crane.posFront() * 6.0D));
        float tiltLeft = (float) Math.max(-20.0D, Math.min(20.0D, crane.posLeft() * 6.0D));
        pose.pushPose();
        pose.translate(0.75D, 1.0D, 0.0D);
        pose.mulPose(Axis.ZP.rotationDegrees(tiltFront));
        pose.mulPose(Axis.XP.rotationDegrees(tiltLeft));
        pose.translate(-0.75D, -1.015D, 0.0D);
        if (mesh) {
            RbmkStaticMeshes.draw("crane.joystick", pose.last(), consoleType,
                light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            RbmkColumnModels.CRANE_CONSOLE.render("Joystick", pose,
                buffers.getBuffer(consoleType), light, overlay);
        }
        pose.popPose();

        double heat = Math.max(0.0D, Math.min(1.0D, crane.loadedHeat() / 1_500.0D));
        double wobble = meterWobble();
        pose.pushPose();
        pose.translate(0.0D, 1.25D, 0.75D);
        pose.mulPose(Axis.XP.rotationDegrees((float) (wobble + 135.0D - 270.0D * heat)));
        pose.translate(0.0D, -1.25D, -0.75D);
        if (mesh) {
            RbmkStaticMeshes.draw("crane.meter1", pose.last(), consoleType,
                light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            RbmkColumnModels.CRANE_CONSOLE.render("Meter1", pose,
                buffers.getBuffer(consoleType), light, overlay);
        }
        pose.popPose();

        double enrichment = Math.max(0.0D, Math.min(1.0D, crane.loadedEnrichment()));
        pose.pushPose();
        pose.translate(0.0D, 1.25D, 0.25D);
        pose.mulPose(Axis.XP.rotationDegrees((float) (wobble + 135.0D - 270.0D * enrichment)));
        pose.translate(0.0D, -1.25D, -0.25D);
        if (mesh) {
            RbmkStaticMeshes.draw("crane.meter2", pose.last(), consoleType,
                light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            RbmkColumnModels.CRANE_CONSOLE.render("Meter2", pose,
                buffers.getBuffer(consoleType), light, overlay);
        }
        pose.popPose();

        float[] lamp1 = crane.isLoading() ? new float[]{0.8F, 0.8F, 0.0F}
            : crane.hasItemLoaded() ? new float[]{0.0F, 1.0F, 0.0F}
            : new float[]{0.0F, 0.1F, 0.0F};
        float[] lamp2 = crane.isAboveValidTarget()
            ? new float[]{0.0F, 1.0F, 0.0F} : new float[]{1.0F, 0.0F, 0.0F};
        if (mesh) {
            RbmkStaticMeshes.draw("crane.lamp1", pose.last(), PANEL_TYPE,
                LightTexture.FULL_BRIGHT, overlay, lamp1[0], lamp1[1], lamp1[2], 1.0F);
            RbmkStaticMeshes.draw("crane.lamp2", pose.last(), PANEL_TYPE,
                LightTexture.FULL_BRIGHT, overlay, lamp2[0], lamp2[1], lamp2[2], 1.0F);
        } else {
            VertexConsumer lamp = buffers.getBuffer(PANEL_TYPE);
            RbmkColumnModels.CRANE_CONSOLE.render("Lamp1", pose, lamp,
                LightTexture.FULL_BRIGHT, overlay, lamp1[0], lamp1[1], lamp1[2]);
            RbmkColumnModels.CRANE_CONSOLE.render("Lamp2", pose, lamp,
                LightTexture.FULL_BRIGHT, overlay, lamp2[0], lamp2[1], lamp2[2]);
        }
        pose.popPose();

        if (crane.isSetUp()) {
            renderCraneRig(crane, pose, buffers, yaw, light, overlay);
        }
    }

    /** Old overhead crane assembly, positioned relative to the console master block. */
    private static void renderCraneRig(RbmkCraneConsoleBlockEntity crane, PoseStack pose,
                                       MultiBufferSource buffers, float yaw, int light,
                                       int overlay) {
        VertexConsumer vc = buffers.getBuffer(
            RbmkColumnModels.type(RbmkColumnModels.CRANE_TEX));
        pose.pushPose();
        pose.translate(0.5D, -1.0D, 0.5D);
        pose.translate(crane.centerX() - crane.getBlockPos().getX(),
            crane.centerY() - crane.getBlockPos().getY() + 1.0D,
            crane.centerZ() - crane.getBlockPos().getZ());
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-crane.posFront(), 0.0D, crane.posLeft());
        pose.mulPose(Axis.YP.rotationDegrees(crane.craneRotationOffset()));

        int rotation = crane.craneRotationOffset();
        int girderSpan;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-rotation));
        switch (rotation) {
            case 0 -> {
                girderSpan = crane.spanFront() + crane.spanBack() + 1;
                pose.translate(crane.posFront() + crane.spanBack(), 0.0D, 0.0D);
            }
            case 90 -> {
                girderSpan = crane.spanLeft() + crane.spanRight() + 1;
                pose.translate(0.0D, 0.0D, -crane.posLeft() - crane.spanRight());
            }
            case 180 -> {
                girderSpan = crane.spanFront() + crane.spanBack() + 1;
                pose.translate(crane.posFront() - crane.spanFront(), 0.0D, 0.0D);
            }
            default -> {
                girderSpan = crane.spanLeft() + crane.spanRight() + 1;
                pose.translate(0.0D, 0.0D, -crane.posLeft() + crane.spanLeft());
            }
        }
        pose.mulPose(Axis.YP.rotationDegrees(rotation));

        // The rig repeats Girder (span) and Tube (height) at fixed offsets, so a mesh per
        // (span, height) replaces the loops. The first size met is baked on the next client tick;
        // until then, and for every other size, the loops below run unchanged.
        int span = girderSpan;
        int height = crane.craneHeight() - 6;
        RenderType rigType = RbmkColumnModels.type(RbmkColumnModels.CRANE_TEX);
        String girdersKey = "crane.girders:" + span;
        String bodyKey = "crane.body:" + height;
        boolean rigMesh = RbmkStaticMeshes.ready(girdersKey, bodyKey);
        if (!rigMesh) {
            RbmkStaticMeshes.request(girdersKey, builder -> {
                for (int i = 0; i < span; i++) {
                    builder.append(RbmkColumnModels.CRANE, "Girder", -i, 0.0F, 0.0F);
                }
            });
            RbmkStaticMeshes.request(bodyKey, builder -> {
                builder.append(RbmkColumnModels.CRANE, "Main", 0.0F, 0.0F, 0.0F);
                for (int i = 0; i < height; i++) {
                    builder.append(RbmkColumnModels.CRANE, "Tube", 0.0F, i, 0.0F);
                }
                builder.append(RbmkColumnModels.CRANE, "Carriage", 0.0F, height - 1, 0.0F);
            });
        }

        if (rigMesh) {
            RbmkStaticMeshes.draw(girdersKey, pose.last(), rigType,
                light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            for (int i = 0; i < span; i++) {
                RbmkColumnModels.CRANE.render("Girder", pose, vc, light, overlay);
                pose.translate(-1.0D, 0.0D, 0.0D);
            }
        }
        pose.popPose();

        if (rigMesh) {
            RbmkStaticMeshes.draw(bodyKey, pose.last(), rigType,
                light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            RbmkColumnModels.CRANE.render("Main", pose, vc, light, overlay);

            pose.pushPose();
            for (int i = 0; i < height; i++) {
                RbmkColumnModels.CRANE.render("Tube", pose, vc, light, overlay);
                pose.translate(0.0D, 1.0D, 0.0D);
            }
            pose.translate(0.0D, -1.0D, 0.0D);
            RbmkColumnModels.CRANE.render("Carriage", pose, vc, light, overlay);
            pose.popPose();
        }

        pose.translate(0.0D, -3.25D * (1.0D - crane.progress()), 0.0D);
        RbmkColumnModels.CRANE.render("Lift", pose, vc, light, overlay);
        pose.popPose();
    }

    private static float[] cellColor(RbmkConsoleColumnType type, float heat, float level,
                                     int color) {
        float[] out = {0.02F, 0.03F, 0.03F};
        switch (type) {
            case FUEL, FUEL_SIM -> {
                float f = clamp01(heat / 1_000.0F);
                out[0] = 0.25F + 0.75F * f;
                out[1] = 0.75F * (1.0F - f) + 0.10F;
                out[2] = type == RbmkConsoleColumnType.FUEL_SIM ? 0.20F : 0.08F;
            }
            case CONTROL, CONTROL_AUTO -> {
                float l = clamp01(level);
                out[0] = 0.15F + 0.35F * l;
                out[1] = 0.35F + 0.45F * (1.0F - l);
                out[2] = 0.85F;
            }
            case BOILER -> {
                out[0] = 0.20F; out[1] = 0.40F; out[2] = 0.90F;
            }
            case MODERATOR -> {
                out[0] = 0.36F; out[1] = 0.36F; out[2] = 0.36F;
            }
            case ABSORBER -> {
                out[0] = 0.36F; out[1] = 0.10F; out[2] = 0.46F;
            }
            case REFLECTOR -> {
                out[0] = 0.62F; out[1] = 0.62F; out[2] = 0.56F;
            }
            case OUTGASSER -> {
                out[0] = 0.80F; out[1] = 0.72F; out[2] = 0.10F;
            }
            case STORAGE -> {
                out[0] = 0.46F; out[1] = 0.30F; out[2] = 0.15F;
            }
            case COOLER, HEATEX -> {
                out[0] = 0.10F; out[1] = 0.60F; out[2] = 0.70F;
            }
            case BREEDER -> {
                out[0] = 0.50F; out[1] = 0.20F; out[2] = 0.55F;
            }
            default -> {
                out[0] = 0.08F; out[1] = 0.08F; out[2] = 0.09F;
            }
        }
        return out;
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    // --- helpers -------------------------------------------------------------------------------

    private static void text(PoseStack pose, MultiBufferSource buffers, String line,
                             float x, float y, float scale, int color, int light) {
        Font font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(x, y, 0.512F);
        pose.scale(scale, -scale, scale);
        font.drawInBatch(line, 0.0F, 0.0F, color, false, pose.last().pose(), buffers,
            Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }

    /** Old panel label scale: clamp to 1/80 block, or shrink wide labels to fit. */
    private static float labelScale(String label, float maxWidth) {
        Font font = Minecraft.getInstance().font;
        return Math.min(0.0125F, maxWidth / Math.max(font.width(label), 1));
    }

    /**
     * Old label text: translate, scale and turn 90 degrees so the glyphs face the panel front
     * (local +X, matching the OBJ models).
     */
    private static void panelText(PoseStack pose, MultiBufferSource buffers, String line,
                                  double x, double y, double z, float scale, int color,
                                  int light, boolean centered) {
        panelTextAligned(pose, buffers, line, x, y, z, scale, color, light,
            centered ? 0 : -1);
    }

    /** {@code align}: -1 left, 0 centred, 1 right. */
    private static void panelTextAligned(PoseStack pose, MultiBufferSource buffers,
                                         String line, double x, double y, double z,
                                         float scale, int color, int light, int align) {
        Font font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        float drawX = align == 0 ? -font.width(line) / 2.0F
            : align > 0 ? -font.width(line) : 0.0F;
        font.drawInBatch(line, drawX, -font.lineHeight / 2.0F, color, false,
            pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }

    /** Old {@code BobMathUtil.getShortNumber}: 1.5k / 2.0M style formatting. */
    private static String shortNumber(long value) {
        double result;
        String suffix;
        long abs = Math.abs(value);
        if (abs >= 1.0E18D) {
            result = value / 1.0E18D;
            suffix = "E";
        } else if (abs >= 1.0E15D) {
            result = value / 1.0E15D;
            suffix = "P";
        } else if (abs >= 1.0E12D) {
            result = value / 1.0E12D;
            suffix = "T";
        } else if (abs >= 1.0E9D) {
            result = value / 1.0E9D;
            suffix = "G";
        } else if (abs >= 1.0E6D) {
            result = value / 1.0E6D;
            suffix = "M";
        } else if (abs >= 1.0E3D) {
            result = value / 1.0E3D;
            suffix = "k";
        } else {
            return Long.toString(value);
        }
        if (result <= -100.0D) {
            result = Math.round(result * 10.0D) / 10.0D;
        } else {
            result = Math.round(result * 100.0D) / 100.0D;
        }
        return result + suffix;
    }

    /** Quad with explicit per-corner UVs, used by the numitron digit sheet. */
    private static void quadUV(VertexConsumer vc, Matrix4f matrix,
                               float[] p0, float[] p1, float[] p2, float[] p3,
                               float u0, float v0, float u1, float v1,
                               float u2, float v2, float u3, float v3,
                               int light, int overlay) {
        vc.vertex(matrix, p0[0], p0[1], p0[2]).color(1.0F, 1.0F, 1.0F, 1.0F)
            .uv(u0, v0).overlayCoords(overlay).uv2(light).normal(1.0F, 0.0F, 0.0F)
            .endVertex();
        vc.vertex(matrix, p1[0], p1[1], p1[2]).color(1.0F, 1.0F, 1.0F, 1.0F)
            .uv(u1, v1).overlayCoords(overlay).uv2(light).normal(1.0F, 0.0F, 0.0F)
            .endVertex();
        vc.vertex(matrix, p2[0], p2[1], p2[2]).color(1.0F, 1.0F, 1.0F, 1.0F)
            .uv(u2, v2).overlayCoords(overlay).uv2(light).normal(1.0F, 0.0F, 0.0F)
            .endVertex();
        vc.vertex(matrix, p3[0], p3[1], p3[2]).color(1.0F, 1.0F, 1.0F, 1.0F)
            .uv(u3, v3).overlayCoords(overlay).uv2(light).normal(1.0F, 0.0F, 0.0F)
            .endVertex();
    }

    /** A line in the panel's Y/Z plane, expanded to a thin quad. */
    private static void panelLine(VertexConsumer vc, Matrix4f matrix,
                                  float x, float y0, float z0, float x1, float y1, float z1,
                                  float width, float r, float g, float b, int overlay) {
        float dy = y1 - y0;
        float dz = z1 - z0;
        float length = (float) Math.sqrt(dy * dy + dz * dz);
        if (length < 1.0E-5F) return;
        float py = -dz / length * width;
        float pz = dy / length * width;
        int light = LightTexture.FULL_BRIGHT;
        vertex(vc, matrix, x1, y1 + py, z1 + pz, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F,
            r, g, b, light, overlay);
        vertex(vc, matrix, x1, y1 - py, z1 - pz, 1.0F, 0.0F, 1.0F, 0.0F, 0.0F,
            r, g, b, light, overlay);
        vertex(vc, matrix, x, y0 - py, z0 - pz, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F,
            r, g, b, light, overlay);
        vertex(vc, matrix, x, y0 + py, z0 + pz, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F,
            r, g, b, light, overlay);
    }

    private static void box(VertexConsumer vc, Matrix4f matrix,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            float r, float g, float b, int light, int overlay) {
        // Bottom / top.
        face(vc, matrix, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0,
            0.0F, -1.0F, 0.0F, r, g, b, light, overlay);
        face(vc, matrix, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1,
            0.0F, 1.0F, 0.0F, r, g, b, light, overlay);
        // Sides.
        face(vc, matrix, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0,
            0.0F, 0.0F, -1.0F, r, g, b, light, overlay);
        face(vc, matrix, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1,
            0.0F, 0.0F, 1.0F, r, g, b, light, overlay);
        face(vc, matrix, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1,
            -1.0F, 0.0F, 0.0F, r, g, b, light, overlay);
        face(vc, matrix, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0,
            1.0F, 0.0F, 0.0F, r, g, b, light, overlay);
    }

    private static void face(VertexConsumer vc, Matrix4f matrix,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float nx, float ny, float nz,
                             float r, float g, float b, int light, int overlay) {
        vertex(vc, matrix, ax, ay, az, 0.0F, 0.0F, nx, ny, nz, r, g, b, light, overlay);
        vertex(vc, matrix, bx, by, bz, 1.0F, 0.0F, nx, ny, nz, r, g, b, light, overlay);
        vertex(vc, matrix, cx, cy, cz, 1.0F, 1.0F, nx, ny, nz, r, g, b, light, overlay);
        vertex(vc, matrix, dx, dy, dz, 0.0F, 1.0F, nx, ny, nz, r, g, b, light, overlay);
    }

    private static void vertex(VertexConsumer vc, Matrix4f matrix, float x, float y, float z,
                               float u, float v, float nx, float ny, float nz,
                               float r, float g, float b, int light, int overlay) {
        vc.vertex(matrix, x, y, z)
            .color(r, g, b, 1.0F)
            .uv(u, v)
            .overlayCoords(overlay)
            .uv2(light)
            .normal(nx, ny, nz)
            .endVertex();
    }
}
