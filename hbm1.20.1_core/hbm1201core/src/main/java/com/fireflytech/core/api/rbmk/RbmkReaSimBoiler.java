package com.fireflytech.core.api.rbmk;

/**
 * Column-level water/steam buffer used by the old ReaSim boiler dial. When
 * {@link RbmkRules#reasimBoilers()} is enabled, every RBMK column behaves like a boiler:
 * water and steam equalise with the four horizontal neighbours, and column heat turns water
 * into steam instead of feeding a separate boiler block.
 */
public interface RbmkReaSimBoiler {

    int MAX_WATER = 16_000;
    int MAX_STEAM = 16_000;

    int reasimWater();

    void setReasimWater(int value);

    int reasimSteam();

    void setReasimSteam(int value);
}
