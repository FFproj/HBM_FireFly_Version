package org.ffp.hbm1201machine.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import com.fireflytech.core.client.machine.GroupModelProvider;
import com.fireflytech.core.client.render.api.AnimationContext;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves one OBJ group of the block currently being rendered. Custom controllers get the group
 * name from the descriptor; the baked models live on the block model (see
 * {@link GroupModelProvider}), which is the same lookup {@code MachineBerRenderer} does for the
 * non-custom modes.
 */
final class MachineGroupModels {

    private MachineGroupModels() {}

    @Nullable
    static BakedModel of(AnimationContext context, String group) {
        BakedModel blockModel = Minecraft.getInstance().getBlockRenderer()
            .getBlockModel(context.blockEntity().getBlockState());
        return blockModel instanceof GroupModelProvider provider ? provider.groupModel(group) : null;
    }
}
