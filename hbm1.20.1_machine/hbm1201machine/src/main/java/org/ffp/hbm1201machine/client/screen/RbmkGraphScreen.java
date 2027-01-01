package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkGraphMenu;
import org.ffp.hbm1201machine.common.network.RbmkGraphConfigPacket;
import org.ffp.hbm1201machine.common.rbmk.RbmkGraphBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkGraphUnit;

/** Old {@code gui_rbmk_graph.png}: two RTTY history channels with optional min/max. */
public class RbmkGraphScreen extends BaseScreen<RbmkGraphMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rbmk_graph.png");

    private final EditBox[] labels = new EditBox[RbmkGraphBlockEntity.UNIT_COUNT];
    private final EditBox[] channels = new EditBox[RbmkGraphBlockEntity.UNIT_COUNT];
    private final EditBox[] mins = new EditBox[RbmkGraphBlockEntity.UNIT_COUNT];
    private final EditBox[] maxs = new EditBox[RbmkGraphBlockEntity.UNIT_COUNT];
    private final boolean[] active = new boolean[RbmkGraphBlockEntity.UNIT_COUNT];
    private final boolean[] polling = new boolean[RbmkGraphBlockEntity.UNIT_COUNT];

    public RbmkGraphScreen(RbmkGraphMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 150;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        RbmkGraphUnit[] units = units();
        for (int i = 0; i < RbmkGraphBlockEntity.UNIT_COUNT; i++) {
            RbmkGraphUnit unit = units[i];
            active[i] = unit.active();
            polling[i] = unit.polling();
            labels[i] = field(leftPos + 31, topPos + 77 + i * 54, 64, 30,
                unit.label());
            channels[i] = field(leftPos + 31, topPos + 59 + i * 54, 64,
                RbmkGraphUnit.CHANNEL_LENGTH, unit.channel());
            mins[i] = field(leftPos + 179, topPos + 59 + i * 54, 64, 15,
                unit.minBound() ? Long.toString(unit.min()) : "");
            maxs[i] = field(leftPos + 179, topPos + 77 + i * 54, 64, 15,
                unit.maxBound() ? Long.toString(unit.max()) : "");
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

    private RbmkGraphUnit[] units() {
        RbmkGraphBlockEntity graph = menu.graph();
        if (graph != null) return graph.graphs();
        RbmkGraphUnit[] fallback = new RbmkGraphUnit[RbmkGraphBlockEntity.UNIT_COUNT];
        for (int i = 0; i < fallback.length; i++) fallback[i] = new RbmkGraphUnit(i);
        return fallback;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int i = 0; i < RbmkGraphBlockEntity.UNIT_COUNT; i++) {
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
        for (int i = 0; i < RbmkGraphBlockEntity.UNIT_COUNT; i++) {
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
        int minBoundMask = 0;
        int maxBoundMask = 0;
        String[] labelValues = new String[RbmkGraphBlockEntity.UNIT_COUNT];
        String[] channelValues = new String[RbmkGraphBlockEntity.UNIT_COUNT];
        long[] minValues = new long[RbmkGraphBlockEntity.UNIT_COUNT];
        long[] maxValues = new long[RbmkGraphBlockEntity.UNIT_COUNT];
        for (int i = 0; i < RbmkGraphBlockEntity.UNIT_COUNT; i++) {
            if (active[i]) activeMask |= 1 << i;
            if (polling[i]) pollingMask |= 1 << i;
            labelValues[i] = labels[i].getValue();
            channelValues[i] = channels[i].getValue();
            String minText = mins[i].getValue().trim();
            String maxText = maxs[i].getValue().trim();
            if (!minText.isEmpty()) {
                minValues[i] = parseLong(minText);
                minBoundMask |= 1 << i;
            }
            if (!maxText.isEmpty()) {
                maxValues[i] = parseLong(maxText);
                maxBoundMask |= 1 << i;
            }
        }
        Network.CHANNEL.sendToServer(new RbmkGraphConfigPacket(menu.position(),
            activeMask, pollingMask, labelValues, channelValues, minBoundMask,
            minValues, maxBoundMask, maxValues));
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
        EditBox[] all = new EditBox[RbmkGraphBlockEntity.UNIT_COUNT * 4];
        for (int i = 0; i < RbmkGraphBlockEntity.UNIT_COUNT; i++) {
            int base = i * 4;
            all[base] = labels[i];
            all[base + 1] = channels[i];
            all[base + 2] = mins[i];
            all[base + 3] = maxs[i];
        }
        return all;
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        RbmkGraphBlockEntity graph = menu.graph();
        if (graph == null) return;
        for (int i = 0; i < RbmkGraphBlockEntity.UNIT_COUNT; i++) {
            if (inside(mouseX, mouseY, leftPos + 111, topPos + i * 54 + 54, 16, 16)) {
                RbmkGraphUnit unit = graph.graphs()[i];
                long last = unit.values()[RbmkGraphUnit.VALUES - 1];
                tooltip(graphics, mouseX, mouseY,
                    Component.literal(unit.label() + ": " + last),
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
