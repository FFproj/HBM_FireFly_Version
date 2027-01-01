package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkKeypadMenu;
import org.ffp.hbm1201machine.common.network.RbmkKeypadConfigPacket;
import org.ffp.hbm1201machine.common.rbmk.RbmkKeypadBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkKeypadUnit;

/** Old {@code gui_rbmk_keypad.png}: four RTTY command keys. */
public class RbmkKeypadScreen extends BaseScreen<RbmkKeypadMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rbmk_keypad.png");

    private final EditBox[] colors = new EditBox[RbmkKeypadBlockEntity.UNIT_COUNT];
    private final EditBox[] labels = new EditBox[RbmkKeypadBlockEntity.UNIT_COUNT];
    private final EditBox[] channels = new EditBox[RbmkKeypadBlockEntity.UNIT_COUNT];
    private final EditBox[] commands = new EditBox[RbmkKeypadBlockEntity.UNIT_COUNT];
    private final boolean[] active = new boolean[RbmkKeypadBlockEntity.UNIT_COUNT];
    private final boolean[] polling = new boolean[RbmkKeypadBlockEntity.UNIT_COUNT];

    public RbmkKeypadScreen(RbmkKeypadMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 204;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        RbmkKeypadUnit[] units = units();
        for (int i = 0; i < RbmkKeypadBlockEntity.UNIT_COUNT; i++) {
            RbmkKeypadUnit unit = units[i];
            active[i] = unit.active();
            polling[i] = unit.polling();
            colors[i] = field(leftPos + 31, topPos + 59 + i * 36, 64, 6,
                String.format("%06x", unit.color()));
            labels[i] = field(leftPos + 179, topPos + 59 + i * 36, 64, 15,
                unit.label());
            channels[i] = field(leftPos + 31, topPos + 77 + i * 36, 64,
                RbmkKeypadUnit.CHANNEL_LENGTH, unit.channel());
            commands[i] = field(leftPos + 125, topPos + 77 + i * 36, 118,
                RbmkKeypadUnit.COMMAND_LENGTH, unit.command());
        }
    }

    private EditBox field(int x, int y, int width, int maxLength, String value) {
        EditBox box = new EditBox(font, x, y, width, 14, Component.empty());
        box.setBordered(false);
        box.setTextColor(0x00FF00);
        box.setMaxLength(maxLength);
        box.setValue(value == null ? "" : value);
        addRenderableWidget(box);
        return box;
    }

    private RbmkKeypadUnit[] units() {
        RbmkKeypadBlockEntity keypad = menu.keypad();
        if (keypad != null) return keypad.keys();
        RbmkKeypadUnit[] fallback = new RbmkKeypadUnit[RbmkKeypadBlockEntity.UNIT_COUNT];
        for (int i = 0; i < fallback.length; i++) fallback[i] = new RbmkKeypadUnit(i);
        return fallback;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int i = 0; i < RbmkKeypadBlockEntity.UNIT_COUNT; i++) {
            int y = topPos + i * 36;
            if (active[i]) blit(graphics, TEXTURE, leftPos + 111, y + 54,
                18, 204, 16, 16);
            if (polling[i]) blit(graphics, TEXTURE, leftPos + 128, y + 53,
                0, 204, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6,
            0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Custom hit boxes first: AbstractContainerScreen may consume the click before the
        // save/active/polling checks if we delegate first.
        for (int i = 0; i < RbmkKeypadBlockEntity.UNIT_COUNT; i++) {
            int y = topPos + i * 36;
            if (inside(mouseX, mouseY, leftPos + 111, y + 54, 16, 16)) {
                active[i] = !active[i];
                playButtonClick();
                return true;
            }
            if (inside(mouseX, mouseY, leftPos + 128, y + 53, 18, 18)) {
                polling[i] = !polling[i];
                playButtonClick();
                return true;
            }
        }
        if (inside(mouseX, mouseY, leftPos + 209, topPos + 17, 18, 18)) {
            send();
            playButtonClick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void send() {
        int activeMask = 0;
        int pollingMask = 0;
        int[] colorValues = new int[RbmkKeypadBlockEntity.UNIT_COUNT];
        String[] labelValues = new String[RbmkKeypadBlockEntity.UNIT_COUNT];
        String[] channelValues = new String[RbmkKeypadBlockEntity.UNIT_COUNT];
        String[] commandValues = new String[RbmkKeypadBlockEntity.UNIT_COUNT];
        for (int i = 0; i < RbmkKeypadBlockEntity.UNIT_COUNT; i++) {
            if (active[i]) activeMask |= 1 << i;
            if (polling[i]) pollingMask |= 1 << i;
            try {
                colorValues[i] = Integer.parseInt(colors[i].getValue(), 16) & 0xFFFFFF;
            } catch (NumberFormatException ex) {
                colorValues[i] = 0;
            }
            labelValues[i] = labels[i].getValue();
            channelValues[i] = channels[i].getValue();
            commandValues[i] = commands[i].getValue();
        }
        Network.CHANNEL.sendToServer(new RbmkKeypadConfigPacket(menu.position(),
            activeMask, pollingMask, colorValues, labelValues, channelValues,
            commandValues));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleFieldKey(keyCode, scanCode, modifiers, allFields())) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        for (EditBox box : allFields()) {
            if (box != null && box.isFocused()
                && box.charTyped(codePoint, modifiers)) return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    private EditBox[] allFields() {
        EditBox[] all = new EditBox[RbmkKeypadBlockEntity.UNIT_COUNT * 4];
        for (int i = 0; i < RbmkKeypadBlockEntity.UNIT_COUNT; i++) {
            int base = i * 4;
            all[base] = colors[i];
            all[base + 1] = labels[i];
            all[base + 2] = channels[i];
            all[base + 3] = commands[i];
        }
        return all;
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        RbmkKeypadBlockEntity keypad = menu.keypad();
        if (keypad == null) return;
        for (int i = 0; i < RbmkKeypadBlockEntity.UNIT_COUNT; i++) {
            if (inside(mouseX, mouseY, leftPos + 111, topPos + i * 36 + 54, 16, 16)) {
                RbmkKeypadUnit unit = keypad.keys()[i];
                tooltip(graphics, mouseX, mouseY,
                    Component.literal(unit.label()
                        + (unit.pressed() ? "  [PRESSED]" : "  [IDLE]")),
                    Component.translatable("gui.hbm1201machine.rbmk.channel", unit.channel().isEmpty() ? Component.translatable("gui.hbm1201machine.rbmk.none").getString() : unit.channel()),
                    Component.translatable("gui.hbm1201machine.rbmk.command", unit.command().isEmpty() ? Component.translatable("gui.hbm1201machine.rbmk.none").getString() : unit.command()));
                return;
            }
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
