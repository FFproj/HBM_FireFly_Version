package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.common.machine.behavior.ResearchReactorBehavior;
import org.ffp.hbm1201machine.common.menu.ResearchReactorMenu;
import org.ffp.hbm1201machine.common.network.ResearchReactorControlPacket;

/** Old {@code GUIReactorResearch} (176x222): flux/heat/control readouts and the rod input. */
public class ResearchReactorScreen extends BaseScreen<ResearchReactorMenu> {

    private static final int FIELD_X = 8;
    private static final int FIELD_Y = 99;
    private static final int FIELD_W = 33;
    private static final int FIELD_H = 16;
    private static final int APPLY_X = 44;
    private static final int APPLY_Y = 97;

    private EditBox controlField;

    public ResearchReactorScreen(ResearchReactorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.background = MachineGuiTextures.RESEARCH_REACTOR;
    }

    @Override
    protected void init() {
        super.init();
        controlField = new EditBox(font, leftPos + FIELD_X, topPos + FIELD_Y, FIELD_W, FIELD_H,
            Component.empty());
        controlField.setBordered(false);
        controlField.setTextColor(0x08FF00);
        controlField.setMaxLength(3);
        controlField.setValue(String.valueOf(Math.round(menu.target() / 100.0D)));
        addRenderableWidget(controlField);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (inside(mouseX, mouseY, leftPos + APPLY_X, topPos + APPLY_Y, 11, 20)) {
            applyControl();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private void applyControl() {
        try {
            double percent = Double.parseDouble(controlField.getValue());
            double level = Math.max(0.0D, Math.min(100.0D, percent)) * 0.01D;
            controlField.setValue(String.valueOf((int) Math.round(level * 100.0D)));
            Network.CHANNEL.sendToServer(
                new ResearchReactorControlPacket(menu.position(), level));
        } catch (NumberFormatException ignored) {
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (controlField != null && controlField.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (controlField != null && controlField.charTyped(codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 121 - font.width(title) / 2, 6, 0xE5E5E5, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);

        graphics.drawString(font, Component.translatable("gui.hbm1201machine.research_reactor.flux"),
            6, 13, 0xE5F2FF, false);
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.research_reactor.heat"),
            6, 51, 0xE5F2FF, false);
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.research_reactor.control"),
            6, 89, 0xE5F2FF, false);
        graphics.drawString(font, menu.heat() + "", 12, 63, 0x08FF00, false);
        graphics.drawString(font, menu.flux() + "", 14, 25, 0x08FF00, false);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // The old GUI blinks the control display while the field is focused; omitted here.
    }
}
