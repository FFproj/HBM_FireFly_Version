package org.ffp.hbm1201machine.common.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.ffp.hbm1201machine.common.init.MachineDef;

/**
 * Power detector block. The old {@code PowerDetector} switched its icon by block metadata
 * (0 = off, 1 = on); the port keeps that state as a {@code lit} property so the block model can
 * show {@code machine_detector_off} / {@code machine_detector} like the old texture pair.
 */
public class DetectorBlock extends MachineBlock {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public DetectorBlock(MachineDef def) {
        super(def);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }
}
