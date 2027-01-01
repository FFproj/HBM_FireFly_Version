package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.FusionKlystronMenu;

/** Old {@code gui_fusion_klystron.png}: air tank, FE gauge and the target-output field. */
public class FusionKlystronScreen extends BaseScreen<FusionKlystronMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_fusion_klystron.png");
    private EditBox targetField;

    public FusionKlystronScreen(FusionKlystronMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 194;
        this.imageHeight = 200;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        targetField = new EditBox(font, leftPos + 84, topPos + 22, 102, 12, Component.empty());
        targetField.setBordered(false);
        targetField.setTextColor(0x00FF00);
        targetField.setMaxLength(10);
        targetField.setValue(Long.toString(menu.target()));
        addRenderableWidget(targetField);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 76, topPos + 71, 18, 18,
            menu.airFluid(), menu.airAmount(), menu.airCapacity());
        int barHeight = 52;
        long power = menu.energy();
        long max = 1_000_000_000L;
        int filled = (int) Math.min(barHeight, power * barHeight / max);
        if (filled > 0) {
            graphics.fill(leftPos + 8, topPos + 18 + barHeight - filled,
                leftPos + 24, topPos + 18 + barHeight, 0xFFAA0000);
        }
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.fusion_klystron.out", menu.output()),
            leftPos + 8, topPos + 84, 0x00AAFF, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 115 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 35,
            imageHeight - 93, 0x404040, false);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { // Enter / numpad Enter commits the target
            commitTarget();
            return true;
        }
        if (handleFieldKey(keyCode, scanCode, modifiers, new EditBox[]{targetField})) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (targetField != null && targetField.isFocused()
            && targetField.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    private void commitTarget() {
        if (minecraft == null || minecraft.gameMode == null || targetField == null) return;
        long value;
        try {
            value = Long.parseLong(targetField.getValue());
        } catch (NumberFormatException ignored) {
            return;
        }
        if (value < 0L || value > 1_000_000_000L) return;
        playButtonClick();
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, (int) value);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + 8, topPos + 18, 16, 52)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Energy: " + menu.energy() + " / 1,000,000,000 FE"));
        }
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width,
                                  int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
