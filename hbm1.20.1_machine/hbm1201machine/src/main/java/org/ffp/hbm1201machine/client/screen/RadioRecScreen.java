package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.common.machine.behavior.RadioRecBehavior;
import org.ffp.hbm1201machine.common.menu.RadioRecMenu;
import org.ffp.hbm1201machine.common.network.RadioControlPacket;

/**
 * Old {@code GUIRadioRec} (220x42): a green frequency field, "Save Settings" and "Toggle"
 * buttons, and an 18x18 "on" overlay blitted from (0,42) of {@code gui_radio.png}. The sheet has
 * no player-inventory panel, so only the title is drawn as a label.
 */
public class RadioRecScreen extends BaseScreen<RadioRecMenu> {

    private static final int SAVE_X = 137;
    private static final int TOGGLE_X = 173;
    private static final int BUTTON_Y = 17;
    private static final int BUTTON = 18;
    private static final int FIELD_X = 29;
    private static final int FIELD_Y = 21;
    private static final int FIELD_W = 82;
    private static final int FIELD_H = 14;

    private EditBox frequency;

    public RadioRecScreen(RadioRecMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 220;
        this.imageHeight = 42;
        this.background = MachineGuiTextures.RADIO;
    }

    @Override
    protected void init() {
        super.init();
        frequency = new EditBox(font, leftPos + FIELD_X, topPos + FIELD_Y, FIELD_W, FIELD_H,
            Component.empty());
        frequency.setMaxLength(RadioRecBehavior.MAX_CHANNEL_LENGTH);
        frequency.setBordered(false);
        frequency.setTextColor(0x00FF00);
        frequency.setValue(menu.channel());
        addRenderableWidget(frequency);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (menu.on()) {
            // Old drawTexturedModalRect(guiLeft + 173, guiTop + 17, 0, 42, 18, 18).
            graphics.blit(background, leftPos + TOGGLE_X, topPos + BUTTON_Y, 0, 42, BUTTON, BUTTON);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // No player inventory in the old 220x42 panel.
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(SAVE_X, BUTTON_Y, BUTTON, BUTTON, mouseX, mouseY)) {
            graphics.renderTooltip(font,
                Component.translatable("gui.hbm1201machine.radiorec.save"), mouseX, mouseY);
        } else if (isHovering(TOGGLE_X, BUTTON_Y, BUTTON, BUTTON, mouseX, mouseY)) {
            graphics.renderTooltip(font,
                Component.translatable("gui.hbm1201machine.radiorec.toggle"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(SAVE_X, BUTTON_Y, BUTTON, BUTTON, mouseX, mouseY)) {
            playButtonClick();
            send(frequency == null ? "" : frequency.getValue(), menu.on());
            return true;
        }
        if (button == 0 && isHovering(TOGGLE_X, BUTTON_Y, BUTTON, BUTTON, mouseX, mouseY)) {
            playButtonClick();
            // Toggle keeps the saved channel; unsaved field edits are not applied.
            send(menu.channel(), !menu.on());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void send(String channel, boolean on) {
        Network.CHANNEL.sendToServer(new RadioControlPacket(menu.pos(), channel, on));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (frequency != null && frequency.isFocused() && keyCode != 256
            && frequency.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (frequency != null && frequency.isFocused()
            && frequency.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }
}
