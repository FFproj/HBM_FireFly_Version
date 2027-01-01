package org.ffp.hbm1201nuclear.client.player;

import com.fireflytech.core.common.network.Network;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.capability.PlayerPropsCapability;
import org.ffp.hbm1201nuclear.common.network.PlayerKeyPacket;
import org.lwjgl.glfw.GLFW;

/**
 * Old {@code HbmKeybinds}: the jetpack toggle ({@code C}) and the dash key (left shift, the old
 * {@code dashKey} default).
 *
 * <p>The jump key is polled every client tick because the server needs to know whether the jetpack
 * is firing; all three keys are sent only on change, exactly like the old {@code KeybindPacket}.</p>
 */
public final class ArmorKeybinds {

    public static final String CATEGORY = "key.categories.hbm1201nuclear";

    public static final KeyMapping TOGGLE_JETPACK = new KeyMapping(
        "key.hbm1201nuclear.toggle_jetpack", KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyMapping DASH = new KeyMapping(
        "key.hbm1201nuclear.dash", KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_SHIFT, CATEGORY);
    public static final KeyMapping TOGGLE_MAGNET = new KeyMapping(
        "key.hbm1201nuclear.toggle_magnet", KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping TOGGLE_HUD = new KeyMapping(
        "key.hbm1201nuclear.toggle_hud", KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);

    private ArmorKeybinds() {}

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_JETPACK);
        event.register(DASH);
        event.register(TOGGLE_MAGNET);
        event.register(TOGGLE_HUD);
    }

    @Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
        bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Events {

        private Events() {}

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            // START runs before the world tick, so the armour items see this tick's key state.
            if (event.phase != TickEvent.Phase.START) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;
            HbmPlayerProps props = PlayerPropsCapability.get(mc.player);
            if (props == null) return;

            sync(props, HbmPlayerProps.Key.JETPACK, mc.options.keyJump.isDown());
            sync(props, HbmPlayerProps.Key.DASH, DASH.isDown());
            sync(props, HbmPlayerProps.Key.TOGGLE_JETPACK, TOGGLE_JETPACK.isDown());
            sync(props, HbmPlayerProps.Key.TOGGLE_MAGNET, TOGGLE_MAGNET.isDown());
            sync(props, HbmPlayerProps.Key.TOGGLE_HUD, TOGGLE_HUD.isDown());
        }

        private static void sync(HbmPlayerProps props, HbmPlayerProps.Key key, boolean down) {
            if (props.keyDown(key) == down) return;
            props.setKeyDown(key, down);
            Network.CHANNEL.sendToServer(new PlayerKeyPacket(key.ordinal(), down));
        }
    }
}
