package org.ffp.hbm1201resource.common.ore;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.jetbrains.annotations.Nullable;

/**
 * Coordinate-derived bedrock deposit. Every vanilla bedrock block is a mineable deposit: there is
 * no dedicated bedrock ore block. Overworld deposits use the six-channel Perlin density field at
 * the block's chunk/column ({@link BedrockOreDensity}); Nether deposits pick their weighted
 * resource deterministically from chunk coordinates (old 100/50/100 glowstone dust / red
 * phosphorus / quartz table).
 */
public final class BedrockOreDeposit {

    public static final int OVERWORLD_COLOR = 0xD78A16;
    public static final int NETHER_GLOWSTONE_COLOR = 0xF9FF4D;
    public static final int NETHER_PHOSPHORUS_COLOR = 0xD7341F;
    public static final int NETHER_QUARTZ_COLOR = 0xF0EFDD;

    private static final int NETHER_GLOWSTONE_WEIGHT = 100;
    private static final int NETHER_PHOSPHORUS_WEIGHT = 50;
    private static final int NETHER_QUARTZ_WEIGHT = 100;
    private static final int NETHER_TOTAL_WEIGHT =
        NETHER_GLOWSTONE_WEIGHT + NETHER_PHOSPHORUS_WEIGHT + NETHER_QUARTZ_WEIGHT;

    public record Deposit(ItemStack resource, @Nullable FluidStack acidRequirement, int tier,
                          int color) {
        public Deposit {
            resource = resource == null ? ItemStack.EMPTY : resource.copy();
            acidRequirement = acidRequirement == null || acidRequirement.isEmpty()
                ? null : acidRequirement.copy();
        }

        @Override
        public ItemStack resource() {
            return resource.copy();
        }

        @Override
        @Nullable
        public FluidStack acidRequirement() {
            return acidRequirement == null ? null : acidRequirement.copy();
        }
    }

    private BedrockOreDeposit() {}

    public static Deposit at(Level level, BlockPos pos) {
        return at(level.dimension(), pos.getX(), pos.getZ());
    }

    public static Deposit at(ResourceKey<Level> dimension, int x, int z) {
        if (Level.NETHER.equals(dimension)) return nether(x, z);
        return overworld(x, z);
    }

    /** Overworld: raw bedrock sample + density-derived tier and bore fluid at this column. */
    public static Deposit overworld(int x, int z) {
        double average = BedrockOreDensity.averageOreLevel(x, z);
        int tier = BedrockOreDensity.tierForDensity(average);
        BedrockOreDensity.BoreFluid bore = BedrockOreDensity.boreFluidForDensity(average);
        FluidStack acid = bore == null ? null : new FluidStack(bore.fluid(), bore.amount());
        return new Deposit(new ItemStack(ModItems.BEDROCK_ORE_BASE.get()), acid, tier,
            OVERWORLD_COLOR);
    }

    /** Nether: weighted 4-item resource fixed deterministically per chunk, tier 1, no acid. */
    public static Deposit nether(int x, int z) {
        int roll = (int) Math.floorMod(chunkHash(x >> 4, z >> 4), (long) NETHER_TOTAL_WEIGHT);
        if (roll < NETHER_GLOWSTONE_WEIGHT) {
            return new Deposit(new ItemStack(Items.GLOWSTONE_DUST, 4), null, 1,
                NETHER_GLOWSTONE_COLOR);
        }
        if (roll < NETHER_GLOWSTONE_WEIGHT + NETHER_PHOSPHORUS_WEIGHT) {
            var fire = ModItems.LEGACY_M2_ITEMS.get("powder_fire");
            Item item = fire == null ? Items.GLOWSTONE_DUST : fire.get();
            return new Deposit(new ItemStack(item, 4), null, 1, NETHER_PHOSPHORUS_COLOR);
        }
        return new Deposit(new ItemStack(Items.QUARTZ, 4), null, 1, NETHER_QUARTZ_COLOR);
    }

    /** SplitMix64-style deterministic hash of chunk coordinates (no world seed dependency). */
    private static long chunkHash(int chunkX, int chunkZ) {
        long h = (chunkX * 0x9E3779B97F4A7C15L) ^ (chunkZ * 0xC2B2AE3D27D4EB4FL)
            ^ 0x6E65746865724F72L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }
}
