package com.fireflytech.core.api.machine;

/**
 * Marker for a block entity whose capability is decided per face (分析/243).
 *
 * <p>Pipe/cable discovery normally falls back to an unsided capability query for foreign blocks.
 * That fallback would defeat the per-face rules of an HBM machine part (a port cell delegates its
 * capability to the master, so an unsided query still finds the storage through a disabled face).
 * The probes check this marker next to {@link MachineHost} and skip the unsided fallback.
 *
 * <p>Masters implement {@link MachineHost} and do not need this marker; parts
 * ({@code MachinePartBlockEntity}) implement it because they are not hosts themselves.
 */
public interface MachineFaceAuthority {
}
