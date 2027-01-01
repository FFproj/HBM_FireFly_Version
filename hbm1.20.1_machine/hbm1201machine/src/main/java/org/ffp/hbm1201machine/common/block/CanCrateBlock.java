package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.ffp.hbm1201machine.common.init.ModItems;


import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code BlockCanCrate}: opened with the crowbar, drops 5-8 random canned foods and drinks.
 */
public class CanCrateBlock extends Block {

    public CanCrateBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(ModItems.CROWBAR.get())) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        open(level, pos);
        level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.5F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    /** Opens the crate without a player (dev probe): drops 5-8 items and removes the block. */
    public int open(Level level, BlockPos pos) {
        List<Item> pool = pool();
        int count = 5 + level.random.nextInt(4);
        for (int i = 0; i < count; i++) {
            Item item = pool.get(level.random.nextInt(pool.size()));
            Block.popResource(level, pos, new ItemStack(item));
        }
        level.removeBlock(pos, false);
        return count;
    }

    private static List<Item> pool() {
        List<Item> items = new ArrayList<>();
        org.ffp.hbm1201resource.common.init.ModItems.CONSERVES.values()
            .forEach(item -> items.add(item.get()));
        org.ffp.hbm1201resource.common.init.ModItems.CANNED_DRINKS.values()
            .forEach(item -> items.add(item.get()));
        var pudding = org.ffp.hbm1201resource.common.init.ModItems.FOODS.get("pudding");
        if (pudding != null) items.add(pudding.get());
        return items;
    }
}
