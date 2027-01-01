package com.fireflytech.core.client.machine;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.RenderTypeGroup;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import net.minecraftforge.client.model.obj.ObjLoader;
import net.minecraftforge.client.model.obj.ObjModel;
import net.minecraftforge.client.model.obj.ObjTokenizer;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.api.render.MaterialSpec;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Unified static geometry: either one whole OBJ (small/footprint machines), per-cell slices
 * (large machines), or a grouped whole OBJ whose static groups stay chunk-baked and whose
 * animated groups are baked separately for the BER.
 */
public final class StaticMachineGeometry implements IUnbakedGeometry<StaticMachineGeometry> {

    /**
     * Grouped model data. Either {@code objText} is present (runtime filtering fallback) or the
     * pre-split {@code staticModel}/{@code groupModels} locations are used (R2.3 asset pipeline).
     */
    record GroupedSpec(@Nullable String objText, @Nullable ResourceLocation staticModel,
                       Map<String, ResourceLocation> groupModels, ObjModel.ModelSettings settings,
                       List<String> staticGroups, List<String> animatedGroups,
                       List<MaterialSpec> materials) {}

    private final ObjModel whole;
    private final Map<BlockPos, ObjModel.ModelSettings> slices;
    private final GroupedSpec grouped;

    StaticMachineGeometry(ObjModel whole) {
        this.whole = whole;
        this.slices = null;
        this.grouped = null;
    }

    StaticMachineGeometry(Map<BlockPos, ObjModel.ModelSettings> slices) {
        this.whole = null;
        this.slices = slices;
        this.grouped = null;
    }

    StaticMachineGeometry(GroupedSpec grouped) {
        this.whole = null;
        this.slices = null;
        this.grouped = grouped;
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                           Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState,
                           ItemOverrides overrides, ResourceLocation modelLocation) {
        if (grouped != null) {
            return bakeGrouped(context, baker, spriteGetter, modelState, overrides, modelLocation);
        }
        if (whole != null) {
            return whole.bake(context, baker, spriteGetter, modelState, overrides, modelLocation);
        }
        TextureAtlasSprite particle = spriteGetter.apply(context.getMaterial("particle"));
        MultiblockSliceBakedModel model = new MultiblockSliceBakedModel(slices, particle, context,
            baker, spriteGetter, modelState, overrides, modelLocation,
            context.useAmbientOcclusion(), context.useBlockLight(), context.isGui3d(),
            context.getTransforms());
        model.warm(BlockPos.ZERO);
        return model;
    }

    private BakedModel bakeGrouped(IGeometryBakingContext context, ModelBaker baker,
                                   Function<Material, TextureAtlasSprite> spriteGetter,
                                   ModelState modelState, ItemOverrides overrides,
                                   ResourceLocation modelLocation) {
        long start = System.nanoTime();
        BakedModel staticModel = null;
        if (!grouped.staticGroups().isEmpty()) {
            staticModel = grouped.staticModel() != null
                ? bakePreSplit(grouped.staticModel(), context, baker, spriteGetter, modelState,
                    overrides, modelLocation)
                : bakeGroups(context, baker, spriteGetter, modelState, overrides, modelLocation,
                    new LinkedHashSet<>(grouped.staticGroups()));
        }
        Map<String, BakedModel> groups = new LinkedHashMap<>();
        for (String group : grouped.animatedGroups()) {
            ResourceLocation preSplit = grouped.groupModels().get(group);
            BakedModel model = preSplit != null
                ? bakePreSplit(preSplit, context, baker, spriteGetter, modelState, overrides,
                    modelLocation)
                : bakeGroups(context, baker, spriteGetter, modelState, overrides, modelLocation,
                    Set.of(group));
            if (model != null) groups.put(group, model);
        }
        TextureAtlasSprite particle = spriteGetter.apply(context.getMaterial("particle"));
        RenderType fallback = fallbackRenderType(context);
        net.minecraftforge.client.ChunkRenderTypeSet renderTypes =
            net.minecraftforge.client.ChunkRenderTypeSet.of(fallback);
        if (staticModel != null && !grouped.materials().isEmpty()) {
            Wrapped wrapped = wrapMaterials(staticModel, context, spriteGetter, fallback);
            staticModel = wrapped.model();
            renderTypes = wrapped.renderTypes();
        }
        FireFlyTechCore.LOGGER.debug("Baked grouped model {} in {} ms (static={}, groups={})",
            modelLocation, (System.nanoTime() - start) / 1_000_000.0D,
            grouped.staticGroups(), groups.keySet());
        return new GroupedBakedModel(staticModel, groups, particle,
            context.useAmbientOcclusion(), context.useBlockLight(), context.isGui3d(),
            context.getTransforms(), overrides, renderTypes);
    }

    private record Wrapped(BakedModel model, net.minecraftforge.client.ChunkRenderTypeSet renderTypes) {}

    private static RenderType fallbackRenderType(IGeometryBakingContext context) {
        ResourceLocation hint = context.getRenderTypeHint();
        RenderTypeGroup group = hint != null ? context.getRenderType(hint) : RenderTypeGroup.EMPTY;
        return chunkSafe(group.block() != null ? group.block() : RenderType.solid());
    }

