package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkLeverMenu;
import org.ffp.hbm1201machine.common.network.RbmkLeverConfigPacket;
import org.ffp.hbm1201machine.common.rbmk.RbmkLeverBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkLeverUnit;

/** Old {@code gui_rbmk_lever.png}: two RTTY levers with ON/OFF commands. */
public class RbmkLeverScreen extends BaseScreen<RbmkLeverMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rbmk_lever.png");

    private final EditBox[] labels = new EditBox[RbmkLeverBlockEntity.UNIT_COUNT];
    private final EditBox[] channels = new EditBox[RbmkLeverBlockEntity.UNIT_COUNT];
    private final EditBox[] commandsOn = new EditBox[RbmkLeverBlockEntity.UNIT_COUNT];
    private final EditBox[] commandsOff = new EditBox[RbmkLeverBlockEntity.UNIT_COUNT];
    private final boolean[] active = new boolean[RbmkLeverBlockEntity.UNIT_COUNT];
    private final boolean[] polling = new boolean[RbmkLeverBlockEntity.UNIT_COUNT];

    public RbmkLeverScreen(RbmkLeverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 150;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        RbmkLeverUnit[] units = units();
        for (int i = 0; i < RbmkLeverBlockEntity.UNIT_COUNT; i++) {
            RbmkLeverUnit unit = units[i];
            active[i] = unit.active();
            polling[i] = unit.polling();
            channels[i] = field(leftPos + 31, topPos + 59 + i * 54, 64,
                RbmkLeverUnit.CHANNEL_LENGTH, unit.channel());
            labels[i] = field(leftPos + 179, topPos + 59 + i * 54, 64, 15,
                unit.label());
            commandsOn[i] = field(leftPos + 49, topPos + 77 + i * 54, 73,
                RbmkLeverUnit.COMMAND_LENGTH, unit.commandOn());
            commandsOff[i] = field(leftPos + 170, topPos + 77 + i * 54, 73,
                RbmkLeverUnit.COMMAND_LENGTH, unit.commandOff());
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

    private RbmkLeverUnit[] units() {
        RbmkLeverBlockEntity lever = menu.lever();
        if (lever != null) return lever.levers();
        RbmkLeverUnit[] fallback = new RbmkLeverUnit[RbmkLeverBlockEntity.UNIT_COUNT];
        for (int i = 0; i < fallback.length; i++) fallback[i] = new RbmkLeverUnit(i);
        return fallback;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int i = 0; i < RbmkLeverBlockEntity.UNIT_COUNT; i++) {
            int y = topPos + i * 54;
            if (active[i]) blit(graphics, TEXTURE, leftPos + 111, y + 54,
                18, 150, 16, 16);
            if (polling[i]) blit(graphics, TEXTURE, leftPos + 128, y + 53,
                0, 150, 18, 18);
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
        for (int i = 0; i < RbmkLeverBlockEntity.UNIT_COUNT; i++) {
            int y = topPos + i * 54;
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
        String[] labelValues = new String[RbmkLeverBlockEntity.UNIT_COUNT];
        String[] channelValues = new String[RbmkLeverBlockEntity.UNIT_COUNT];
        String[] onValues = new String[RbmkLeverBlockEntity.UNIT_COUNT];
        String[] offValues = new String[RbmkLeverBlockEntity.UNIT_COUNT];
        for (int i = 0; i < RbmkLeverBlockEntity.UNIT_COUNT; i++) {
            if (active[i]) activeMask |= 1 << i;
            if (polling[i]) pollingMask |= 1 << i;
            labelValues[i] = labels[i].getValue();
            channelValues[i] = channels[i].getValue();
            onValues[i] = commandsOn[i].getValue();
            offValues[i] = commandsOff[i].getValue();
        }
        Network.CHANNEL.sendToServer(new RbmkLeverConfigPacket(menu.position(),
            activeMask, pollingMask, labelValues, channelValues, onValues, offValues));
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
        EditBox[] all = new EditBox[RbmkLeverBlockEntity.UNIT_COUNT * 4];
        for (int i = 0; i < RbmkLeverBlockEntity.UNIT_COUNT; i++) {
            int base = i * 4;
            all[base] = labels[i];
            all[base + 1] = channels[i];
            all[base + 2] = commandsOn[i];
            all[base + 3] = commandsOff[i];
        }
        return all;
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        RbmkLeverBlockEntity lever = menu.lever();
        if (lever == null) return;
        for (int i = 0; i < RbmkLeverBlockEntity.UNIT_COUNT; i++) {
            if (inside(mouseX, mouseY, leftPos + 111, topPos + i * 54 + 54, 16, 16)) {
                RbmkLeverUnit unit = lever.levers()[i];
                tooltip(graphics, mouseX, mouseY,
                    Component.literal(unit.label() + (unit.state() ? "  [ON]" : "  [OFF]")),
                    Component.translatable("gui.hbm1201machine.rbmk.channel", unit.channel().isEmpty() ? Component.translatable("gui.hbm1201machine.rbmk.none").getString() : unit.channel()));
                return;
            }
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
