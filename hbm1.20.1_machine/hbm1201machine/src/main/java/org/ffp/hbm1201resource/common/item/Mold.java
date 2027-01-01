package org.ffp.hbm1201resource.common.item;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import com.fireflytech.core.api.material.MaterialShape;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * One casting mold, ported from {@code ItemMold.Mold}. A small mold fits the foundry mold block;
 * a large one fits the basin (old {@code size} 0/1).
 *
 * <p>Shape molds cast any material that has that shape item (the resource module's
 * {@code <prefix>_<material>} items). Multi molds map specific materials to fixed outputs
 * (blades/stamps), exactly like the old {@code MoldMulti}.
 */
public final class Mold {

    private final String name;
    private final boolean large;
    private final int cost;
    @Nullable
    private final MaterialShape shape;
    private final int amount;
    private final Map<String, Supplier<ItemStack>> overrides;

    private Mold(String name, boolean large, int cost, @Nullable MaterialShape shape, int amount,
                 Map<String, Supplier<ItemStack>> overrides) {
        this.name = Objects.requireNonNull(name, "name");
        this.large = large;
        this.cost = cost;
        this.shape = shape;
        this.amount = amount;
        this.overrides = overrides;
    }

    public static Mold shape(String name, boolean large, MaterialShape shape, int amount) {
        return new Mold(name, large, shape.q(amount), shape, amount, Map.of());
    }

    public static Mold multi(String name, int cost, Map<String, Supplier<ItemStack>> overrides) {
        return new Mold(name, false, cost, null, 1, Map.copyOf(overrides));
    }

    /** The block mold: stone and obsidian cast their vanilla blocks instead of material items. */
    public static Mold block() {
        Map<String, Supplier<ItemStack>> overrides = new HashMap<>();
        overrides.put("stone", () -> new ItemStack(Blocks.STONE));
        overrides.put("obsidian", () -> new ItemStack(Blocks.OBSIDIAN));
        return new Mold("block", true, MaterialShape.BLOCK.quanta(), MaterialShape.BLOCK, 1,
            Map.copyOf(overrides));
    }

    public String name() {
        return name;
    }

    public boolean large() {
        return large;
    }

    /** Quanta consumed per cast. */
    public int cost() {
        return cost;
    }

    /** Output item for a material, or {@link ItemStack#EMPTY} when the mold cannot cast it. */
    public ItemStack output(ResourceLocation material) {
        Supplier<ItemStack> override = overrides.get(material.getPath());
        if (override != null) {
            ItemStack stack = override.get();
            return stack == null ? ItemStack.EMPTY : stack;
        }
        if (shape == null) return ItemStack.EMPTY;
        return MaterialItemLookup.itemFor(material, shape, amount);
    }

    public boolean accepts(ResourceLocation material) {
        return !output(material).isEmpty();
    }

    /** Number of output items per cast (for the mold tooltip). */
    public int amount() {
        return amount;
    }

    /** Display key suffix used by lang: {@code mold.hbm1201resource.<name>}. */
    public String titleKey() {
        return "mold.hbm1201resource." + name;
    }
}
