package com.fireflytech.core.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.energy.SimpleEnergyStorage;
import com.fireflytech.core.common.init.ModBlockEntities;

/**
 * Verification block entity: proves the native-FE capability path and save/load.
 * Generates 10 FE/t as a demo source; the FE capability plumbing is inherited from
 * {@link EnergyBlockEntity} (code-structure spec §7.2).
 */
public class TestEnergyBlockEntity extends EnergyBlockEntity {

    public TestEnergyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TEST_ENERGY.get(), pos, state, createStorage());
    }

    private static SimpleEnergyStorage createStorage() {
        return new SimpleEnergyStorage(100_000, 1_000, 1_000);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TestEnergyBlockEntity be) {
        be.energy.receiveEnergy(10, false);
    }
}
