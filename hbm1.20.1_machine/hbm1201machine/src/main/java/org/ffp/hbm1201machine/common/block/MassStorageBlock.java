package org.ffp.hbm1201machine.common.block;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.ffp.hbm1201machine.common.init.MachineDef;
import org.ffp.hbm1201machine.common.item.MassStorageItem;
import org.jetbrains.annotations.Nullable;

/** Old {@code BlockMassStorage}: one block with four material variants (meta 0..3). */
public class MassStorageBlock extends MachineBlock {

    public enum Variant implements StringRepresentable {
        WOOD("wood", 100),
        IRON("iron", 10_000),
        STEEL("steel", 1_000_000),
        DESH("desh", 100_000);

        private final String name;
        private final int capacity;

        Variant(String name, int capacity) {
            this.name = name;
            this.capacity = capacity;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public int capacity() {
            return capacity;
        }
    }

    public static final EnumProperty<Variant> VARIANT =
        EnumProperty.create("variant", Variant.class);

    public MassStorageBlock(MachineDef def) {
        super(def);
        registerDefaultState(defaultBlockState().setValue(VARIANT, Variant.IRON));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(VARIANT);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) {
            return null;
        }
        Variant variant = context.getItemInHand().getItem() instanceof MassStorageItem item
            ? item.variant() : Variant.IRON;
        return state.setValue(VARIANT, variant);
    }
}
