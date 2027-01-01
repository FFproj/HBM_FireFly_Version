package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachineDef;
import org.ffp.hbm1201machine.common.machine.behavior.PestControlBehavior;
import org.ffp.hbm1201resource.common.init.ModItems;

/**
 * Old {@code Radiobox}: metadata 2..5 meant "off" and 6..9 "on" (meta 4 higher). The port keeps
 * that switch as an {@code active} property (the lever is drawn from the same semantic state) and
 * re-implements the old {@code breakBlock} battery_spark refund: an infinite-mode box returns the
 * spark when broken.
 */
public class PestControlBlock extends PlayerFacingMachineBlock {

    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public PestControlBlock(MachineDef def) {
        super(def);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ACTIVE);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean moved) {
        if (!level.isClientSide && !state.is(newState.getBlock())
            && level.getBlockEntity(pos) instanceof MachineBlockEntity be
            && be.behavior() instanceof PestControlBehavior behavior && behavior.infinite()) {
            Item spark = ModItems.LEGACY_M5_ITEMS.get("battery_spark").get();
            Block.popResource(level, pos, new ItemStack(spark));
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
