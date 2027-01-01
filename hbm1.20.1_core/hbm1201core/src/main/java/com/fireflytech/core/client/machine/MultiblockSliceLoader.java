package com.fireflytech.core.client.machine;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.obj.ObjModel;
import com.fireflytech.core.FireFlyTechCore;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Generic {@code "loader": "fireflytechcore:slice"} for sliced large machines.
 *
 * <p>JSON fields:
 * <ul>
 *   <li>{@code machine} (required): machine id; manifest is looked up as {@code namespace:machine};</li>
 *   <li>{@code namespace} (required for addons; omitted first-party models default to
 *       {@code hbm1201machine} with a deprecation warning);</li>
 *   <li>{@code slices} (optional): OBJ directory, default {@code models/machines/slices/<machine>};</li>
 *   <li>{@code mtl} (optional): full MTL resource location, default {@code <namespace>:<slices>/shared.mtl};</li>
 *   <li>{@code flip_v}/{@code emissive_ambient} as before.</li>
 * </ul>
 *
 * <p>The manifest is registered by content modules/addons via {@link SliceManifestRegistry} during
 * client setup, so core never references a content registry.
 */
public final class MultiblockSliceLoader implements IGeometryLoader<MultiblockSliceGeometry> {

    public static final MultiblockSliceLoader INSTANCE = new MultiblockSliceLoader();

    /** First-party models may omit namespace during the R0/R1 migration; warn once per machine. */
    private static final Set<String> NAMESPACE_WARNED = ConcurrentHashMap.newKeySet();

    private MultiblockSliceLoader() {
    }

    @Override
    public MultiblockSliceGeometry read(JsonObject json, JsonDeserializationContext ctx) {
        String machine = GsonHelper.getAsString(json, "machine");
        String namespace = resolveNamespace(json, machine);
        return new MultiblockSliceGeometry(sliceSettings(json, machine, namespace));
    }

    /** Shared by {@link StaticMachineLoader}; cache the warning so a reload does not spam. */
    static String resolveNamespace(JsonObject json, String machine) {
        if (json.has("namespace")) {
            return GsonHelper.getAsString(json, "namespace");
        }
        if (NAMESPACE_WARNED.add(machine)) {
            FireFlyTechCore.LOGGER.warn(
                "Machine model '{}' omits 'namespace'; defaulting to hbm1201machine is deprecated. "
                    + "Add \"namespace\": \"hbm1201machine\" (required for addons).", machine);
        }
        return "hbm1201machine";
    }

    /** {@code machine} + {@code namespace} -> per-cell OBJ settings from the registered manifest. */
    static Map<BlockPos, ObjModel.ModelSettings> sliceSettings(JsonObject json, String machine,
                                                               String namespace) {
        String base = GsonHelper.getAsString(json, "slices", "models/machines/slices/" + machine);
        boolean flipV = GsonHelper.getAsBoolean(json, "flip_v", true);
        boolean emissiveAmbient = GsonHelper.getAsBoolean(json, "emissive_ambient", false);

        ResourceLocation machineId = new ResourceLocation(namespace, machine);
        List<BlockPos> cells = SliceManifestRegistry.get(machineId);
        if (cells == null) {
            throw new JsonParseException("Slice loader has no manifest for '" + machineId + "'");
        }

        String mtl = json.has("mtl")
            ? GsonHelper.getAsString(json, "mtl")
            : namespace + ":" + base + "/shared.mtl";

        Map<BlockPos, ObjModel.ModelSettings> slices = new LinkedHashMap<>();
        for (BlockPos cell : cells) {
            String name = cell.getX() + "_" + cell.getY() + "_" + cell.getZ();
            ObjModel.ModelSettings settings = new ObjModel.ModelSettings(
                new ResourceLocation(namespace, base + "/" + name + ".obj"),
                true,           // automaticCulling — cull interior faces against neighbouring slices
                true,           // shadeQuads
                flipV,
                emissiveAmbient,
                mtl);
            slices.put(cell, settings);
        }
        return slices;
    }
}
