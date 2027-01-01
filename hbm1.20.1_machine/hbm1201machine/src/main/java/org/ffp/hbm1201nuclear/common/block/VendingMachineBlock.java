package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Old {@code BlockVendingMachine}: right-click with a vending token to get a random soda or
 * snack. The port keeps the single-block MVP (the old machine was two blocks tall).
 */
public class VendingMachineBlock extends HorizontalDirectionalBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private static final String[] DRINKS = {
        "bottle_nuka", "bottle_cherry", "bottle_quantum", "bottle_sparkle", "bottle_rad"
    };
    private static final String[] CANS = {
        "can_smart", "can_creature", "can_redbomb", "can_mrsugar",
        "can_overcharge", "can_luna", "can_bepis", "can_breen", "can_mug"
    };

    public VendingMachineBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED)
            .strength(5.0F, 10.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(ModItems.COIN_TOKEN.get())) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        held.shrink(1);
        ItemStack prize = roll(level.random);
        Direction facing = state.getValue(FACING);
        double x = pos.getX() + 0.5D + facing.getStepX() * 0.75D;
        double y = pos.getY() + 0.25D;
        double z = pos.getZ() + 0.5D + facing.getStepZ() * 0.75D;
        ItemEntity drop = new ItemEntity(level, x, y, z, prize);
        drop.setDefaultPickUpDelay();
        level.addFreshEntity(drop);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1.0F, 0.75F);
        return InteractionResult.CONSUME;
    }

    /** Old two item pools (soda / snacks), 50/50. */
    public static ItemStack roll(RandomSource random) {
        if (random.nextBoolean()) {
            String id = DRINKS[random.nextInt(DRINKS.length)];
            var item = org.ffp.hbm1201resource.common.init.ModItems.DRINKS.get(id);
            if (item != null) return new ItemStack(item.get());
        }
        String id = CANS[random.nextInt(CANS.length)];
        var item = org.ffp.hbm1201resource.common.init.ModItems.CANNED_DRINKS.get(id);
        if (item != null) return new ItemStack(item.get());
        return new ItemStack(
            org.ffp.hbm1201resource.common.init.ModItems.DRINKS.get("bottle_nuka").get());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(20) != 0) return;
        level.addParticle(ParticleTypes.END_ROD,
            pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
            0.0D, 0.02D, 0.0D);
    }
}
