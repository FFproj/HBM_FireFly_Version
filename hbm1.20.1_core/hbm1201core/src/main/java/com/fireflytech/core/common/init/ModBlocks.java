package com.fireflytech.core.common.init;

import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.common.block.MachinePartBlock;
import com.fireflytech.core.common.block.TestEnergyBlock;

/** Block registry for the core. Content modules register their own blocks. */
public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, FireFlyTechCore.MODID);

    /** Verification block: proves the native-FE energy path end-to-end. */
    public static final RegistryObject<TestEnergyBlock> TEST_ENERGY_BLOCK =
        BLOCKS.register("test_energy_block", TestEnergyBlock::new);

    /** Visible player-placed structure block for machine multiblocks (see {@code MultiblockHelper}). */
    public static final RegistryObject<MachinePartBlock> MACHINE_PART =
        BLOCKS.register("machine_part", MachinePartBlock::new);

    private ModBlocks() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
