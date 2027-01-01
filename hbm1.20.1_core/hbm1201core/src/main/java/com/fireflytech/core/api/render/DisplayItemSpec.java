package com.fireflytech.core.api.render;

/**
 * In-world item shown by a machine BER (e.g. the input lying on a press table). Translation and
 * rotation are in master-local block coordinates; rotation is applied Y, then X, then Z.
 */
public record DisplayItemSpec(
    float x,
    float y,
    float z,
    float rotationX,
    float rotationY,
    float rotationZ,
    float scale
) {
}
