package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RadioTelexMenu;
import org.ffp.hbm1201machine.common.network.RadioTelexConfigPacket;
import org.ffp.hbm1201machine.common.ror.RadioTelexBlockEntity;

/**
 * Old {@code gui_telex.png}: five TX lines, five RX lines, special-character buttons and the
 * SND/SVE/PRT/CLS controls. Typing goes into the focused line; one character is sent per tick.
 */
public class RadioTelexScreen extends BaseScreen<RadioTelexMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_telex.png");
    private static final int LINES = RadioTelexBlockEntity.LINE_COUNT;

    private final String[] txBuffer = new String[LINES];
    private EditBox txFrequency;
    private EditBox rxFrequency;
    private int cursorLine;
    private boolean textFocus;

    public RadioTelexScreen(RadioTelexMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 244;
        this.background = TEXTURE;
    }

    private RadioTelexBlockEntity telex() { return menu.telex(); }

    @Override
    protected void init() {
        super.init();
        RadioTelexBlockEntity telex = telex();
        for (int i = 0; i < LINES; i++) {
            txBuffer[i] = telex == null ? "" : telex.txLine(i);
            if (!txBuffer[i].isEmpty()) cursorLine = i;
        }
        txFrequency = new EditBox(font, leftPos + 29, topPos + 110, 90, 14,
            Component.empty());
        txFrequency.setBordered(false);
        txFrequency.setTextColor(0x00FF00);
        txFrequency.setMaxLength(RadioTelexBlockEntity.CHANNEL_LENGTH);
        txFrequency.setValue(telex == null ? "" : telex.txChannel());
        addRenderableWidget(txFrequency);
        rxFrequency = new EditBox(font, leftPos + 29, topPos + 224, 90, 14,
            Component.empty());
        rxFrequency.setBordered(false);
        rxFrequency.setTextColor(0x00FF00);
        rxFrequency.setMaxLength(RadioTelexBlockEntity.CHANNEL_LENGTH);
        rxFrequency.setValue(telex == null ? "" : telex.rxChannel());
        addRenderableWidget(rxFrequency);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RadioTelexBlockEntity telex = telex();
        for (int line = 0; line < LINES; line++) {
            drawLine(graphics, txBuffer[line], 11, 11 + 14 * line);
        }
        if (telex != null) {
            for (int line = 0; line < LINES; line++) {
                drawLine(graphics, telex.rxLine(line), 11, 145 + 14 * line);
            }
        }
    }

    private void drawLine(GuiGraphics graphics, String text, int x, int y) {
        if (text == null) return;
        StringBuilder visible = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == RadioTelexBlockEntity.BELL) visible.append('B');
            else if (c == RadioTelexBlockEntity.PRINT) visible.append('P');
            else if (c == RadioTelexBlockEntity.CLEAR) visible.append('<');
            else if (c == RadioTelexBlockEntity.PAUSE) visible.append('W');
            else visible.append(c);
        }
        graphics.drawString(font, visible.toString(), x, y, 0x00FF00, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6,
            0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (inside(mouseX, mouseY, leftPos + 7, topPos + 7, 242, 74)) {
            textFocus = true;
            txFrequency.setFocused(false);
            rxFrequency.setFocused(false);
            return true;
        }
        char special = 0;
        if (inside(mouseX, mouseY, leftPos + 7, topPos + 85, 18, 18)) special = '\u0007';
        if (inside(mouseX, mouseY, leftPos + 27, topPos + 85, 18, 18)) special = '\u000c';
        if (inside(mouseX, mouseY, leftPos + 47, topPos + 85, 18, 18)) special = '\u007f';
        if (inside(mouseX, mouseY, leftPos + 67, topPos + 85, 18, 18)) special = '§';
        if (inside(mouseX, mouseY, leftPos + 87, topPos + 85, 18, 18)) special = '\u0016';
        if (special != 0) {
            append(special);
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 127, topPos + 105, 18, 18)
            || inside(mouseX, mouseY, leftPos + 127, topPos + 219, 18, 18)) {
            send("sve");
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 147, topPos + 105, 18, 18)) {
            send("snd");
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 167, topPos + 105, 18, 18)) {
            for (int i = 0; i < LINES; i++) txBuffer[i] = "";
            cursorLine = 0;
            send("");
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 147, topPos + 219, 18, 18)) {
            send("rxprt");
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 167, topPos + 219, 18, 18)) {
            send("rxcls");
            playButtonClick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void append(char character) {
        String line = txBuffer[cursorLine];
        if (line.length() < RadioTelexBlockEntity.LINE_WIDTH) {
            txBuffer[cursorLine] = line + character;
        }
        textFocus = true;
        txFrequency.setFocused(false);
        rxFrequency.setFocused(false);
    }

    private void send(String command) {
        Network.CHANNEL.sendToServer(new RadioTelexConfigPacket(menu.position(),
            txFrequency.getValue(), rxFrequency.getValue(), txBuffer, command));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        EditBox[] fields = {txFrequency, rxFrequency};
        if (handleFieldKey(keyCode, scanCode, modifiers, fields)) return true;
        if (textFocus) {
            if (keyCode == 256) {
                textFocus = false;
                return true;
            }
            if (keyCode == 265) {
                cursorLine = Math.max(0, cursorLine - 1);
                return true;
            }
            if (keyCode == 264) {
                cursorLine = Math.min(LINES - 1, cursorLine + 1);
                return true;
            }
            if (keyCode == 259 && !txBuffer[cursorLine].isEmpty()) {
                txBuffer[cursorLine] = txBuffer[cursorLine].substring(0,
                    txBuffer[cursorLine].length() - 1);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (txFrequency != null && txFrequency.isFocused()
            && txFrequency.charTyped(codePoint, modifiers)) return true;
        if (rxFrequency != null && rxFrequency.isFocused()
            && rxFrequency.charTyped(codePoint, modifiers)) return true;
        if (textFocus && (codePoint >= ' ' && codePoint != 127)) {
            append(codePoint);
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void onClose() {
        send("");
        super.onClose();
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        tooltipAt(graphics, mouseX, mouseY, 7, 85, "gui.hbm1201machine.radio_telex.bell");
        tooltipAt(graphics, mouseX, mouseY, 27, 85, "gui.hbm1201machine.radio_telex.print");
        tooltipAt(graphics, mouseX, mouseY, 47, 85, "gui.hbm1201machine.radio_telex.clear_screen");
        tooltipAt(graphics, mouseX, mouseY, 67, 85, "gui.hbm1201machine.radio_telex.format");
        tooltipAt(graphics, mouseX, mouseY, 87, 85, "gui.hbm1201machine.radio_telex.pause");
        tooltipAt(graphics, mouseX, mouseY, 127, 105, "gui.hbm1201machine.radio_telex.save_id");
        tooltipAt(graphics, mouseX, mouseY, 147, 105, "gui.hbm1201machine.radio_telex.send_message");
        tooltipAt(graphics, mouseX, mouseY, 167, 105, "gui.hbm1201machine.radio_telex.delete_buffer");
        tooltipAt(graphics, mouseX, mouseY, 127, 219, "gui.hbm1201machine.radio_telex.save_id");
        tooltipAt(graphics, mouseX, mouseY, 147, 219, "gui.hbm1201machine.radio_telex.print_message");
        tooltipAt(graphics, mouseX, mouseY, 167, 219, "gui.hbm1201machine.radio_telex.clear_screen");
    }

    private void tooltipAt(GuiGraphics graphics, int mouseX, int mouseY, int x, int y,
                           String text) {
        if (inside(mouseX, mouseY, leftPos + x, topPos + y, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(text));
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
