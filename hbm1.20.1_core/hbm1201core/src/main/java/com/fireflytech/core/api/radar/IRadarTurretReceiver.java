package com.fireflytech.core.api.radar;

/**
 * Marker for turret-style radar command receivers (old {@code TileEntityTurretRadarCommandBase}).
 *
 * <p>The old radar automatically pushed its nearest live target to turret receivers every tick,
 * while every other {@link IRadarCommandReceiver} (launch pads, launch table, compact launcher) was
 * only commanded by the player's manual blip click. Splitting the two paths prevents a launcher
 * from firing once per tick.</p>
 */
public interface IRadarTurretReceiver extends IRadarCommandReceiver {
}
