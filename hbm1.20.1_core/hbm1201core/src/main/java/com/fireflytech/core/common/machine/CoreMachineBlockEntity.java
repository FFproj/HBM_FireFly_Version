package com.fireflytech.core.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.machine.MachineCapability;
import com.fireflytech.core.api.machine.MachineSpec;
import org.jetbrains.annotations.Nullable;

/**
 * Generic machine block entity for {@link com.fireflytech.core.api.machine.MachineKit}
 * (分析/241 P1). All FE/behaviour/capability/tick/save plumbing lives in
 * {@link AbstractMachineBlockEntity}; the concrete {@link MachineSpec} is read from the block, so
 * every machine in a kit can share one {@link BlockEntityType}.
 */
public class CoreMachineBlockEntity extends AbstractMachineBlockEntity
    implements com.fireflytech.core.api.render.MachineRenderIdProvider {

    private final MachineSpec spec;

    /** Constructor referenced by the shared {@link BlockEntityType}. */
    public CoreMachineBlockEntity(BlockPos pos, BlockState state) {
        this(specOf(state), pos, state);
    }

    private CoreMachineBlockEntity(MachineSpec spec, BlockPos pos, BlockState state) {
        super(blockEntityTypeOf(state), pos, state, spec.definition(), spec.behaviorFactory());
        this.spec = spec;
    }

    /** Effective face rule = the spec's static boundary ∩ the behaviour's runtime rule. */
    @Override
    protected boolean faceAllows(@Nullable Direction side, MachineCapability capability) {
        return spec.faces().connects(side, capability) && super.faceAllows(side, capability);
    }

    /** Ticker entry point supplied by {@link CoreMachineBlock#getTicker}. */
    public static void tick(Level level, BlockPos pos, BlockState state,
                            CoreMachineBlockEntity be) {
        be.tick();
    }

    /**
     * Custom menu (escape hatch) takes precedence over the declarative one; otherwise the
     * behaviour's own menu. Passive machines have no menu.
     */
    @Override
    public net.minecraft.world.inventory.AbstractContainerMenu createMenu(
        int windowId, net.minecraft.world.entity.player.Inventory inventory,
        net.minecraft.world.entity.player.Player player) {
        if (spec.customMenu() != null) {
            return spec.customMenu().create(windowId, inventory, this);
        }
        if (spec.gui() != null) {
            return new com.fireflytech.core.common.menu.CoreMachineMenu(windowId, inventory, this);
        }
        return super.createMenu(windowId, inventory, player);
    }

    @Override
    public boolean hasMenu() {
        return spec.customMenu() != null || spec.gui() != null || super.hasMenu();
    }

    /** Descriptor id = the block's namespace + the spec id (分析/241 P4). */
    @Override
    public net.minecraft.resources.ResourceLocation renderMachineId() {
        net.minecraft.resources.ResourceLocation blockId =
            net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock());
        return new net.minecraft.resources.ResourceLocation(blockId.getNamespace(), spec.id());
    }

    /** Matches the blockstate y values (south=0, west=90, north=180, east=270). */
    @Override
    public float renderYRotation() {
        Direction facing = getBlockState().hasProperty(
            com.fireflytech.core.common.machine.AbstractMachineBlock.FACING)
            ? getBlockState().getValue(
                com.fireflytech.core.common.machine.AbstractMachineBlock.FACING)
            : Direction.SOUTH;
        return switch (facing) {
            case SOUTH -> 0.0F;
            case WEST -> 90.0F;
            case NORTH -> 180.0F;
            case EAST -> 270.0F;
            default -> 0.0F;
        };
    }

    private static MachineSpec specOf(BlockState state) {
        if (state.getBlock() instanceof CoreMachineBlock block) return block.spec();
        throw new IllegalStateException("CoreMachineBlockEntity requires a CoreMachineBlock, got "
            + state.getBlock());
    }

    private static BlockEntityType<?> blockEntityTypeOf(BlockState state) {
        if (state.getBlock() instanceof CoreMachineBlock block) {
            return block.blockEntityType().get();
        }
        throw new IllegalStateException("CoreMachineBlockEntity requires a CoreMachineBlock, got "
            + state.getBlock());
    }
}
