package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.common.network.Network;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RadioTorchSenderMenu;
import org.ffp.hbm1201machine.common.network.RadioTorchSenderConfigPacket;
import org.ffp.hbm1201machine.common.ror.RadioTorchSenderBlockEntity;

/** Old {@code gui_rtty_sender.png}. */
public class RadioTorchSenderScreen extends RadioTorchRwScreen<RadioTorchSenderMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rtty_sender.png");

    public RadioTorchSenderScreen(RadioTorchSenderMenu menu, Inventory inventory,
                                  Component title) {
        super(menu, inventory, title, TEXTURE);
    }

    private RadioTorchSenderBlockEntity sender() { return menu.sender(); }

    @Override protected String channelValue() {
        return sender() == null ? "" : sender().channel();
    }
    @Override protected boolean pollingValue() {
        return sender() != null && sender().polling();
    }
    @Override protected boolean customMapValue() {
        return sender() != null && sender().customMap();
    }
    @Override protected String mappingValue(int index) {
        return sender() == null ? "" : sender().mapping(index);
    }
    @Override protected void sendConfig(String channel, boolean polling, boolean customMap,
                                        String[] mapping) {
        Network.CHANNEL.sendToServer(new RadioTorchSenderConfigPacket(menu.position(),
            channel, polling, customMap, mapping));
    }
}
