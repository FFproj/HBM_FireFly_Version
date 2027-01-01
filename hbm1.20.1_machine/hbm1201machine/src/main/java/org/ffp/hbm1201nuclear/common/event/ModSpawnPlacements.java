package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.common.init.ModEntities;

/** 877: spawn-placement foundation for the two existing nuclear mobs. */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModSpawnPlacements {

    private ModSpawnPlacements() {}

    @SubscribeEvent
    public static void onRegister(SpawnPlacementRegisterEvent event) {
        event.register(ModEntities.NUCLEAR_CREEPER.get(), SpawnPlacements.Type.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
            SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.GLOWING_ONE.get(), SpawnPlacements.Type.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
            SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
