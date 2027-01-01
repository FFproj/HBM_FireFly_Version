package org.ffp.hbm1201machine.common.init;

/**
 * Which network a legacy HBM port cell belongs to. The old mod calls
 * {@code setupPowerPorts} / {@code setupFluidPorts} separately; {@code setupAllPorts} puts both
 * on the same cells. Cells are master-local (core at 0,0,0, SOUTH frame).
 */
public enum MachinePortType {
    ENERGY,
    FLUID,
    BOTH;

    /** True when this cell accepts the requested network. */
    public boolean allows(MachinePortType requested) {
        return this == BOTH || this == requested;
    }
}
