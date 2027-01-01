package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkNumitronMenu;
import org.ffp.hbm1201machine.common.network.RbmkNumitronConfigPacket;
import org.ffp.hbm1201machine.common.rbmk.RbmkNumitronBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkNumitronUnit;

/** Old {@code gui_rbmk_numitron.png}: two RTTY seven-segment channels. */
public class RbmkNumitronScreen extends BaseScreen<RbmkNumitronMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rbmk_numitron.png");

    private final EditBox[] labels = new EditBox[RbmkNumitronBlockEntity.UNIT_COUNT];
    private final EditBox[] channels = new EditBox[RbmkNumitronBlockEntity.UNIT_COUNT];
    private final boolean[] active = new boolean[RbmkNumitronBlockEntity.UNIT_COUNT];
    private final boolean[] polling = new boolean[RbmkNumitronBlockEntity.UNIT_COUNT];
    private final boolean[] shorten = new boolean[RbmkNumitronBlockEntity.UNIT_COUNT];
    private final boolean[] leading = new boolean[RbmkNumitronBlockEntity.UNIT_COUNT];

    public RbmkNumitronScreen(RbmkNumitronMenu menu, Inventory inventory,
                              Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 150;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        RbmkNumitronUnit[] units = units();
        for (int i = 0; i < RbmkNumitronBlockEntity.UNIT_COUNT; i++) {
            RbmkNumitronUnit unit = units[i];
            active[i] = unit.active();
            polling[i] = unit.polling();
            shorten[i] = unit.shortenNumber();
            leading[i] = unit.leadingZeroes();
            labels[i] = field(leftPos + 31, topPos + 77 + i * 54, 77, 30,
                unit.label());
            channels[i] = field(leftPos + 31, topPos + 59 + i * 54, 77,
                RbmkNumitronUnit.CHANNEL_LENGTH, unit.channel());
        }
    }

    private EditBox field(int x, int y, int width, int maxLength, String value) {
        EditBox box = new EditBox(font, x, y, width, 14, Component.empty());
        box.setBordered(false);
        box.setTextColor(0xFFFFFF);
        box.setMaxLength(maxLength);
        box.setValue(value == null ? "" : value);
        addRenderableWidget(box);
        return box;
    }

    private RbmkNumitronUnit[] units() {
        RbmkNumitronBlockEntity display = menu.display();
        if (display != null) return display.displays();
        RbmkNumitronUnit[] fallback =
            new RbmkNumitronUnit[RbmkNumitronBlockEntity.UNIT_COUNT];
        for (int i = 0; i < fallback.length; i++) fallback[i] = new RbmkNumitronUnit(i);
        return fallback;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int i = 0; i < RbmkNumitronBlockEntity.UNIT_COUNT; i++) {
            int y = topPos + i * 54;
            if (active[i]) blit(graphics, TEXTURE, leftPos + 124, y + 54,
                18, 150, 16, 16);
            if (polling[i]) blit(graphics, TEXTURE, leftPos + 159, y + 53,
                0, 150, 18, 18);
            if (shorten[i]) blit(graphics, TEXTURE, leftPos + 195, y + 53,
                34, 150, 18, 18);
            if (leading[i]) blit(graphics, TEXTURE, leftPos + 231, y + 53,
                52, 150, 18, 18);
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
        for (int i = 0; i < RbmkNumitronBlockEntity.UNIT_COUNT; i++) {
            int y = topPos + i * 54;
            if (inside(mouseX, mouseY, leftPos + 124, y + 54, 16, 16)) {
                active[i] = !active[i];
                playButtonClick();
                return true;
            }
            if (inside(mouseX, mouseY, leftPos + 159, y + 53, 18, 18)) {
                polling[i] = !polling[i];
                playButtonClick();
                return true;
            }
            if (inside(mouseX, mouseY, leftPos + 195, y + 53, 18, 18)) {
                shorten[i] = !shorten[i];
                playButtonClick();
                return true;
            }
            if (inside(mouseX, mouseY, leftPos + 231, y + 53, 18, 18)) {
                leading[i] = !leading[i];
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
        int shortenMask = 0;
        int leadingMask = 0;
        String[] labelValues = new String[RbmkNumitronBlockEntity.UNIT_COUNT];
        String[] channelValues = new String[RbmkNumitronBlockEntity.UNIT_COUNT];
        for (int i = 0; i < RbmkNumitronBlockEntity.UNIT_COUNT; i++) {
            if (active[i]) activeMask |= 1 << i;
            if (polling[i]) pollingMask |= 1 << i;
            if (shorten[i]) shortenMask |= 1 << i;
            if (leading[i]) leadingMask |= 1 << i;
            labelValues[i] = labels[i].getValue();
            channelValues[i] = channels[i].getValue();
        }
        Network.CHANNEL.sendToServer(new RbmkNumitronConfigPacket(menu.position(),
            activeMask, pollingMask, shortenMask, leadingMask, labelValues,
            channelValues));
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
        EditBox[] all = new EditBox[RbmkNumitronBlockEntity.UNIT_COUNT * 2];
        for (int i = 0; i < RbmkNumitronBlockEntity.UNIT_COUNT; i++) {
            all[i * 2] = labels[i];
            all[i * 2 + 1] = channels[i];
        }
        return all;
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        RbmkNumitronBlockEntity display = menu.display();
        if (display == null) return;
        for (int i = 0; i < RbmkNumitronBlockEntity.UNIT_COUNT; i++) {
            if (inside(mouseX, mouseY, leftPos + 124, topPos + i * 54 + 54, 16, 16)) {
                RbmkNumitronUnit unit = display.displays()[i];
                tooltip(graphics, mouseX, mouseY,
                    Component.literal(unit.label() + ": " + unit.value()),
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
