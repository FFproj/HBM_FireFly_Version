package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.render.MachineRenderState;
import com.fireflytech.core.client.machine.GroupModelProvider;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-fluid tank shell of {@code machine_fluidtank}, the port of the old {@code RenderFluidTank}.
 *
 * <p>The old renderer never drew a liquid volume: it bound
 * {@code textures/models/tank/tank_<NAME>.png} onto the shell's {@code Tank} group itself, using
 * {@code tank_NONE} x fluid tint for foreign fluids and {@code tank_DANGER} for antimatter or
 * highly corrosive ones. 分析/199 §3 route C keeps that model — the {@code Tank} group is no longer
 * chunk-baked, this controller draws it with a direct (non-atlas) texture type picked from the
 * synced render state, so the fluid reads through the opaque housing.
 *
 * <p>The group model is baked against the block atlas, so its quads carry sprite-mapped UVs. They
 * are converted back to raw 0..1 texture coordinates once per baked model
 * ({@link TextureAtlasSprite#getUOffset(float)}) and then drawn with
 * {@link RenderType#entityCutoutNoCull(ResourceLocation)}, which samples the PNG directly.
 */
public final class FluidTankSurfaceController implements AnimationController {

    private static final String GROUP = "Tank";
    private static final String TANK_DIR = "textures/models/tank/";
    private static final ResourceLocation NONE = tankTexture("NONE");
    private static final ResourceLocation DANGER = tankTexture("DANGER");

    /** One RenderType per texture; entity types bind a file, not an atlas sprite. */
    private static final Map<ResourceLocation, RenderType> TYPES = new ConcurrentHashMap<>();
    /** Raw-UV copies of each baked group model; weakly keyed so resource reloads can drop them. */
    private static final Map<BakedModel, List<BakedQuad>> RAW_QUADS =
        Collections.synchronizedMap(new WeakHashMap<>());

    /** fluid id -> shell texture, resolved once per id (texture existence is a resource lookup). */
    private final Map<ResourceLocation, ResourceLocation> surfaces = new ConcurrentHashMap<>();

    @Override
    public void render(AnimationContext context) {
        BlockState state = context.blockEntity().getBlockState();
        BakedModel blockModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        if (!(blockModel instanceof GroupModelProvider provider)) return;
        BakedModel group = provider.groupModel(GROUP);
        if (group == null) return;

        MachineRenderState renderState = context.state();
        ResourceLocation fluidType = renderState.fluidType();
        ResourceLocation texture = surfaceFor(fluidType);

        float red = 1.0F;
        float green = 1.0F;
        float blue = 1.0F;
        if (NONE.equals(texture)) {
            // Old getTextureFromType(): tank_NONE is tinted by the fluid colour; white when empty.
            int color = renderState.fluidColor() & 0xFFFFFF;
            red = ((color >> 16) & 0xFF) / 255.0F;
            green = ((color >> 8) & 0xFF) / 255.0F;
            blue = (color & 0xFF) / 255.0F;
        }

        VertexConsumer consumer = context.buffers().getBuffer(TYPES.computeIfAbsent(
            texture, RenderType::entityCutoutNoCull));
        PoseStack.Pose pose = context.pose().last();
        for (BakedQuad quad : rawQuads(group, state)) {
            consumer.putBulkData(pose, quad, red, green, blue, 1.0F,
                context.packedLight(), context.overlay(), true);
        }
    }

    // ------------------------------------------------------------------ texture choice

    private ResourceLocation surfaceFor(@Nullable ResourceLocation fluidType) {
        if (fluidType == null) return NONE;
        ResourceLocation known = surfaces.get(fluidType);
        return known != null ? known : surfaces.computeIfAbsent(fluidType,
            FluidTankSurfaceController::resolve);
    }

    /** Mirrors the old {@code RenderFluidTank.getTextureFromType}: DANGER, named sheet, NONE. */
    private static ResourceLocation resolve(ResourceLocation fluidType) {
        Fluid fluid = ForgeRegistries.FLUIDS.getValue(fluidType);
        FluidInfo info = FluidTraits.get(ResourceFluids.idOf(fluid));
        if (info == null) return NONE;
        if (info.has(FluidInfo.ANTIMATTER) || info.corrosiveRating() > 50) return DANGER;
        ResourceLocation texture = tankTexture(info.name());
        // 30 legacy fluids have no sheet of their own; the old mod bound a missing texture there.
        return exists(texture) ? texture : NONE;
    }

    private static boolean exists(ResourceLocation texture) {
        return Minecraft.getInstance().getResourceManager().getResource(texture).isPresent();
    }

    private static ResourceLocation tankTexture(String name) {
        return new ResourceLocation(Hbm1201machine.MODID,
            TANK_DIR + "tank_" + name.toLowerCase(Locale.ROOT) + ".png");
    }

    // -------------------------------------------------------------------- group geometry

    private static List<BakedQuad> rawQuads(BakedModel model, BlockState state) {
        List<BakedQuad> cached = RAW_QUADS.get(model);
        if (cached != null) return cached;
        List<BakedQuad> out = new ArrayList<>();
        collect(model, state, null, out);
        for (Direction direction : Direction.values()) collect(model, state, direction, out);
        List<BakedQuad> result = List.copyOf(out);
        RAW_QUADS.put(model, result);
        return result;
    }

    private static void collect(BakedModel model, BlockState state, @Nullable Direction side,
                                List<BakedQuad> out) {
        RandomSource random = RandomSource.create(42L);
        for (BakedQuad quad : model.getQuads(state, side, random, ModelData.EMPTY,
            RenderType.cutout())) {
            out.add(unmap(quad));
        }
    }

    /** Atlas-sprite UV -> raw texture UV, so a file-bound RenderType samples the same texels. */
    private static BakedQuad unmap(BakedQuad quad) {
        TextureAtlasSprite sprite = quad.getSprite();
        int[] vertices = quad.getVertices().clone();
        if (sprite != null) {
            for (int base = 0; base + 7 < vertices.length; base += 8) {
                vertices[base + 4] = Float.floatToRawIntBits(
                    sprite.getUOffset(Float.intBitsToFloat(vertices[base + 4])) / 16.0F);
                vertices[base + 5] = Float.floatToRawIntBits(
                    sprite.getVOffset(Float.intBitsToFloat(vertices[base + 5])) / 16.0F);
            }
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), sprite,
            quad.isShade(), quad.hasAmbientOcclusion());
    }
}
