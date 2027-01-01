package org.ffp.hbm1201machine.common.reactor.fusion;

/** Old {@code IFusionPowerReceiver}: plasma energy and the neutron flux of the current recipe. */
public interface IFusionReceiver {

    void receiveFusionPower(long power, double neutronFlux, float r, float g, float b);
}
