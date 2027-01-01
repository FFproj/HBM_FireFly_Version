package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Old {@code BlockJungleCrate}: a gold-rich crate that drops its contents when broken. */
public class JungleCrateBlock extends Block {

    public JungleCrateBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity be, ItemStack tool) {
        if (level.isClientSide) return;
        drop(level, pos, "minecraft:gold_ingot", 4 + level.random.nextInt(4));
        drop(level, pos, "minecraft:gold_nugget", 8 + level.random.nextInt(10));
        drop(level, pos, "hbm1201resource:powder_gold", 2 + level.random.nextInt(3));
        drop(level, pos, "hbm1201resource:wire_gold", 4 + level.random.nextInt(5));
        drop(level, pos, "hbm1201resource:wire_dense_gold", 1 + level.random.nextInt(2));
        if (level.random.nextBoolean()) {
            drop(level, pos, "hbm1201resource:plate_cast_gold", 1 + level.random.nextInt(2));
        }
    }

    /** Generates the loot without a player (dev probe). */
    public int generate(Level level, BlockPos pos) {
        drop(level, pos, "minecraft:gold_ingot", 4 + level.random.nextInt(4));
        drop(level, pos, "minecraft:gold_nugget", 8 + level.random.nextInt(10));
        drop(level, pos, "hbm1201resource:powder_gold", 2 + level.random.nextInt(3));
        drop(level, pos, "hbm1201resource:wire_gold", 4 + level.random.nextInt(5));
        drop(level, pos, "hbm1201resource:wire_dense_gold", 1 + level.random.nextInt(2));
        int stacks = 5;
        if (level.random.nextBoolean()) {
            drop(level, pos, "hbm1201resource:plate_cast_gold", 1 + level.random.nextInt(2));
            stacks++;
        }
        return stacks;
    }

    private static void drop(Level level, BlockPos pos, String id, int count) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(id));
        if (item != null) Block.popResource(level, pos, new ItemStack(item, count));
    }
}
