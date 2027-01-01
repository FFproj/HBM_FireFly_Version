package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkIndicatorMenu;
import org.ffp.hbm1201machine.common.network.RbmkIndicatorConfigPacket;
import org.ffp.hbm1201machine.common.rbmk.RbmkIndicatorBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkIndicatorUnit;

/**
 * Old {@code gui_rbmk_indicator.png}: six RTTY lamps with colour, label, channel, range,
 * active and polling fields. The texture is 256x256 but the old panel is 256x258, so the
 * background is drawn as two old rectangles.
 */
public class RbmkIndicatorScreen extends BaseScreen<RbmkIndicatorMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rbmk_indicator.png");
    private static final int FIELD_H = 14;
    private static final int SAVE_X = 209;
    private static final int SAVE_Y = 8;
    private static final int SAVE_SIZE = 18;

    private final EditBox[] colors = new EditBox[RbmkIndicatorBlockEntity.UNIT_COUNT];
    private final EditBox[] labels = new EditBox[RbmkIndicatorBlockEntity.UNIT_COUNT];
    private final EditBox[] channels = new EditBox[RbmkIndicatorBlockEntity.UNIT_COUNT];
    private final EditBox[] mins = new EditBox[RbmkIndicatorBlockEntity.UNIT_COUNT];
    private final EditBox[] maxs = new EditBox[RbmkIndicatorBlockEntity.UNIT_COUNT];
    private final boolean[] active = new boolean[RbmkIndicatorBlockEntity.UNIT_COUNT];
    private final boolean[] polling = new boolean[RbmkIndicatorBlockEntity.UNIT_COUNT];

    public RbmkIndicatorScreen(RbmkIndicatorMenu menu, Inventory inventory,
                               Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 258;
    }

    @Override
    protected void init() {
        super.init();
        RbmkIndicatorUnit[] units = units();
        for (int i = 0; i < RbmkIndicatorBlockEntity.UNIT_COUNT; i++) {
            RbmkIndicatorUnit unit = units[i];
            active[i] = unit.active();
            polling[i] = unit.polling();
            colors[i] = field(leftPos + 31, topPos + 41 + i * 36, 64, 6,
                String.format("%06x", unit.color()));
            labels[i] = field(leftPos + 179, topPos + 41 + i * 36, 64, 15,
                unit.label());
            channels[i] = field(leftPos + 31, topPos + 59 + i * 36, 64,
                RbmkIndicatorUnit.CHANNEL_LENGTH, unit.channel());
            mins[i] = field(leftPos + 125, topPos + 59 + i * 36, 44, 32,
                Long.toString(unit.min()));
            maxs[i] = field(leftPos + 199, topPos + 59 + i * 36, 44, 32,
                Long.toString(unit.max()));
        }
    }

    private EditBox field(int x, int y, int width, int maxLength, String value) {
        EditBox box = new EditBox(font, x, y, width, FIELD_H, Component.empty());
        box.setBordered(false);
        box.setTextColor(0xFFFFFF);
        box.setMaxLength(maxLength);
        box.setValue(value == null ? "" : value);
        addRenderableWidget(box);
        return box;
    }

    private RbmkIndicatorUnit[] units() {
        RbmkIndicatorBlockEntity indicator = menu.indicator();
        if (indicator != null) return indicator.indicators();
        RbmkIndicatorUnit[] fallback =
            new RbmkIndicatorUnit[RbmkIndicatorBlockEntity.UNIT_COUNT];
        for (int i = 0; i < fallback.length; i++) fallback[i] = new RbmkIndicatorUnit(i);
        return fallback;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        blit(graphics, TEXTURE, leftPos, topPos, 0, 0, 256, 143);
        blit(graphics, TEXTURE, leftPos, topPos + 143, 0, 35, 256, 115);
        renderPanel(graphics, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int i = 0; i < RbmkIndicatorBlockEntity.UNIT_COUNT; i++) {
            blit(graphics, TEXTURE, leftPos + 102, topPos + 112 + 36 + i * 36,
                34 + 8 * i, 150, 8, 8);
            if (active[i]) {
                blit(graphics, TEXTURE, leftPos + 111, topPos + i * 36 + 36,
                    18, 150, 16, 16);
            }
            if (polling[i]) {
                blit(graphics, TEXTURE, leftPos + 128, topPos + i * 36 + 35,
                    0, 150, 18, 18);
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
        // Custom hit boxes first: AbstractContainerScreen may consume the click before the
        // save/active/polling checks if we delegate first.
        for (int i = 0; i < RbmkIndicatorBlockEntity.UNIT_COUNT; i++) {
            if (inside(mouseX, mouseY, leftPos + 111, topPos + i * 36 + 36, 16, 16)) {
                active[i] = !active[i];
                playButtonClick();
                return true;
            }
            if (inside(mouseX, mouseY, leftPos + 128, topPos + i * 36 + 35, 18, 18)) {
                polling[i] = !polling[i];
                playButtonClick();
                return true;
            }
        }
        if (inside(mouseX, mouseY, leftPos + SAVE_X, topPos + SAVE_Y,
            SAVE_SIZE, SAVE_SIZE)) {
            send();
            playButtonClick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void send() {
        int activeMask = 0;
        int pollingMask = 0;
        int[] colorValues = new int[RbmkIndicatorBlockEntity.UNIT_COUNT];
        String[] labelValues = new String[RbmkIndicatorBlockEntity.UNIT_COUNT];
        String[] channelValues = new String[RbmkIndicatorBlockEntity.UNIT_COUNT];
        long[] minValues = new long[RbmkIndicatorBlockEntity.UNIT_COUNT];
        long[] maxValues = new long[RbmkIndicatorBlockEntity.UNIT_COUNT];
        for (int i = 0; i < RbmkIndicatorBlockEntity.UNIT_COUNT; i++) {
            if (active[i]) activeMask |= 1 << i;
            if (polling[i]) pollingMask |= 1 << i;
            try {
                colorValues[i] = Integer.parseInt(colors[i].getValue(), 16) & 0xFFFFFF;
            } catch (NumberFormatException ex) {
                colorValues[i] = 0;
            }
            labelValues[i] = labels[i].getValue();
            channelValues[i] = channels[i].getValue();
            minValues[i] = parseLong(mins[i].getValue());
            maxValues[i] = parseLong(maxs[i].getValue());
        }
        Network.CHANNEL.sendToServer(new RbmkIndicatorConfigPacket(menu.position(),
            activeMask, pollingMask, colorValues, labelValues, channelValues,
            minValues, maxValues));
    }

    private static long parseLong(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ex) {
            return 0L;
        }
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
        EditBox[] all = new EditBox[RbmkIndicatorBlockEntity.UNIT_COUNT * 5];
        for (int i = 0; i < RbmkIndicatorBlockEntity.UNIT_COUNT; i++) {
            int base = i * 5;
            all[base] = colors[i];
            all[base + 1] = labels[i];
            all[base + 2] = channels[i];
            all[base + 3] = mins[i];
            all[base + 4] = maxs[i];
        }
        return all;
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        RbmkIndicatorBlockEntity indicator = menu.indicator();
        if (indicator == null) return;
        for (int i = 0; i < RbmkIndicatorBlockEntity.UNIT_COUNT; i++) {
            if (inside(mouseX, mouseY, leftPos + 111, topPos + i * 36 + 36, 16, 16)) {
                RbmkIndicatorUnit unit = indicator.indicators()[i];
                tooltip(graphics, mouseX, mouseY,
                    Component.literal(unit.label() + ": " + unit.value()
                        + (unit.light() ? "  [ON]" : "  [OFF]")),
                    Component.translatable("gui.hbm1201machine.rbmk.channel", unit.channel().isEmpty() ? Component.translatable("gui.hbm1201machine.rbmk.none").getString() : unit.channel()),
                    Component.translatable("gui.hbm1201machine.rbmk.range", unit.min(), unit.max()));
                return;
            }
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
