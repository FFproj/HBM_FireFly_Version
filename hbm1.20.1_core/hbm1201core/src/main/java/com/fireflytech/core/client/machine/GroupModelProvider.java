package com.fireflytech.core.client.machine;

import net.minecraft.client.resources.model.BakedModel;
import org.jetbrains.annotations.Nullable;

/** A block model that also exposes its OBJ groups as separately baked models. */
public interface GroupModelProvider {

    @Nullable
    BakedModel groupModel(String group);
}
