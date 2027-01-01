package org.ffp.hbm1201resource.common.material;

import com.fireflytech.core.api.material.MaterialShape;

import java.util.List;

/** Legacy material metadata used for content generation/tints (not the core Material props). */
public record MaterialInfo(
    String id,
    int legacyId,
    int colorLight,
    int colorDark,
    int colorMolten,
    boolean metal,
    List<MaterialShape> shapes
) {
    public boolean has(MaterialShape shape) {
        return shapes.contains(shape);
    }
}
