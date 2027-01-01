package com.fireflytech.core.api.rbmk;

/**
 * A column that produces steam from reactor heat. The content module decides which fluid and
 * conversion ratio to use; the core only reads the numbers for consoles and turbine integration.
 */
public interface RbmkSteamSource {

    /** Steam produced this tick, in the content module's unit (normally mB). */
    double steamProduction();

    /** Steam temperature in the content module's unit (normally degrees C). */
    double steamTemperature();
}
