package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.common.machine.behavior.ReactorControlBehavior;
import org.ffp.hbm1201machine.common.menu.ReactorControlMenu;
import org.ffp.hbm1201machine.common.network.ReactorControlPacket;

/** Old {@code GUIReactorControl} (176x166): four curve fields and three function buttons. */
public class ReactorControlScreen extends BaseScreen<ReactorControlMenu> {

    private static final int FIELD_Y_LEVEL = 38;
    private static final int FIELD_Y_HEAT = 49;
    private static final int APPLY_X = 33;
    private static final int APPLY_Y = 59;

    private final EditBox[] fields = new EditBox[4];

    public ReactorControlScreen(ReactorControlMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.REACTOR_CONTROL;
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < 2; i++) {
            fields[i] = field(leftPos + 35 + 30 * i, topPos + FIELD_Y_LEVEL, 26,
                i == 0 ? menu.levelUpper() : menu.levelLower());
            fields[i + 2] = field(leftPos + 35 + 30 * i, topPos + FIELD_Y_HEAT, 26,
                i == 0 ? menu.heatUpper() : menu.heatLower());
        }
    }

    private EditBox field(int x, int y, int width, int value) {
        EditBox box = new EditBox(font, x, y, width, 7, Component.empty());
        box.setBordered(false);
        box.setTextColor(0x08FF00);
        box.setMaxLength(4);
        box.setValue(String.valueOf(value));
        addRenderableWidget(box);
        return box;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (inside(mouseX, mouseY, leftPos + APPLY_X, topPos + APPLY_Y, 58, 10)) {
            apply();
            return true;
        }
        for (int k = 0; k < 3; k++) {
            if (inside(mouseX, mouseY, leftPos + 7, topPos + 37 + k * 11, 22, 10)) {
                Network.CHANNEL.sendToServer(new ReactorControlPacket(menu.position(), k,
                    0.0D, 0.0D, 0.0D, 0.0D));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void apply() {
        double levelUpper = parse(fields[0], 100) * 1.0D;
        double levelLower = parse(fields[1], 100) * 1.0D;
        double heatUpper = parse(fields[2], 1000) * 50.0D;
        double heatLower = parse(fields[3], 1000) * 50.0D;
        Network.CHANNEL.sendToServer(new ReactorControlPacket(menu.position(), -1,
            levelUpper, levelLower, heatUpper, heatLower));
    }

    private static double parse(EditBox box, int max) {
        try {
            double value = Double.parseDouble(box.getValue());
            value = Math.max(0.0D, Math.min(max, value));
            box.setValue(String.valueOf((int) value));
            return value;
        } catch (NumberFormatException ignored) {
            box.setValue("0");
            return 0.0D;
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        for (EditBox box : fields) {
            if (box != null && box.keyPressed(keyCode, scanCode, modifiers)) return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        for (EditBox box : fields) {
            if (box != null && box.charTyped(codePoint, modifiers)) return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Old GUIReactorControl: a 40-column transfer curve at x=128..167, clamped to 28 px.
        ReactorControlBehavior.RodFunction[] functions = ReactorControlBehavior.RodFunction.values();
        ReactorControlBehavior.RodFunction function =
            functions[Math.max(0, Math.min(functions.length - 1, menu.function()))];
        double levelUpper = menu.levelUpper();
        double levelLower = menu.levelLower();
        double heatUpper = menu.heatUpper() * 50.0D;
        double heatLower = menu.heatLower() * 50.0D;
        int prevY = -1;
        for (int i = 0; i < 40; i++) {
            double target = ReactorControlBehavior.targetLevel(function, i * 1250.0D,
                levelUpper, levelLower, heatUpper, heatLower);
            double scaled = Math.max(0.0D, Math.min(28.0D, target / 100.0D * 28.0D));
            int x = leftPos + 128 + i;
            int y = (int) (topPos + 39 + scaled);
            if (prevY < 0) prevY = y;
            int top = Math.min(prevY, y);
            int bottom = Math.max(prevY, y);
            graphics.fill(x, top - 1, x + 1, bottom + 2, 0xFF08FF00);
            prevY = y;
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6,
            0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);

        graphics.drawString(font, menu.level() + "%", 6, 20, 0x08FF00, false);
        graphics.drawString(font, String.valueOf(menu.flux()), 66, 20, 0x08FF00, false);
        graphics.drawString(font, String.valueOf(menu.heat()), 126, 20, 0x08FF00, false);
        String[] functions = {"LIN", "QUAD", "LOG"};
        for (int k = 0; k < 3; k++) {
            int color = menu.function() == k ? 0x55FF55 : 0x707070;
            graphics.drawString(font, functions[k], 9, 38 + k * 11, color, false);
        }
    }
}
