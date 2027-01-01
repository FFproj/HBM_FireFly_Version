package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.client.network.SatClientData;
import org.ffp.hbm1201machine.common.network.SatCoordPacket;

/**
 * Old {@code GUIScreenSatCoord}: 176x126 panel with three 48x12 text fields at (66, 21/56/92).
 * X and Z are required, Y is optional; the red button at (133, 52) sends {@link SatCoordPacket}
 * and closes the screen. While no satellite answers on the chip's frequency the fields are
 * read-only and the two indicator lamps stay red (the green lamp at u=194 is drawn on top).
 */
public class SatCoordScreen extends Screen implements SatRefreshable {

    private static final int W = 176;
    private static final int H = 126;
    private static final int SEND_X = 133;
    private static final int SEND_Y = 52;

    private static final ResourceLocation BACKGROUND = new ResourceLocation("hbm1201machine",
        "textures/gui/satellites/gui_sat_coord.png");

    private final int freq;
    private EditBox xField;
    private EditBox yField;
    private EditBox zField;

    public SatCoordScreen(int freq) {
        super(Component.translatable("gui.hbm1201machine.sat_coord"));
        this.freq = freq;
    }

    private int left() {
        return (this.width - W) / 2;
    }

    private int top() {
        return (this.height - H) / 2;
    }

    @Override
    protected void init() {
        this.xField = field(66, 21, "X");
        this.yField = field(66, 56, "Y");
        this.zField = field(66, 92, "Z");
        this.addRenderableWidget(this.xField);
        this.addRenderableWidget(this.yField);
        this.addRenderableWidget(this.zField);
        applyState();
    }

    private EditBox field(int x, int y, String name) {
        EditBox box = new EditBox(this.font, left() + x, top() + y, 48, 12, Component.literal(name));
        box.setBordered(false);
        box.setTextColor(0xFFFFFF);
        box.setMaxLength(7);
        return box;
    }

    /** Old item NBT {@code connected}: no satellite means the panel is inert. */
    private boolean connected() {
        return SatClientData.typeId() != null;
    }

    private void applyState() {
        boolean on = connected();
        if (this.xField == null) return;
        this.xField.setEditable(on);
        this.yField.setEditable(on);
        this.zField.setEditable(on);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        int left = left();
        int top = top();
        graphics.blit(BACKGROUND, left, top, 0, 0, W, H);

        if (this.xField.isFocused()) {
            graphics.blit(BACKGROUND, left + 61, top + 16, 0, 126, 54, 18);
        }
        if (this.yField.isFocused()) {
            graphics.blit(BACKGROUND, left + 61, top + 52, 0, 126, 54, 18);
        }
        if (this.zField.isFocused()) {
            graphics.blit(BACKGROUND, left + 61, top + 88, 0, 126, 54, 18);
        }
        if (connected()) {
            graphics.blit(BACKGROUND, left + 120, top + 17, 194, 0, 7, 7);
            graphics.blit(BACKGROUND, left + 120, top + 25, 194, 0, 7, 7);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int left = left();
        int top = top();
        if (button == 0 && connected()
            && mouseX >= left + SEND_X && mouseX < left + SEND_X + 18
            && mouseY >= top + SEND_Y && mouseY < top + SEND_Y + 18) {
            this.send();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void send() {
        Integer x = parseInt(this.xField.getValue());
        Integer z = parseInt(this.zField.getValue());
        if (x == null || z == null) return;
        Integer y = parseInt(this.yField.getValue());
        int yValue = y == null ? 0 : y;

        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getSoundManager().play(
            SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.get(), 1.0F));
        Network.CHANNEL.sendToServer(new SatCoordPacket(x, yValue, z, this.freq));
        this.onClose();
    }

    /** Old {@code NumberUtils.isNumber} + {@code (int) Double.parseDouble}: "12.7" becomes 12. */
    private static Integer parseInt(String text) {
        String value = text.trim();
        if (value.isEmpty()) return null;
        try {
            return (int) Double.parseDouble(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    @Override
    public void refreshSatellite() {
        applyState();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
