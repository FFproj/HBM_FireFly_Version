package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.ffp.hbm1201nuclear.common.blockentity.FireworksBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

/**
 * Old {@code BlockFireworks}: the text-in-the-sky launch pad.
 *
 * <p>Right-click with gunpowder (+3 charges each), sulfur (+1 each) or any dye (sets the colour).
 * A redstone signal launches the stored message one letter every 30 ticks. The message itself is
 * fixed to {@code NUCLEAR TECH} like the old block (it was only editable through NBT).</p>
 */
public class FireworksBlock extends BaseEntityBlock {

    public FireworksBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 5.0F)
            .sound(SoundType.METAL));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FireworksBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof FireworksBlockEntity fireworks) {
                FireworksBlockEntity.tick(tickLevel, pos, tickState, fireworks);
            }
        };
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!(level.getBlockEntity(pos) instanceof FireworksBlockEntity fireworks)) {
            return InteractionResult.PASS;
        }

        boolean gunpowder = held.is(Items.GUNPOWDER);
        boolean sulfur = held.is(
            org.ffp.hbm1201resource.common.init.ModItems.SULFUR.get());
        boolean dye = held.getItem() instanceof DyeItem;

        if (!gunpowder && !sulfur && !dye) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (gunpowder) {
            fireworks.charges += held.getCount() * 3;
            held.setCount(0);
        } else if (sulfur) {
            fireworks.charges += held.getCount();
            held.setCount(0);
        } else {
            fireworks.color = ((DyeItem) held.getItem()).getDyeColor().getFireworkColor();
            held.shrink(1);
        }
        fireworks.setChanged();
        level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
            SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.4F);
        return InteractionResult.CONSUME;
    }
}
