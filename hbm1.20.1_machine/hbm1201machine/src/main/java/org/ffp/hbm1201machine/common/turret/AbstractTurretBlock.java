package org.ffp.hbm1201machine.common.turret;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Shared turret block: horizontal facing, an empty baked model (the visible turret is a BER),
 * ammo insertion on right-click and a GUI when anything else is held.
 */
public abstract class AbstractTurretBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    protected AbstractTurretBlock() {
        super(Properties.of()
            .strength(5.0F, 10.0F)
            .requiresCorrectToolForDrops()
            .sound(SoundType.METAL)
            .noOcclusion());
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
            .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Collision/selection box; turrets default to a full block and override for taller models. */
    protected VoxelShape shape(BlockState state) {
        return Shapes.block();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return shape(state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof AbstractTurretBlockEntity turret) {
                turret.tick();
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AbstractTurretBlockEntity turret)) {
            return InteractionResult.PASS;
        }
        return handleUse(turret, level, player, hand);
    }

    /** Shared right-click handling, also used by the part blocks of a multi-block turret. */
    public static InteractionResult handleUse(AbstractTurretBlockEntity turret, Level level,
                                              Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (turret.isAmmo(held)) {
            if (!level.isClientSide) {
                ItemStack remainder = turret.insertAmmo(held);
                player.setItemInHand(hand, remainder);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            player.displayClientMessage(Component.literal(
                "[turret] energy=" + turret.energy() + "/" + turret.energyCapacity()
                    + " ammo=" + turret.ammoCount()
                    + " target=" + (turret.hasTarget() ? "yes" : "no")), false);
        } else if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            net.minecraftforge.network.NetworkHooks.openScreen(serverPlayer, turret,
                buf -> buf.writeBlockPos(turret.getBlockPos()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock())
            && level.getBlockEntity(pos) instanceof AbstractTurretBlockEntity turret) {
            turret.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
