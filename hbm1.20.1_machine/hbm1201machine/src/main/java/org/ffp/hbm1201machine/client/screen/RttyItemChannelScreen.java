package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.common.network.Network;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.common.network.RttyItemChannelPacket;

/** Small channel editor shared by the RTTY pager and designator. */
public class RttyItemChannelScreen extends Screen {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rtty_controller.png");

    private final String initial;
    private final int slot;
    private EditBox channel;

    public RttyItemChannelScreen(int slot, String channel) {
        super(Component.translatable("container.hbm1201machine.rtty_channel"));
        this.slot = slot;
        this.initial = channel == null ? "" : channel;
    }

    @Override
    protected void init() {
        super.init();
        int left = (width - 256) / 2;
        int top = (height - 42) / 2;
        channel = new EditBox(font, left + 29, top + 21, 82, 14, Component.empty());
        channel.setBordered(false);
        channel.setTextColor(0x00FF00);
        channel.setMaxLength(15);
        channel.setValue(initial);
        addRenderableWidget(channel);
        setInitialFocus(channel);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = (width - 256) / 2;
        int top = (height - 42) / 2;
        RenderSystem.enableBlend();
        graphics.blit(TEXTURE, left, top, 0, 0, 256, 42);
        RenderSystem.disableBlend();
        graphics.drawString(font, title, left + (256 - font.width(title)) / 2,
            top + 6, 0x404040, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int left = (width - 256) / 2;
        int top = (height - 42) / 2;
        if (mouseX >= left + 209 && mouseX < left + 227
            && mouseY >= top + 17 && mouseY < top + 35) {
            Network.CHANNEL.sendToServer(new RttyItemChannelPacket(slot,
                channel.getValue()));
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            Network.CHANNEL.sendToServer(new RttyItemChannelPacket(slot,
                channel.getValue()));
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
