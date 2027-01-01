package org.ffp.hbm1201machine.common.ror;

/** Old {@code api.hbm.redstoneoverradio.IRORValueProvider}: read-only named values. */
public interface IRORValueProvider extends IRORInfo {

    /**
     * Returns the value for {@code name} (already prefixed with {@link #PREFIX_VALUE}) or
     * {@code null} when this component does not know the name. Reading must not change state.
     */
    String provideRORValue(String name);
}
