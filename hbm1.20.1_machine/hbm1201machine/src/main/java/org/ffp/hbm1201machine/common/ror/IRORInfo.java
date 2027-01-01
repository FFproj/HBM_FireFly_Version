package org.ffp.hbm1201machine.common.ror;

/**
 * Old {@code api.hbm.redstoneoverradio.IRORInfo}: shared prefixes for the Redstone-over-Radio
 * value/function protocol.
 *
 * <p>ROR is the bridge between RTTY channels and blocks that expose richer data than a redstone
 * comparator. A reader torch asks an adjacent {@link IRORValueProvider} for named values and
 * broadcasts them; a controller torch listens on a channel and calls named functions on an
 * adjacent {@link IRORInteractive}.</p>
 */
public interface IRORInfo {

    String PREFIX_VALUE = "VAL:";
    String PREFIX_FUNCTION = "FUN:";

    /** Names this component understands, always including the {@code VAL:}/{@code FUN:} prefix. */
    String[] getFunctionInfo();
}
