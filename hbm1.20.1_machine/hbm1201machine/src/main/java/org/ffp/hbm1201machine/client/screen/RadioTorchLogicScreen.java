package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RadioTorchLogicMenu;
import org.ffp.hbm1201machine.common.network.RadioTorchLogicConfigPacket;
import org.ffp.hbm1201machine.common.ror.RadioTorchLogicBlockEntity;

/**
 * Old {@code gui_rtty_logic_receiver.png}: 16 comparison rows. Clicking the operator icon cycles
 * through the numeric/string operators; the scroll wheel also moves it.
 */
public class RadioTorchLogicScreen extends BaseScreen<RadioTorchLogicMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rtty_logic_receiver.png");
    private static final int ROWS = RadioTorchLogicBlockEntity.ROW_COUNT;

    private final EditBox[] mapping = new EditBox[ROWS];
    private final int[] conditions = new int[ROWS];
    private EditBox channel;
    private boolean polling;
    private boolean descending;

    public RadioTorchLogicScreen(RadioTorchLogicMenu menu, Inventory inventory,
                                 Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 204;
        this.background = TEXTURE;
    }

    private RadioTorchLogicBlockEntity logic() { return menu.logic(); }

    @Override
    protected void init() {
        super.init();
        RadioTorchLogicBlockEntity logic = logic();
        polling = logic != null && logic.polling();
        descending = logic != null && logic.descending();
        channel = new EditBox(font, leftPos + 29, topPos + 21, 82, 14, Component.empty());
        channel.setBordered(false);
        channel.setTextColor(0x00FF00);
        channel.setMaxLength(15);
        channel.setValue(logic == null ? "" : logic.channel());
        addRenderableWidget(channel);
        for (int i = 0; i < ROWS; i++) {
            mapping[i] = new EditBox(font, leftPos + 29 + 130 * (i / 8),
                topPos + 57 + 18 * (i % 8), 46, 14, Component.empty());
            mapping[i].setBordered(false);
            mapping[i].setTextColor(0x00FF00);
            mapping[i].setMaxLength(15);
            mapping[i].setValue(logic == null ? "" : logic.mapping(i));
            conditions[i] = logic == null ? 0 : logic.condition(i);
            addRenderableWidget(mapping[i]);
        }
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (descending) blit(graphics, TEXTURE, leftPos + 137, topPos + 17, 0, 204, 18, 18);
        if (polling) blit(graphics, TEXTURE, leftPos + 173, topPos + 17, 0, 222, 18, 18);
        for (int i = 0; i < ROWS; i++) {
            int x = leftPos + 7 + 130 * (i / 8);
            int y = topPos + 53 + 18 * (i % 8);
            if (mapping[i].getValue().isEmpty()) {
                if (conditions[i] != 0) {
                    blit(graphics, TEXTURE, x, y, 18 + conditions[i] * 18, 222, 18, 18);
                }
            } else {
                blit(graphics, TEXTURE, x, y, 18 + conditions[i] * 18, 204, 18, 18);
                blit(graphics, TEXTURE, x + 78, y + 4, 198, 204, 14, 10);
            }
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
            descending = !descending;
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 173, topPos + 17, 18, 18)) {
            polling = !polling;
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 209, topPos + 17, 18, 18)) {
            send();
            playButtonClick();
            return true;
        }
        for (int i = 0; i < ROWS; i++) {
            int x = leftPos + 7 + 130 * (i / 8);
            int y = topPos + 53 + 18 * (i % 8);
            if (inside(mouseX, mouseY, x, y, 18, 18)) {
                conditions[i] = (conditions[i] + 1) % 10;
                playButtonClick();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        for (int i = 0; i < ROWS; i++) {
            int x = leftPos + 7 + 130 * (i / 8);
            int y = topPos + 53 + 18 * (i % 8);
            if (inside(mouseX, mouseY, x, y, 18, 18)) {
                conditions[i] = (conditions[i] + (delta > 0 ? 1 : 9)) % 10;
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private void send() {
        String[] values = new String[ROWS];
        for (int i = 0; i < ROWS; i++) values[i] = mapping[i].getValue();
        Network.CHANNEL.sendToServer(new RadioTorchLogicConfigPacket(menu.position(),
            channel.getValue(), polling, descending, values, conditions));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        EditBox[] all = new EditBox[ROWS + 1];
        all[0] = channel;
        System.arraycopy(mapping, 0, all, 1, ROWS);
        if (handleFieldKey(keyCode, scanCode, modifiers, all)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (channel != null && channel.isFocused()
            && channel.charTyped(codePoint, modifiers)) return true;
        for (EditBox box : mapping) {
            if (box != null && box.isFocused() && box.charTyped(codePoint, modifiers)) {
                return true;
            }
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + 137, topPos + 17, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, descending
                ? Component.translatable("gui.hbm1201machine.radio.descending")
                : Component.translatable("gui.hbm1201machine.radio.ascending"));
        } else if (inside(mouseX, mouseY, leftPos + 173, topPos + 17, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, polling
                ? Component.translatable("gui.hbm1201machine.radio.polling")
                : Component.translatable("gui.hbm1201machine.radio.state_change"));
        } else if (inside(mouseX, mouseY, leftPos + 209, topPos + 17, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.save_settings"));
        }
        for (int i = 0; i < ROWS; i++) {
            int x = leftPos + 7 + 130 * (i / 8);
            int y = topPos + 53 + 18 * (i % 8);
            if (inside(mouseX, mouseY, x, y, 18, 18)) {
                tooltip(graphics, mouseX, mouseY,
                    Component.literal(RadioTorchLogicBlockEntity.conditionName(conditions[i])));
                return;
            }
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
