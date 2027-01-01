package com.fireflytech.core.api.render;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * One animated OBJ group. {@code parent} supports the old renderer's nested matrices
 * (Rotor -> Arm -> Striker -> Piston); {@code controller} is required for {@link AnimationMode#CUSTOM}.
 * {@code stateKey} may be a scalar key or an indexed key such as {@code striker[0]}.
 *
 * <p>Pivots are master-local OBJ coordinates: the old renderer's
 * {@code glTranslate(pivot) -> rotate -> glTranslate(-pivot)} becomes one pivot entry.
 * {@code distance} is the translation range for {@link AnimationMode#PROGRESS} (in blocks);
 * {@code phase} is an additive phase in degrees; {@code offset} is a constant translation added
 * after the animated amount (old stirling piston uses {@code +0.125} on X).
 */
public record AnimationGroupSpec(
    String group,
    @Nullable String parent,
    float pivotX,
    float pivotY,
    float pivotZ,
    @Nullable Direction.Axis axis,
    AnimationMode mode,
    @Nullable String stateKey,
    float speed,
    float distance,
    float phase,
    float offset,
    @Nullable ResourceLocation controller,
    @Nullable String visibleIf
) {

    public AnimationGroupSpec {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(mode, "mode");
    }
}
