package org.ffp.hbm1201resource.common.init;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.common.blockentity.BedrockOreBlockEntity;

/** Block entity registry for the resource module. */
public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Hbm1201resource.MODID);

    /** 1097: legacy ore_bedrock migration shell; converts old chunks to vanilla bedrock. */
    public static final RegistryObject<BlockEntityType<BedrockOreBlockEntity>> BEDROCK_ORE =
        BLOCK_ENTITY_TYPES.register("bedrock_ore", () -> BlockEntityType.Builder
            .of(BedrockOreBlockEntity::new, ModBlocks.BEDROCK_ORE.get()).build(null));

    /** 1090: drone waypoint stand-off height storage. */
    public static final RegistryObject<BlockEntityType<org.ffp.hbm1201resource.common.blockentity.DroneWaypointBlockEntity>> DRONE_WAYPOINT =
        BLOCK_ENTITY_TYPES.register("drone_waypoint", () -> BlockEntityType.Builder
            .of(org.ffp.hbm1201resource.common.blockentity.DroneWaypointBlockEntity::new,
                ModBlocks.DRONE_WAYPOINT.get()).build(null));

    /** 1090: tesla coil FE buffer. */
    public static final RegistryObject<BlockEntityType<org.ffp.hbm1201resource.common.blockentity.TeslaBlockEntity>> TESLA =
        BLOCK_ENTITY_TYPES.register("tesla", () -> BlockEntityType.Builder
            .of(org.ffp.hbm1201resource.common.blockentity.TeslaBlockEntity::new,
                ModBlocks.TESLA.get()).build(null));

    private ModBlockEntities() {}

    public static void register(IEventBus bus) {
        BLOCK_ENTITY_TYPES.register(bus);
    }
}
