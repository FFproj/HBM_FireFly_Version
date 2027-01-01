package com.fireflytech.core.api.material;

/**
 * Old HBM material shapes, with the quanta cost used by the foundry (1 ingot = 72 quanta,
 * 1 nugget = 8, 1 block = 648). The {@code prefix} is also the item-registry prefix used by the
 * resource module ({@code ingot_iron}, {@code plate_cast_steel}, ...).
 *
 * <p>Ported from {@code com.hbm.inventory.material.MaterialShapes}; the port only carries the
 * shapes that exist as items in this project.
 */
public enum MaterialShape {

    FRAGMENT("fragment", 8),
    DUST("powder", 72),
    DUSTTINY("dust_tiny", 8),
    NUGGET("nugget", 8),
    WIRE("wire", 9),
    BOLT("bolt", 9),
    BILLET("billet", 48),
    INGOT("ingot", 72),
    GEM("gem", 72),
    CRYSTAL("crystal", 72),
    PLATE("plate", 72),
    CASTPLATE("plate_cast", 216),
    WELDEDPLATE("plate_welded", 432),
    SHELL("shell", 288),
    PIPE("pipe", 216),
    DENSEWIRE("wire_dense", 72),
    BLOCK("block", 648);

    private final String prefix;
    private final int quanta;

    MaterialShape(String prefix, int quanta) {
        this.prefix = prefix;
        this.quanta = quanta;
    }

    /** Registry id prefix, e.g. {@code powder} for {@code powder_iron}. */
    public String prefix() {
        return prefix;
    }

    /** Quanta in one item of this shape. */
    public int quanta() {
        return quanta;
    }

    /** Quanta for {@code count} items. */
    public int q(int count) {
        return quanta * count;
    }

    public boolean isBlock() {
        return this == BLOCK;
    }

    public String display() {
        return switch (this) {
            case FRAGMENT -> "Fragment";
            case DUST -> "Dust";
            case DUSTTINY -> "Tiny Dust";
            case NUGGET -> "Nugget";
            case WIRE -> "Wire";
            case BOLT -> "Bolt";
            case BILLET -> "Billet";
            case INGOT -> "Ingot";
            case GEM -> "Gem";
            case CRYSTAL -> "Crystal";
            case PLATE -> "Plate";
            case CASTPLATE -> "Cast Plate";
            case WELDEDPLATE -> "Welded Plate";
            case SHELL -> "Shell";
            case PIPE -> "Pipe";
            case DENSEWIRE -> "Dense Wire";
            case BLOCK -> "Block";
        };
    }

    /** Shape for a registry prefix, or {@code null}. */
    public static MaterialShape byPrefix(String prefix) {
        for (MaterialShape shape : values()) {
            if (shape.prefix.equals(prefix)) return shape;
        }
        return null;
    }
}
