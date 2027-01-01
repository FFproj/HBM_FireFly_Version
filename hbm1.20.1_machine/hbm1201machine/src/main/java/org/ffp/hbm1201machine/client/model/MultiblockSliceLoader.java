package org.ffp.hbm1201machine.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import com.fireflytech.core.client.machine.MultiblockSliceGeometry;

/**
 * First-party alias for the generic core slice loader. Existing model JSONs use
 * {@code "loader": "hbm1201machine:slice"}; this keeps them valid while the implementation lives in
 * {@code fireflytechcore:slice}. Addons should use the core id directly.
 */
public final class MultiblockSliceLoader implements IGeometryLoader<MultiblockSliceGeometry> {

    public static final MultiblockSliceLoader INSTANCE = new MultiblockSliceLoader();

    private MultiblockSliceLoader() {
    }

    @Override
    public MultiblockSliceGeometry read(JsonObject json, JsonDeserializationContext ctx) {
        return com.fireflytech.core.client.machine.MultiblockSliceLoader.INSTANCE.read(json, ctx);
    }
}
