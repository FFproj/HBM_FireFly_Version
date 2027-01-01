package org.ffp.hbm1201nuclear.client.player;

import net.minecraft.client.Minecraft;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.capability.PlayerPropsCapability;
import org.ffp.hbm1201nuclear.common.network.PlayerPropsPacket;

/** Client mirror of the authoritative toggles (old {@code ExtPropPacket} handler). */
public final class PlayerPropsClientData {

    private PlayerPropsClientData() {}

    public static void apply(PlayerPropsPacket msg) {
        if (Minecraft.getInstance().player == null) return;
        HbmPlayerProps props = PlayerPropsCapability.get(Minecraft.getInstance().player);
        if (props == null) return;
        props.setHudEnabled(msg.hud());
        props.setBackpackEnabled(msg.backpack());
        props.setMagnetEnabled(msg.magnet());
    }
}
