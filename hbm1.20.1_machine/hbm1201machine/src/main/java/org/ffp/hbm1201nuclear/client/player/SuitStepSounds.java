package org.ffp.hbm1201nuclear.client.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.common.armor.ArmorPresentation;

import java.util.UUID;

/**
 * Old {@code ArmorFSB.steppy}: a custom footstep while a full powered set is worn. Client-side
 * local sound at 0.25 volume; the vanilla step sound is left alone.
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SuitStepSounds {

    private static UUID playerId;
    private static float lastWalk;

    private SuitStepSounds() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (!mc.player.getUUID().equals(playerId)) {
            playerId = mc.player.getUUID();
            lastWalk = mc.player.walkDist;
        }

        ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
        ArmorPresentation.Sounds sounds = ArmorPresentation.sounds(chest);
        boolean ready = sounds.step() != null && ArmorPresentation.isFullSet(mc.player)
            && mc.player.onGround() && !mc.player.isPassenger()
            && !mc.player.isInWater()
            && !mc.player.level().getBlockState(mc.player.blockPosition().below()).isAir();

        if (!ready) {
            lastWalk = mc.player.walkDist;
            return;
        }
        if (mc.player.walkDist - lastWalk < 1.0F) return;
        lastWalk = mc.player.walkDist;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sounds.step(), 1.0F, 0.25F));
    }
}
