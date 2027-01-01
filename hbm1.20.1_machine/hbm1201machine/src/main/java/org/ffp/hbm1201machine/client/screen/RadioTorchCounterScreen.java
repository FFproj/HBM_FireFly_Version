package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RadioTorchCounterMenu;
import org.ffp.hbm1201machine.common.network.RadioTorchCounterConfigPacket;
import org.ffp.hbm1201machine.common.ror.RadioTorchCounterBlockEntity;

/** Old {@code gui_rtty_counter.png}: three filter slots, three channels, polling/save. */
public class RadioTorchCounterScreen extends BaseScreen<RadioTorchCounterMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rtty_counter.png");
    private static final int COUNT = RadioTorchCounterBlockEntity.CHANNEL_COUNT;

    private final EditBox[] channels = new EditBox[COUNT];
    private boolean polling;

    public RadioTorchCounterScreen(RadioTorchCounterMenu menu, Inventory inventory,
                                   Component title) {
        super(menu, inventory, title);
        this.imageWidth = 218;
        this.imageHeight = 238;
        this.background = TEXTURE;
    }

    private RadioTorchCounterBlockEntity counter() { return menu.counter(); }

    @Override
    protected void init() {
        super.init();
        RadioTorchCounterBlockEntity counter = counter();
        polling = counter != null && counter.polling();
        for (int i = 0; i < COUNT; i++) {
            channels[i] = new EditBox(font, leftPos + 29, topPos + 21 + 44 * i, 86, 14,
                Component.empty());
            channels[i].setBordered(false);
            channels[i].setTextColor(0x00FF00);
            channels[i].setMaxLength(RadioTorchCounterBlockEntity.CHANNEL_LENGTH);
            channels[i].setValue(counter == null ? "" : counter.channel(i));
            addRenderableWidget(channels[i]);
        }
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (polling) {
            blit(graphics, TEXTURE, leftPos + 193, topPos + 8, 218, 0, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (184 - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 16,
            imageHeight - 96 + 2, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (inside(mouseX, mouseY, leftPos + 193, topPos + 8, 18, 18)) {
            polling = !polling;
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 193, topPos + 30, 18, 18)) {
            String[] values = new String[COUNT];
            for (int i = 0; i < COUNT; i++) values[i] = channels[i].getValue();
            Network.CHANNEL.sendToServer(new RadioTorchCounterConfigPacket(menu.position(),
                polling, values));
            playButtonClick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleFieldKey(keyCode, scanCode, modifiers, channels)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        for (EditBox box : channels) {
            if (box != null && box.isFocused() && box.charTyped(codePoint, modifiers)) {
                return true;
            }
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + 193, topPos + 8, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, polling
                ? Component.translatable("gui.hbm1201machine.radio.polling")
                : Component.translatable("gui.hbm1201machine.radio.state_change"));
        } else if (inside(mouseX, mouseY, leftPos + 193, topPos + 30, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.save_settings"));
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
