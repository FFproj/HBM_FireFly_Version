package org.ffp.hbm1201nuclear.client.armor;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;

/**
 * One-shot startup check: parses the nine suit OBJ files once the resource packs are loaded and
 * logs {@code [hbm-armor] OBJ check OK} (the client smoke greps for it). Rendering itself is
 * exercised in-game, but a broken OBJ/group name is caught headlessly.
 */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ArmorObjCheck {

    private static final ResourceLocation PROBE =
        new ResourceLocation("hbm1201nuclear", "models/armor/t51.obj");

    private static boolean done;
    private static int attempts;

    private ArmorObjCheck() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (done || event.phase != TickEvent.Phase.END) return;
        if (++attempts > 1200) {
            done = true;
            Hbm1201nuclear.LOGGER.warn("[hbm-armor] OBJ check timed out");
            return;
        }
        if (Minecraft.getInstance().getResourceManager() == null) return;
        if (Minecraft.getInstance().getResourceManager().getResource(PROBE).isEmpty()) return;

        done = true;
        String error = ObjArmorLayers.validate();
        if (error != null) {
            Hbm1201nuclear.LOGGER.error("[hbm-armor] OBJ check FAIL {}", error);
        }
    }
}
