package org.ffp.hbm1201machine.client.screen;

/** Screen that re-reads {@code SatClientData} after a panel packet arrives. */
public interface SatRefreshable {

    void refreshSatellite();
}
