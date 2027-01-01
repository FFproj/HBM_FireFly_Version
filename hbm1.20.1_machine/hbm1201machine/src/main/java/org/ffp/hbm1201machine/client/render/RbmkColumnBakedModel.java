package org.ffp.hbm1201machine.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Wraps the fuel channel's baked cube model and adds the old {@code Cap}/{@code Inner} geometry
 * as extra quads. Those groups never change, so baking them into the chunk mesh removes the
 * per-frame block-entity cost; the quads are emitted from the {@code null} pass so they are not
 * face-culled by the neighbouring columns.
 *
 * <p>The sprites are resolved lazily from the stitched block atlas on the first chunk build: the
 * old top/inner textures are not referenced by any block model, so a model-bake-time lookup
 * cannot see them.</p>
 *
 * <p>The old {@code Cap} group is two identical grates, one at each end of the block. The
 * downward one is always coincident with the top grate of the block below (or hidden by the
 * floor), so it is skipped here: the visible top surface is unchanged and each channel block
 * carries 27 instead of 54 cap quads. That matters because every block in a stack bakes its own
 * copy and a large reactor rebuilds tens of thousands of quads on every chunk update.</p>
 */
final class RbmkColumnBakedModel implements BakedModel {

    private final BakedModel base;
    private final PanelObj model;
    private final ResourceLocation topSprite;
    private final ResourceLocation innerSprite;
    private volatile List<BakedQuad> extra;
    /** Per-state merged quad list: every cell of a large reactor rebuilds on chunk updates. */
    private final java.util.Map<BlockState, List<BakedQuad>> merged =
        new java.util.concurrent.ConcurrentHashMap<>();

    RbmkColumnBakedModel(BakedModel base, PanelObj model, ResourceLocation topSprite,
                         ResourceLocation innerSprite) {
        this.base = base;
        this.model = model;
        this.topSprite = topSprite;
        this.innerSprite = innerSprite;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                    RandomSource rand) {
        List<BakedQuad> baseQuads = base.getQuads(state, side, rand);
        if (side != null) return baseQuads;
        if (!org.ffp.hbm1201machine.common.config.RbmkClientConfig.COLUMN_GEOMETRY.get()) {
            return baseQuads;
        }
        if (state != null) {
            List<BakedQuad> cached = merged.get(state);
            if (cached != null) return cached;
        }
        List<BakedQuad> extras = extra();
        List<BakedQuad> result;
        if (extras.isEmpty()) {
            result = baseQuads;
        } else if (baseQuads.isEmpty()) {
            result = extras;
        } else {
            List<BakedQuad> all = new ArrayList<>(baseQuads.size() + extras.size());
            all.addAll(baseQuads);
            all.addAll(extras);
            result = List.copyOf(all);
        }
        if (state != null) merged.put(state, result);
        return result;
    }

