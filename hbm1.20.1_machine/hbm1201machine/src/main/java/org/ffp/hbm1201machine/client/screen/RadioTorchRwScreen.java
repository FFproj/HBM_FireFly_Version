package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Shared old {@code GUIScreenRadioTorch}: channel, 16 remap fields, map/polling/save. */
public abstract class RadioTorchRwScreen<T extends BaseMenu> extends BaseScreen<T> {

    private static final int FIELD_H = 14;
    private final ResourceLocation texture;
    private final EditBox[] remap = new EditBox[16];
    private EditBox channel;
    private boolean customMap;
    private boolean polling;

    protected RadioTorchRwScreen(T menu, Inventory inventory, Component title,
                                 ResourceLocation texture) {
        super(menu, inventory, title);
        this.texture = texture;
        this.imageWidth = 256;
        this.imageHeight = 204;
        this.background = texture;
    }

    protected abstract String channelValue();
    protected abstract boolean pollingValue();
    protected abstract boolean customMapValue();
    protected abstract String mappingValue(int index);
    protected abstract void sendConfig(String channel, boolean polling, boolean customMap,
                                       String[] mapping);

    @Override
    protected void init() {
        super.init();
        customMap = customMapValue();
        polling = pollingValue();
        channel = new EditBox(font, leftPos + 29, topPos + 21, 82, FIELD_H,
            Component.empty());
        channel.setBordered(false);
        channel.setTextColor(0x00FF00);
        channel.setMaxLength(15);
        channel.setValue(channelValue());
        addRenderableWidget(channel);
        for (int i = 0; i < 16; i++) {
            remap[i] = new EditBox(font, leftPos + 29 + 130 * (i / 8),
                topPos + 57 + 18 * (i % 8), 46, FIELD_H, Component.empty());
            remap[i].setBordered(false);
            remap[i].setTextColor(0x00FF00);
            remap[i].setMaxLength(32);
            remap[i].setValue(mappingValue(i));
            addRenderableWidget(remap[i]);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        blit(graphics, texture, leftPos, topPos, 0, 0, imageWidth, customMap ? 204 : 35);
        if (!customMap) {
            blit(graphics, texture, leftPos, topPos + 35, 0, 197, imageWidth, 7);
        }
        renderPanel(graphics, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (customMap) {
            blit(graphics, texture, leftPos + 137, topPos + 17, 0, 204, 18, 18);
            if (polling) blit(graphics, texture, leftPos + 173, topPos + 17, 0, 222, 18, 18);
        } else if (polling) {
            blit(graphics, texture, leftPos + 173, topPos + 17, 0, 222, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6,
            0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (inside(mouseX, mouseY, leftPos + 137, topPos + 17, 18, 18)) {
            customMap = !customMap;
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 173, topPos + 17, 18, 18)) {
            polling = !polling;
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 209, topPos + 17, 18, 18)) {
            String[] mapping = new String[16];
            for (int i = 0; i < 16; i++) mapping[i] = remap[i].getValue();
            sendConfig(channel.getValue(), polling, customMap, mapping);
            playButtonClick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        EditBox[] all = new EditBox[17];
        all[0] = channel;
        System.arraycopy(remap, 0, all, 1, 16);
        if (handleFieldKey(keyCode, scanCode, modifiers, all)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (channel != null && channel.isFocused()
            && channel.charTyped(codePoint, modifiers)) return true;
        for (EditBox box : remap) {
            if (box != null && box.isFocused() && box.charTyped(codePoint, modifiers)) {
                return true;
            }
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + 137, topPos + 17, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, customMap
                ? Component.translatable("gui.hbm1201machine.radio.custom_mapping")
                : Component.translatable("gui.hbm1201machine.radio.passthrough"));
        } else if (inside(mouseX, mouseY, leftPos + 173, topPos + 17, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, polling
                ? Component.translatable("gui.hbm1201machine.radio.polling")
                : Component.translatable("gui.hbm1201machine.radio.state_change"));
        } else if (inside(mouseX, mouseY, leftPos + 209, topPos + 17, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.save_settings"));
        }
    }

    protected boolean inside(double mouseX, double mouseY, int x, int y,
                             int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
