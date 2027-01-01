package com.fireflytech.core.client.machine;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.RenderTypeGroup;
import net.minecraftforge.client.extensions.IForgeBakedModel;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.obj.ObjLoader;
import net.minecraftforge.client.model.obj.ObjModel;
import com.fireflytech.core.FireFlyTechCore;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Composite baked model of a sliced large machine: renders the slice whose cell matches the part
 * block entity's {@link MachinePartModelData#OFFSET offset}. A missing offset (the master
 * block) falls back to the origin cell {@code (0,0,0)}.
 *
 * <p>Cells are baked lazily, but <b>not</b> on the calling (chunk-build) thread: the first query
 * queues a budgeted client-main-thread bake, returns empty for that frame, then marks each
 * requesting section dirty once via {@link LevelRenderer#setSectionDirty} so the chunk is rebuilt
 * with the real slice. A failed bake is logged once and the cell stays empty. The origin cell is
 * warmed during model baking (one cell per facing variant).
 */
public final class MultiblockSliceBakedModel implements BakedModel, IForgeBakedModel {

    private final Map<BlockPos, ObjModel.ModelSettings> slices;
    private final Map<BlockPos, BakedModel> baked = new ConcurrentHashMap<>();
    /** Packed {@link SectionPos} keys waiting for a cell's bake; each section is dirtied once. */
    private final Map<BlockPos, Set<Long>> pendingSections = new ConcurrentHashMap<>();
    private final Set<BlockPos> queued = ConcurrentHashMap.newKeySet();
    /** Cells whose bake failed; never retried for this model instance. */
    private final Set<BlockPos> failed = ConcurrentHashMap.newKeySet();

    // Bake parameters captured from MultiblockSliceGeometry.bake(), reused to bake each slice lazily.
    private final IGeometryBakingContext context;
    private final ModelBaker baker;
    private final Function<Material, TextureAtlasSprite> spriteGetter;
    private final ModelState modelState;
    private final ItemOverrides overrides;
    private final ResourceLocation modelLocation;

    private final TextureAtlasSprite particle;
    private final boolean ao;
    private final boolean blockLight;
    private final boolean gui3d;
    private final ItemTransforms transforms;
    /** Chunk render layer from the model JSON's {@code render_type} hint (solid when absent). */
    private final ChunkRenderTypeSet renderTypes;

    MultiblockSliceBakedModel(Map<BlockPos, ObjModel.ModelSettings> slices, TextureAtlasSprite particle,
                              IGeometryBakingContext context, ModelBaker baker,
                              Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState,
                              ItemOverrides overrides, ResourceLocation modelLocation,
                              boolean ao, boolean blockLight, boolean gui3d, ItemTransforms transforms) {
        this.slices = slices;
        this.particle = particle;
        this.context = context;
        this.baker = baker;
        this.spriteGetter = spriteGetter;
        this.modelState = modelState;
        this.overrides = overrides;
        this.modelLocation = modelLocation;
        this.ao = ao;
        this.blockLight = blockLight;
        this.gui3d = gui3d;
        this.transforms = transforms;

        // Same contract as SimpleUnbakedGeometry (used by forge:obj): honour "render_type" from the
        // model JSON so cutout (discard transparent padding) and translucent (glass) work per machine.
        ResourceLocation hint = context.getRenderTypeHint();
        RenderTypeGroup group = hint != null ? context.getRenderType(hint) : RenderTypeGroup.EMPTY;
        this.renderTypes = group.block() != null
            ? ChunkRenderTypeSet.of(group.block())
            : ChunkRenderTypeSet.of(RenderType.solid());
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        return renderTypes;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
        return List.of();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand,
                                    @NotNull ModelData data, @Nullable RenderType renderType) {
        BlockPos offset = data.get(MachinePartModelData.OFFSET);
        if (offset == null) {
            offset = BlockPos.ZERO; // the master block renders its own origin cell
        }
        if (!slices.containsKey(offset)) return List.of(); // non-render collision cell
        if (failed.contains(offset)) return List.of();    // bad model: stay empty, do not loop
        BakedModel slice = baked.get(offset);
        if (slice == null) {
            BlockPos pos = data.get(MachinePartModelData.POS);
            if (pos == null) {
                // No world position to mark dirty; origin is warmed at bake time, so this should
                // only be a part whose client ModelData has not arrived yet. Never bake on the
                // chunk-build thread — return empty until the update triggers a rebuild.
                return List.of();
            }
            queueBake(offset, pos);
            return List.of();
        }
        return slice.getQuads(state, side, rand);
    }

    /** Bake the origin cell during model loading (the master block has no world-position data). */
    void warm(BlockPos cell) {
        if (baked.containsKey(cell) || failed.contains(cell) || !slices.containsKey(cell)) return;
        try {
            BakedModel model = bakeSlice(cell);
            if (model != null) baked.putIfAbsent(cell, model);
            else markFailed(cell, null);
        } catch (Throwable throwable) {
            markFailed(cell, throwable);
        }
    }

    private void queueBake(BlockPos cell, BlockPos pos) {
        if (failed.contains(cell)) return;
        pendingSections.computeIfAbsent(cell, key -> ConcurrentHashMap.newKeySet())
            .add(SectionPos.asLong(pos));
        if (queued.add(cell)) {
            SliceBakeQueue.enqueue(() -> bakeOnMain(cell));
        }
    }

    /** Client main thread: parse/bake the slice, then dirty each distinct section once. */
    private void bakeOnMain(BlockPos cell) {
        // Remove the queued marker before draining pending work: a chunk thread that asks for this
        // cell during the bake must be able to enqueue a follow-up pass.
        queued.remove(cell);
        if (failed.contains(cell)) {
            pendingSections.remove(cell);
            return;
        }
        if (!baked.containsKey(cell)) {
            try {
                BakedModel model = bakeSlice(cell);
                if (model == null) {
                    markFailed(cell, null);
                    pendingSections.remove(cell);
                    return;
                }
                baked.put(cell, model);
            } catch (Throwable throwable) {
                markFailed(cell, throwable);
                pendingSections.remove(cell);
                return;
            }
        }
        Set<Long> sections;
        while ((sections = pendingSections.remove(cell)) != null && !sections.isEmpty()) {
            LevelRenderer renderer = Minecraft.getInstance().levelRenderer;
            for (long section : sections) {
                SliceBakeQueue.dirty(renderer, section);
            }
        }
    }

    private void markFailed(BlockPos cell, @Nullable Throwable throwable) {
        if (!failed.add(cell)) return;
        if (throwable == null) {
            FireFlyTechCore.LOGGER.error("Slice cell {} of {} produced no model; cell will stay empty",
                cell, modelLocation);
        } else {
            FireFlyTechCore.LOGGER.error("Failed to bake slice cell {} of {}; cell will stay empty",
                cell, modelLocation, throwable);
        }
    }

    /** Load (cached) and bake one cell's slice under this variant's rotation. Null for an unknown cell. */
    @Nullable
    private BakedModel bakeSlice(BlockPos cell) {
        ObjModel.ModelSettings settings = slices.get(cell);
        if (settings == null) return null;
        ObjModel obj = ObjLoader.INSTANCE.loadModel(settings);
        return obj.bake(context, baker, spriteGetter, modelState, overrides, modelLocation);
    }

    @Override public boolean useAmbientOcclusion() { return ao; }
    @Override public boolean isGui3d() { return gui3d; }
    @Override public boolean usesBlockLight() { return blockLight; }
    @Override public boolean isCustomRenderer() { return false; }
    @Override public TextureAtlasSprite getParticleIcon() { return particle; }
    @Override public ItemTransforms getTransforms() { return transforms; }
    @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
}
