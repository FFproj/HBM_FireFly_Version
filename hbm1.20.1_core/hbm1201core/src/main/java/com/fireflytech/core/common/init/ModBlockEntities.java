package com.fireflytech.core.common.init;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import com.fireflytech.core.common.blockentity.TestEnergyBlockEntity;

/** Block entity registry for the core. */
public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, FireFlyTechCore.MODID);

    public static final RegistryObject<BlockEntityType<TestEnergyBlockEntity>> TEST_ENERGY =
        BLOCK_ENTITY_TYPES.register("test_energy",
            () -> BlockEntityType.Builder.of(TestEnergyBlockEntity::new, ModBlocks.TEST_ENERGY_BLOCK.get()).build(null));

    public static final RegistryObject<BlockEntityType<MachinePartBlockEntity>> MACHINE_PART =
        BLOCK_ENTITY_TYPES.register("machine_part",
            () -> BlockEntityType.Builder.of(MachinePartBlockEntity::new, ModBlocks.MACHINE_PART.get()).build(null));

    private ModBlockEntities() {}

    public static void register(IEventBus bus) {
        BLOCK_ENTITY_TYPES.register(bus);
    }
}
