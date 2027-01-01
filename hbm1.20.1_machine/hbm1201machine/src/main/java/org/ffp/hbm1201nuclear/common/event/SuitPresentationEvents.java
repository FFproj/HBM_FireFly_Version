package org.ffp.hbm1201nuclear.common.event;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.common.armor.ArmorPresentation;

/**
 * Old {@code ArmorFSB.handleJump/handleFall}: custom jump/land sounds and the hard-landing
 * shockwave for the powered suits. Step sounds are client-side (see {@code SuitStepSounds}).
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SuitPresentationEvents {

    private SuitPresentationEvents() {}

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;
        if (!ArmorPresentation.isFullSet(player)) return;
        ArmorPresentation.Sounds sounds = ArmorPresentation.sounds(
            player.getItemBySlot(EquipmentSlot.CHEST));
        if (sounds.jump() == null) return;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
            sounds.jump(), SoundSource.PLAYERS, 0.5F, 1.0F);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;
        if (!ArmorPresentation.isFullSet(player)) return;

        ArmorPresentation.Sounds sounds = ArmorPresentation.sounds(
            player.getItemBySlot(EquipmentSlot.CHEST));

        // Old ArmorFSB.handleFall: the suit's landing sound for any real fall.
        if (sounds.fall() != null && event.getDistance() > 0.5F) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                sounds.fall(), SoundSource.PLAYERS, 0.5F, 1.0F);
        }

        // Old hard landing: a heavy fall shakes and hurts everything within 3 blocks.
        if (!sounds.hardLanding() || event.getDistance() <= 10.0F) return;
        for (net.minecraft.world.entity.Entity nearby : player.level()
            .getEntities(player, player.getBoundingBox().inflate(3.0D, 0.0D, 3.0D))) {
            if (nearby instanceof ItemEntity || nearby == player) continue;
            Vec3 push = new Vec3(player.getX() - nearby.getX(), 0.0D,
                player.getZ() - nearby.getZ());
            if (push.length() >= 3.0D) continue;
            double intensity = 3.0D - push.length();
            nearby.push(push.x * intensity * -2.0D, 0.1D * intensity,
                push.z * intensity * -2.0D);
            if (nearby instanceof LivingEntity living) {
                // Magic damage bypasses armor, like the old bypassesArmor damage source.
                living.hurt(player.damageSources().magic(), (float) (intensity * 10.0D));
            }
        }
    }
}
