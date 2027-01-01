package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import com.fireflytech.core.api.fluid.FluidFilter;
import org.ffp.hbm1201machine.common.blockentity.FluidPipeBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.SlicedMachinePartBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortType;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.MachinePorts;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import com.fireflytech.core.common.machine.MachineBehaviors;

import java.util.List;

/**
 * Water fluid pipe (P2). Six boolean connection properties drive a {@code multipart} blockstate
 * (core + one arm per connected side); a side connects to another pipe, to a declared port cell of
 * an HBM fluid machine (all shell cells for machines without extracted ports), or to any other
 * block exposing a Forge {@code IFluidHandler} on the touching face. The pipe itself is a
 * zero-buffer conduit of the HBM {@code FluidNet} (see {@link FluidPipeBlockEntity}); other mods'
 * pipes interact with machines through the machines' fluid capability, not through this block.
 */
public class FluidPipeBlock extends BaseEntityBlock {

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    /** Old fluid duct skins: 0 neo, 1 silver, 2 colored. */
    public static final IntegerProperty SKIN = IntegerProperty.create("skin", 0, 2);

    private static final VoxelShape CORE = Shapes.box(5 / 16.0, 5 / 16.0, 5 / 16.0,
        11 / 16.0, 11 / 16.0, 11 / 16.0);

    public FluidPipeBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.8f).noOcclusion());
        registerDefaultState(stateDefinition.any()
            .setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
            .setValue(WEST, false).setValue(UP, false).setValue(DOWN, false)
            .setValue(SKIN, 0));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPipeBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }


    /**
     * In-world pipe interaction (Create-style): a held fluid container sets or clears the filter,
     * the configurator opens the pipe panel. Everything else keeps falling through so blocks can
     * still be placed against the pipe.
     */


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, SKIN);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return computeConnections(context.getLevel(), context.getClickedPos(), defaultBlockState());
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        if (level.isClientSide) return;
        BlockState updated = computeConnections(level, pos, state);
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_ALL);
        }
        if (level.getBlockEntity(pos) instanceof FluidPipeBlockEntity pipe) {
            pipe.refreshTopology();
            pipe.refreshForeignNeighbors();
        }
    }

    public static BlockState computeConnections(Level level, BlockPos pos, BlockState state) {
        return state
            .setValue(NORTH, connects(level, pos, Direction.NORTH))
            .setValue(EAST, connects(level, pos, Direction.EAST))
            .setValue(SOUTH, connects(level, pos, Direction.SOUTH))
            .setValue(WEST, connects(level, pos, Direction.WEST))
            .setValue(UP, connects(level, pos, Direction.UP))
            .setValue(DOWN, connects(level, pos, Direction.DOWN));
    }

    private static boolean connects(Level level, BlockPos pos, Direction direction) {
        // Single predicate shared with FluidPipeBlockEntity's topology registration (分析/536 P0):
        // a rendered joint can no longer disagree with an actually registered terminal.
        return FluidPipeConnectivity.canConnect(level, pos, direction);
    }

    /**
     * IE-style pipe face toggle (分析/536 P3): configurator or wrench right-click closes/opens the
     * clicked arm. Closing a side also splits the topology component (the node carries the blocked
     * direction), not just the rendered model.
     */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean configurator = held.getItem()
            instanceof org.ffp.hbm1201machine.common.item.FluidConfiguratorItem;
        boolean wrench = held.getItem()
            instanceof com.fireflytech.core.api.machine.MachineTool tool
            && tool.machineToolType() == com.fireflytech.core.api.machine.MachineToolType.WRENCH;

        // A held fluid container labels the pipe and isolates it from differently filtered pipes.
        IFluidHandlerItem container = held
            .getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        if (!configurator && !wrench && container != null) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            if (level.getBlockEntity(pos) instanceof FluidPipeBlockEntity pipe) {
                FluidStack content = container.getFluidInTank(0);
                if (content.isEmpty()) {
                    pipe.setFilter(FluidFilter.none());
                    player.displayClientMessage(Component.translatable("message.hbm1201machine.fluid_filter.cleared"), true);
                } else {
                    ResourceLocation id = ForgeRegistries.FLUIDS.getKey(content.getFluid());
                    if (id != null) {
                        pipe.setFilter(FluidFilter.ofFluid(id, false));
                        player.displayClientMessage(
                            Component.translatable("message.hbm1201machine.pipe.filter", content.getDisplayName()), true);
                    }
                }
                return InteractionResult.CONSUME;
            }
        }

        if (!configurator && !wrench) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof FluidPipeBlockEntity pipe) {
            Direction side = hit.getDirection();
            boolean open = pipe.toggleSide(side);
            player.displayClientMessage(Component.translatable("message.hbm1201machine.pipe.side", side.getSerializedName(),
                Component.translatable(open ? "message.hbm1201machine.pipe.open"
                    : "message.hbm1201machine.pipe.closed")), true);
        }
        return InteractionResult.CONSUME;
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return CORE;
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return CORE;
    }
}