    /**
     * Chunk render types are a fixed vanilla set; a custom BER-only RenderType (e.g. our
     * CUTOUT_NO_CULL) in a ChunkRenderTypeSet makes model bake fail and the machine disappear.
     * Static materials therefore only use the chunk-safe built-ins; no-cull stays BER-only.
     */
    private static RenderType chunkSafe(RenderType type) {
        if (type == RenderType.solid() || type == RenderType.cutout()
            || type == RenderType.cutoutMipped() || type == RenderType.translucent()) {
            return type;
        }
        return RenderType.cutout();
    }

    private Wrapped wrapMaterials(BakedModel delegate, IGeometryBakingContext context,
                                  Function<Material, TextureAtlasSprite> spriteGetter,
                                  RenderType fallback) {
        Map<TextureAtlasSprite, RenderType> spriteTypes = new LinkedHashMap<>();
        Set<RenderType> types = new LinkedHashSet<>();
        types.add(fallback);
        for (MaterialSpec material : grouped.materials()) {
            try {
                RenderType type = resolveMaterialType(context, material, fallback);
                TextureAtlasSprite sprite = spriteGetter.apply(
                    new Material(TextureAtlas.LOCATION_BLOCKS, material.texture()));
                spriteTypes.put(sprite, type);
                types.add(type);
            } catch (Exception e) {
                FireFlyTechCore.LOGGER.warn("Cannot resolve material {} for {}: {}",
                    material.name(), material.texture(), e.toString());
            }
        }
        MaterialRenderTypeBakedModel model =
            new MaterialRenderTypeBakedModel(delegate, spriteTypes, fallback);
        return new Wrapped(model, net.minecraftforge.client.ChunkRenderTypeSet.of(types));
    }

    private static RenderType resolveMaterialType(IGeometryBakingContext context,
                                                  MaterialSpec material, RenderType fallback) {
        RenderType type = fallback;
        ResourceLocation id = material.renderType();
        if (id != null) {
            type = switch (id.toString()) {
                case "minecraft:solid" -> RenderType.solid();
                case "minecraft:cutout" -> RenderType.cutout();
                case "minecraft:cutout_mipped" -> RenderType.cutoutMipped();
                case "minecraft:translucent" -> RenderType.translucent();
                default -> fallback;
            };
        }
        // cull=false is BER-only; the static chunk path cannot host a custom RenderType.
        return chunkSafe(type);
    }

    @Nullable
    private BakedModel bakePreSplit(ResourceLocation location, IGeometryBakingContext context,
                                    ModelBaker baker,
                                    Function<Material, TextureAtlasSprite> spriteGetter,
                                    ModelState modelState, ItemOverrides overrides,
                                    ResourceLocation modelLocation) {
        ObjModel.ModelSettings base = grouped.settings();
        ObjModel.ModelSettings settings = new ObjModel.ModelSettings(location,
            base.automaticCulling(), base.shadeQuads(), base.flipV(), base.emissiveAmbient(),
            base.mtlOverride());
        try {
            ObjModel obj = ObjLoader.INSTANCE.loadModel(settings);
            return obj.bake(context, baker, spriteGetter, modelState, overrides, modelLocation);
        } catch (Exception e) {
            FireFlyTechCore.LOGGER.error("Failed to bake pre-split model {}", location, e);
            return null;
        }
    }

    @Nullable
    private BakedModel bakeGroups(IGeometryBakingContext context, ModelBaker baker,
                                  Function<Material, TextureAtlasSprite> spriteGetter,
                                  ModelState modelState, ItemOverrides overrides,
                                  ResourceLocation modelLocation, Set<String> groups) {
        if (grouped.objText() == null) return null;
        String filtered = filterObj(grouped.objText(), groups);
        if (filtered.isBlank()) {
            FireFlyTechCore.LOGGER.warn("No OBJ geometry for groups {} of {}", groups, modelLocation);
            return null;
        }
        try (ObjTokenizer tokenizer = new ObjTokenizer(
            new ByteArrayInputStream(filtered.getBytes(StandardCharsets.UTF_8)))) {
            ObjModel obj = ObjModel.parse(tokenizer, grouped.settings());
            return obj.bake(context, baker, spriteGetter, modelState, overrides, modelLocation);
        } catch (Exception e) {
            FireFlyTechCore.LOGGER.error("Failed to bake groups {} of {}", groups, modelLocation, e);
            return null;
        }
    }

    /** Keep all positions/UVs/normals; keep usemtl + faces belonging to the requested groups. */
    static String filterObj(String text, Set<String> groups) {
        StringBuilder out = new StringBuilder(text.length() / 2);
        String currentGroup = null;
        String currentMaterial = null;
        String lastMaterial = null;
        for (String line : text.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("o ") || trimmed.startsWith("g ")) {
                currentGroup = trimmed.substring(2).trim();
            } else if (trimmed.startsWith("v ") || trimmed.startsWith("vt ")
                || trimmed.startsWith("vn ")) {
                out.append(line).append('\n');
            } else if (trimmed.startsWith("usemtl ")) {
                currentMaterial = trimmed.substring(7).trim();
            } else if (trimmed.startsWith("f ")) {
                if (currentGroup != null && groups.contains(currentGroup)) {
                    if (currentMaterial != null && !currentMaterial.equals(lastMaterial)) {
                        out.append("usemtl ").append(currentMaterial).append('\n');
                        lastMaterial = currentMaterial;
                    }
                    out.append(line).append('\n');
                }
            }
        }
        return out.toString();
    }
}
