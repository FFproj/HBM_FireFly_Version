package org.ffp.hbm1201machine.common.item;

/**
 * Old {@code ItemDrive.EnumDriveType}. 1.20.1 has no item metadata, so each type is its own
 * registry item named {@code drive_<id>}; this enum is the stable lookup used by the
 * supercomputer and tape-drive logic.
 */
public enum DriveType {
    FLASH_EMPTY("flash_empty"),
    DISK_EMPTY("disk_empty"),
    FLASH_BROKEN("flash_broken"),
    DISK_BROKEN("disk_broken"),
    FLASH_FLIGHTSIM("flash_flightsim"),
    FLASH_PARTICLESIM("flash_particlesim"),
    DISK_FLIGHTDATA("disk_flightdata"),
    DISK_FLIGHTDATA_PROCESSED("disk_flightdata_processed"),
    DISK_ORBITDATA("disk_orbitdata"),
    DISK_ORBITDATA_PROCESSED("disk_orbitdata_processed"),
    KLAUS("klaus");

    private final String id;

    DriveType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String itemId() {
        return "drive_" + id;
    }

    public static DriveType byId(String id) {
        for (DriveType type : values()) {
            if (type.id.equals(id)) return type;
        }
        return null;
    }
}
