package com.fireflytech.core.api.radiation;

/**
 * A block that attenuates radiation passing through it, e.g. concrete shielding.
 *
 * <p>{@link #attenuation()} is the fraction of the dose that gets through: {@code 1.0} blocks
 * nothing, {@code 0.1} blocks 90%. The engine applies it while tracing from a source to an
 * entity; it is the block-level analogue of the worn-armor protection in
 * {@code api.hazard.HazmatRegistry}.</p>
 */
public interface RadiationShield {

    /** Fraction of radiation that passes through, in [0, 1]. */
    double attenuation();
}