    /**
     * Chunk-build path: the block entity reports whether another column sits above, and interior
     * cells skip the baked cap/inner quads entirely. A 16x16x4 reactor therefore bakes a quarter
     * of the previous static geometry; the cell above hides those faces anyway.
     */
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                    RandomSource rand,
                                    net.minecraftforge.client.model.data.ModelData data,
                                    @Nullable net.minecraft.client.renderer.RenderType renderType) {
        if (side != null || state == null) return base.getQuads(state, side, rand);
        if (!org.ffp.hbm1201machine.common.config.RbmkClientConfig.COLUMN_GEOMETRY.get()) {
            return base.getQuads(state, side, rand);
        }
        if (data != null) {
            Boolean top = data.get(
                org.ffp.hbm1201machine.common.rbmk.RbmkColumnBlockEntity.TOP_MODEL);
            if (top != null && !top) return base.getQuads(state, side, rand);
        }
        return getQuads(state, side, rand);
    }

    private List<BakedQuad> extra() {
        List<BakedQuad> built = this.extra;
        if (built != null) return built;
        synchronized (this) {
            if (this.extra == null) {
                var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
                TextureAtlasSprite top = atlas.apply(topSprite);
                TextureAtlasSprite inner = atlas.apply(innerSprite);
                List<BakedQuad> quads = new ArrayList<>();
                quads.addAll(buildQuads(model, "Cap", top, true));
                quads.addAll(buildQuads(model, "Inner", inner));
                this.extra = List.copyOf(quads);
            }
            return this.extra;
        }
    }

    /** Direct light keeps the old flat look and avoids AO seams on the arbitrary cap quads. */
    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }

    @Override
    public boolean isGui3d() {
        return base.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return base.getParticleIcon();
    }

    @Override
    public ItemOverrides getOverrides() {
        return base.getOverrides();
    }

    @Override
    public ItemTransforms getTransforms() {
        return base.getTransforms();
    }

    // --- quad conversion -----------------------------------------------------------------------

    static List<BakedQuad> buildQuads(PanelObj model, String group,
                                      TextureAtlasSprite sprite) {
        return buildQuads(model, group, sprite, false);
    }

    /**
     * Converts one {@link PanelObj} group into block-space quads for {@code sprite}.
     *
     * @param skipDownward drop faces whose exported normal points down; the cap's bottom grate
     *                     sits on the next block's top grate, so it never contributes a pixel
     */
    static List<BakedQuad> buildQuads(PanelObj model, String group,
                                      TextureAtlasSprite sprite, boolean skipDownward) {
        List<BakedQuad> out = new ArrayList<>();
        model.visitQuads(group, (x, y, z, u, v, nx, ny, nz) -> {
            if (skipDownward && ny[0] < -0.5F) return;
            int count = x.length;
            float[] px = new float[4];
            float[] py = new float[4];
            float[] pz = new float[4];
            float[] pu = new float[4];
            float[] pv = new float[4];
            for (int i = 0; i < 4; i++) {
                int corner = Math.min(i, count - 1);
                // PanelObj keeps the old model space (-0.5..0.5 on X/Z); block models are 0..1.
                px[i] = x[corner] + 0.5F;
                py[i] = y[corner];
                pz[i] = z[corner] + 0.5F;
                pu[i] = u[corner];
                pv[i] = v[corner];
            }
            // The old entity renderer used a no-cull type, so make the winding match the
            // exported normal; chunk models cull back faces.
            float ax = px[1] - px[0];
            float ay = py[1] - py[0];
            float az = pz[1] - pz[0];
            float bx = px[2] - px[0];
            float by = py[2] - py[0];
            float bz = pz[2] - pz[0];
            float cx = ay * bz - az * by;
            float cy = az * bx - ax * bz;
            float cz = ax * by - ay * bx;
            if (cx * nx[0] + cy * ny[0] + cz * nz[0] < 0.0F) {
                float tx = px[1]; px[1] = px[3]; px[3] = tx;
                float ty = py[1]; py[1] = py[3]; py[3] = ty;
                float tz = pz[1]; pz[1] = pz[3]; pz[3] = tz;
                float tu = pu[1]; pu[1] = pu[3]; pu[3] = tu;
                float tv = pv[1]; pv[1] = pv[3]; pv[3] = tv;
            }
            int[] data = new int[32];
            for (int i = 0; i < 4; i++) {
                int o = i * 8;
                data[o] = Float.floatToRawIntBits(px[i]);
                data[o + 1] = Float.floatToRawIntBits(py[i]);
                data[o + 2] = Float.floatToRawIntBits(pz[i]);
                data[o + 3] = -1;
                data[o + 4] = Float.floatToRawIntBits(sprite.getU(pu[i]));
                data[o + 5] = Float.floatToRawIntBits(sprite.getV(pv[i]));
            }
            Direction direction = Direction.getNearest(nx[0], ny[0], nz[0]);
            out.add(new BakedQuad(data, -1, direction, sprite, true, false));
        });
        return out;
    }
}
