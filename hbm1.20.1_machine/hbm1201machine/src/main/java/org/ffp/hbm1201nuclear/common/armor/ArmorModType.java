package org.ffp.hbm1201nuclear.common.armor;

/** Old {@code ArmorModHandler} slot constants, kept in the same order for NBT compatibility. */
public enum ArmorModType {

    HELMET_ONLY(0),
    PLATE_ONLY(1),
    LEGS_ONLY(2),
    BOOTS_ONLY(3),
    SERVOS(4),
    CLADDING(5),
    KEVLAR(6),
    EXTRA(7),
    BATTERY(8);

    public static final int MOD_SLOTS = 9;

    private final int index;

    ArmorModType(int index) {
        this.index = index;
    }

    public int index() {
        return index;
    }

    public static ArmorModType byIndex(int index) {
        for (ArmorModType type : values()) {
            if (type.index == index) return type;
        }
        return null;
    }
}
