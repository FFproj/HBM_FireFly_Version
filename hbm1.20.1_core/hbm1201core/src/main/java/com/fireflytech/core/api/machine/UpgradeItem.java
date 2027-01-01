package com.fireflytech.core.api.machine;

/**
 * Item that can be placed in a machine's upgrade slots (分析/242 §1.3). The first-party
 * {@code LegacyUpgradeItem} implements this; addons can implement it on their own items so
 * {@link com.fireflytech.core.common.machine.MachineUpgrades} recognises them without a dependency
 * on the resource module.
 */
public interface UpgradeItem {

    /** Legacy type string, e.g. {@code SPEED}, {@code OVERDRIVE}. */
    String upgradeType();

    /** Stackable tier contribution (0 for utility upgrades without a tier). */
    int tier();
}
