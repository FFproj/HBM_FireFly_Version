package org.ffp.hbm1201nuclear.client.armor;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.common.armor.ArmorPresentation;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code IArmorDisableModel} / {@code ArmorFSB.hides}: power-armour helmets hide the player's
 * hat layer, and the full FAU set hides both legs.
 *
 * <p>Runs around each player render; the Post pass restores the default visibility so one player's
 * suit never hides another player's parts.</p>
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HiddenPartEvents {

    private HiddenPartEvents() {}

    @SubscribeEvent
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        var model = event.getRenderer().getModel();
        if (player.hasEffect(ModEffects.DEATH.get())) {
            // Old ModelMan: the vanilla skin is hidden and the manly OBJ layer takes over.
            hideSkin(model);
            return;
        }
        if (ArmorPresentation.hidesHat(player.getItemBySlot(EquipmentSlot.HEAD))) {
            model.hat.visible = false;
        }
        if (ArmorPresentation.hidesLegs(player)) {
            model.leftLeg.visible = false;
            model.rightLeg.visible = false;
        }
    }

    @SubscribeEvent
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        var model = event.getRenderer().getModel();
        model.head.visible = true;
        model.hat.visible = true;
        model.body.visible = true;
        model.jacket.visible = true;
        model.leftArm.visible = true;
        model.rightArm.visible = true;
        model.leftSleeve.visible = true;
        model.rightSleeve.visible = true;
        model.leftLeg.visible = true;
        model.rightLeg.visible = true;
        model.leftPants.visible = true;
        model.rightPants.visible = true;
    }

    private static void hideSkin(PlayerModel<?> model) {
        model.head.visible = false;
        model.hat.visible = false;
        model.body.visible = false;
        model.jacket.visible = false;
        model.leftArm.visible = false;
        model.rightArm.visible = false;
        model.leftSleeve.visible = false;
        model.rightSleeve.visible = false;
        model.leftLeg.visible = false;
        model.rightLeg.visible = false;
        model.leftPants.visible = false;
        model.rightPants.visible = false;
    }
}
