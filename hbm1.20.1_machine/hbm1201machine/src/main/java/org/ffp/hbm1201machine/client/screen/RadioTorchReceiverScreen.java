package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.common.network.Network;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RadioTorchReceiverMenu;
import org.ffp.hbm1201machine.common.network.RadioTorchReceiverConfigPacket;
import org.ffp.hbm1201machine.common.ror.RadioTorchReceiverBlockEntity;

/** Old {@code gui_rtty_receiver.png}. */
public class RadioTorchReceiverScreen extends RadioTorchRwScreen<RadioTorchReceiverMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rtty_receiver.png");

    public RadioTorchReceiverScreen(RadioTorchReceiverMenu menu, Inventory inventory,
                                    Component title) {
        super(menu, inventory, title, TEXTURE);
    }

    private RadioTorchReceiverBlockEntity receiver() { return menu.receiver(); }

    @Override protected String channelValue() {
        return receiver() == null ? "" : receiver().channel();
    }
    @Override protected boolean pollingValue() {
        return receiver() != null && receiver().polling();
    }
    @Override protected boolean customMapValue() {
        return receiver() != null && receiver().customMap();
    }
    @Override protected String mappingValue(int index) {
        return receiver() == null ? "" : receiver().mapping(index);
    }
    @Override protected void sendConfig(String channel, boolean polling, boolean customMap,
                                        String[] mapping) {
        Network.CHANNEL.sendToServer(new RadioTorchReceiverConfigPacket(menu.position(),
            channel, polling, customMap, mapping));
    }
}
