package com.fireflytech.core.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.RegistryObject;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineDefinition;
import com.fireflytech.core.api.machine.MachineRole;
import com.fireflytech.core.api.machine.MachineSpec;
import org.jetbrains.annotations.Nullable;

/**
 * Generic single-block machine supplied by a {@link MachineSpec} (分析/241 P1). Orientation,
 * light transparency and shape come from {@link AbstractMachineBlock}; this class adds block
 * entity creation, the behaviour ticker and the shared right-click flow.
 *
 * <p>Ports, slices and multiblocks are deliberately absent: v1 targets single-block addon
 * machines. A kit may supply a different block factory later without touching this class.
 */
public class CoreMachineBlock extends AbstractMachineBlock {

    private final MachineSpec spec;
    private final RegistryObject<BlockEntityType<?>> blockEntityType;

    public CoreMachineBlock(MachineSpec spec,
                            RegistryObject<BlockEntityType<?>> blockEntityType) {
        super(spec.definition(),
            spec.properties() != null ? spec.properties() : defaultProperties(),
            spec.shape());
        this.spec = spec;
        this.blockEntityType = blockEntityType;
    }

    /** Default look/strength for kit machines; a spec may override the whole property set. */
    public static BlockBehaviour.Properties defaultProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(3.5F)
            .pushReaction(PushReaction.BLOCK)
            .noOcclusion();
    }

    public MachineSpec spec() {
        return spec;
    }

    public RegistryObject<BlockEntityType<?>> blockEntityType() {
        return blockEntityType;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CoreMachineBlockEntity(pos, state);
    }

    /** Passive machines (no behaviour factory) do not need a ticker at all. */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (!spec.hasBehavior()) return null;
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof CoreMachineBlockEntity machine) machine.tick();
        };
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CoreMachineBlockEntity be)) {
            return InteractionResult.PASS;
        }
        MachineBehavior behavior = be.behavior();
        ItemStack held = player.getItemInHand(hand);
        // A held block (pipe/cable/...) must fall through to placement unless the behaviour claims
        // it as an input (same rule as the first-party machine block).
        if (held.getItem() instanceof BlockItem
            && (behavior == null || !behavior.interceptsPlacement(be, held))) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);

        if (behavior != null && behavior.onUse(be, player, hand, hit.getDirection())) {
            return InteractionResult.CONSUME;
        }
        if (spec.customMenu() != null || spec.gui() != null
            || (behavior != null && behavior.hasMenu())) {
            if (player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, be, buf -> buf.writeBlockPos(pos));
            }
            return InteractionResult.CONSUME;
        }
        report(be, player);
        return InteractionResult.SUCCESS;
    }

    private static void report(CoreMachineBlockEntity be, Player player) {
        String name = be.getBlockState().getBlock().getName().getString();
        MachineDefinition definition = be.definition();
        if (definition.role() == MachineRole.PASSIVE) {
            player.displayClientMessage(Component.literal(name + " — passive"), false);
        } else {
            player.displayClientMessage(Component.literal(name + " (" + definition.role()
                + ") — Energy: " + be.getEnergyStoredLong() + "/" + be.getMaxEnergyStoredLong()
                + " FE"), false);
        }
    }
}
