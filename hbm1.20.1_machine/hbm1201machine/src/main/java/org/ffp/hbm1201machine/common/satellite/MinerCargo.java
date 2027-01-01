package org.ffp.hbm1201machine.common.satellite;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Cargo loot pools (old {@code POOL_SAT_MINER} / {@code POOL_SAT_LUNAR}). The dock rolls 10..15
 * stacks per landing; each roll picks one entry by weight and a count in {@code [min,max]}.
 *
 * <p>Ids are resolved lazily through the item registry; missing ids fall back to iron nuggets.
 * The lunar pool replaces the three old {@code moon_turf} variants (no moon dimension in 1.20.1)
 * with stone/cobblestone/dirt.
 */
public final class MinerCargo {

    public static final String MINER = "miner";
    public static final String LUNAR = "lunar";

    private record Entry(ResourceLocation id, int min, int max, int weight) {
    }

    private static final List<Entry> MINER_POOL = List.of(
        res("powder_aluminium", 3, 3, 10),
        res("powder_iron", 3, 3, 10),
        res("powder_titanium", 2, 2, 8),
        res("crystal_tungsten", 2, 2, 7),
        res("powder_coal", 4, 4, 15),
        res("powder_uranium", 2, 2, 5),
        res("powder_plutonium", 1, 1, 5),
        res("powder_thorium", 2, 2, 7),
        res("powder_desh_mix", 3, 3, 5),
        res("powder_diamond", 2, 2, 7),
        res("powder_nitan_mix", 2, 2, 5),
        res("powder_power", 2, 2, 5),
        res("powder_copper", 5, 5, 15),
        res("powder_lead", 3, 3, 10),
        res("fluorite", 4, 4, 15),
        res("powder_lapis", 4, 4, 10),
        res("crystal_aluminium", 1, 1, 5),
        res("crystal_gold", 1, 1, 5),
        res("crystal_phosphorus", 1, 1, 10),
        res("gravel_diamond", 1, 1, 3),
        res("crystal_uranium", 1, 1, 3),
        res("crystal_plutonium", 1, 1, 3),
        res("crystal_trixite", 1, 1, 1),
        res("crystal_starmetal", 1, 1, 1),
        res("crystal_lithium", 2, 2, 4)
    );

    private static final List<Entry> LUNAR_POOL = List.of(
        mc("stone", 48, 48, 5),
        mc("cobblestone", 32, 32, 7),
        mc("dirt", 16, 16, 5),
        res("powder_lithium", 3, 3, 5),
        res("powder_iron", 3, 3, 5),
        res("crystal_iron", 1, 1, 1),
        res("crystal_lithium", 1, 1, 1)
    );

    private static final int MINER_WEIGHT = totalWeight(MINER_POOL);
    private static final int LUNAR_WEIGHT = totalWeight(LUNAR_POOL);

    private MinerCargo() {
    }

    private static Entry res(String path, int min, int max, int weight) {
        return new Entry(new ResourceLocation("hbm1201resource", path), min, max, weight);
    }

    private static Entry mc(String path, int min, int max, int weight) {
        return new Entry(new ResourceLocation("minecraft", path), min, max, weight);
    }

    private static int totalWeight(List<Entry> pool) {
        int total = 0;
        for (Entry entry : pool) {
            total += entry.weight();
        }
        return total;
    }

    /** Rolls one cargo stack for the given pool key (unknown keys use the miner pool). */
    public static ItemStack roll(String pool, RandomSource random) {
        List<Entry> entries = LUNAR.equals(pool) ? LUNAR_POOL : MINER_POOL;
        int total = LUNAR.equals(pool) ? LUNAR_WEIGHT : MINER_WEIGHT;
        int pick = random.nextInt(total);
        for (Entry entry : entries) {
            pick -= entry.weight();
            if (pick < 0) {
                Item item = BuiltInRegistries.ITEM.get(entry.id());
                if (item == Items.AIR) {
                    return new ItemStack(Items.IRON_NUGGET, entry.min());
                }
                int count = entry.min() + random.nextInt(entry.max() - entry.min() + 1);
                return new ItemStack(item, count);
            }
        }
        return new ItemStack(Items.IRON_NUGGET);
    }
}
