package org.ffp.hbm1201nuclear.common.capability;

import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Registers {@link HbmPlayerProps} with the capability manager (mod bus). */
@Mod.EventBusSubscriber(modid = org.ffp.hbm1201machine.Hbm1201machine.MODID,
    bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PlayerPropsSetup {

    private PlayerPropsSetup() {}

    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(HbmPlayerProps.class);
    }
}
