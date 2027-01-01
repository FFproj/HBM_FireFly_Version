package org.ffp.hbm1201machine.common.item;

import net.minecraft.world.item.Item;

/**
 * Old {@code ItemBreedingRod} subtypes. Each type is one registry item per rod size
 * ({@code rod_}, {@code rod_dual_}, {@code rod_quad_} prefix).
 */
public final class BreedingRod extends Item {

    public enum Size {
        SINGLE("rod_"),
        DUAL("rod_dual_"),
        QUAD("rod_quad_");

        private final String prefix;

        Size(String prefix) {
            this.prefix = prefix;
        }

        public String prefix() {
            return prefix;
        }
    }

    private final String type;
    private final Size size;

    public BreedingRod(String type, Size size) {
        super(properties());
        this.type = type;
        this.size = size;
    }

    /** Separate helper: a {@code new} in the {@code super(...)} arguments breaks devmonitor ASM. */
    private static Properties properties() {
        return new Item.Properties();
    }

    public String type() {
        return type;
    }

    public Size size() {
        return size;
    }

    /** Registry id, e.g. {@code rod_dual_lithium}. */
    public String id() {
        return size.prefix() + type;
    }
}
