package com.fireflytech.core.api.rbmk;

/**
 * A neutron flux quantity split into thermal and fast components.
 *
 * <p>{@code quantity} is the old RBMK flux unit (the number shown by a neutron detector), and
 * {@code fastRatio} is the share of it carried by fast neutrons in {@code [0, 1]}. Thermal flux is
 * therefore {@code quantity * (1 - fastRatio)}. Keeping the pair together avoids the old code's
 * habit of silently treating every stream as slow.</p>
 */
public record RbmkFlux(double quantity, double fastRatio) {

    public static final RbmkFlux ZERO = new RbmkFlux(0.0D, 0.0D);

    public RbmkFlux {
        if (!Double.isFinite(quantity) || quantity < 0.0D) quantity = 0.0D;
        if (!Double.isFinite(fastRatio)) fastRatio = 0.0D;
        fastRatio = Math.max(0.0D, Math.min(1.0D, fastRatio));
    }

    /** Thermal (slow) component. */
    public double slow() {
        return quantity * (1.0D - fastRatio);
    }

    /** Fast component. */
    public double fast() {
        return quantity * fastRatio;
    }

    public boolean isEmpty() {
        return quantity <= 0.0D;
    }

    public RbmkFlux scale(double factor) {
        if (!Double.isFinite(factor) || factor <= 0.0D) return ZERO;
        return new RbmkFlux(quantity * factor, fastRatio);
    }

    /** Sums two fluxes, weighting the fast ratio by quantity. */
    public RbmkFlux add(RbmkFlux other) {
        if (other == null || other.isEmpty()) return this;
        if (isEmpty()) return other;
        double total = quantity + other.quantity;
        double fast = fast() + other.fast();
        return new RbmkFlux(total, total <= 0.0D ? 0.0D : fast / total);
    }

    /** Alias kept for the API document's wording. */
    public RbmkFlux mix(RbmkFlux other) {
        return add(other);
    }

    /** Scales only the thermal part, e.g. after moderation. */
    public RbmkFlux withSlowFactor(double factor) {
        if (!Double.isFinite(factor) || factor <= 0.0D) return ZERO;
        double slow = slow() * factor;
        double fast = fast();
        double total = slow + fast;
        return new RbmkFlux(total, total <= 0.0D ? 0.0D : fast / total);
    }

    /** Scales only the fast part, e.g. after a reflector. */
    public RbmkFlux withFastFactor(double factor) {
        if (!Double.isFinite(factor) || factor <= 0.0D) return ZERO;
        double slow = slow();
        double fast = fast() * factor;
        double total = slow + fast;
        return new RbmkFlux(total, total <= 0.0D ? 0.0D : fast / total);
    }

    /** Converts a share of the fast component into thermal neutrons. */
    public RbmkFlux moderate(double efficiency) {
        if (efficiency <= 0.0D) return this;
        double converted = fast() * Math.min(1.0D, efficiency);
        double fast = fast() - converted;
        double slow = slow() + converted;
        double total = slow + fast;
        return new RbmkFlux(total, total <= 0.0D ? 0.0D : fast / total);
    }
}
