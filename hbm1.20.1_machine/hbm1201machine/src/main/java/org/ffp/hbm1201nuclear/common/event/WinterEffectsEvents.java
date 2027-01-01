package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelReader;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201nuclear.common.world.FalloutBiomes;

/**
 * Nuclear-winter survival rules (old {@code ModEventHandlerImpact.extinction} and
 * {@code ImpactWorldHandler.die}):
 * <ul>
 *   <li>natural mob spawns are denied inside the winter biomes, except water creatures
 *       (the old extinction check kept water mobs);</li>
 *   <li>crops stop growing in the winter biomes (the old dust kept surface light below the
 *       growth threshold).</li>
 * </ul>
 * Both hooks fire only on their own events, so the idle cost is zero.
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WinterEffectsEvents {

    private WinterEffectsEvents() {}

    @SubscribeEvent
    public static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        Mob mob = event.getEntity();
        if (!deniesSpawn(mob.getType().getCategory(), event.getSpawnType())) return;
        if (!isWinterAt(event.getLevel(), mob.blockPosition())) return;
        event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent
    public static void onCropGrow(BlockEvent.CropGrowEvent.Pre event) {
        if (!isWinterAt(event.getLevel(), event.getPos())) return;
        event.setResult(Event.Result.DENY);
    }

    /** Natural spawns are blocked in winter; water creatures are allowed like the old check. */
    public static boolean deniesSpawn(MobCategory category, MobSpawnType type) {
        if (type != MobSpawnType.NATURAL) return false;
        return category != MobCategory.WATER_CREATURE
            && category != MobCategory.WATER_AMBIENT
            && category != MobCategory.UNDERGROUND_WATER_CREATURE
            && category != MobCategory.AXOLOTLS;
    }

    public static boolean isWinterAt(LevelReader level, BlockPos pos) {
        return FalloutBiomes.isWinter(level.getBiome(pos).unwrapKey().orElse(null));
    }
}
