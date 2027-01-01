package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.DfcEmitterMenu;
import org.ffp.hbm1201machine.common.reactor.dfc.DfcEmitterBlockEntity;

/** Old {@code gui_emitter.png}: power/cryogel bars, watts bar, +10/-10 and on/off buttons. */
public class DfcEmitterScreen extends BaseScreen<DfcEmitterMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/dfc/gui_emitter.png");
    private static final int WATTS_X = 97;
    private static final int TOGGLE_X = 133;
    private static final int BUTTON_Y = 52;
    private static final int BUTTON = 18;

    public DfcEmitterScreen(DfcEmitterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 8, topPos + 17, 16, 52,
            menu.cryogelFluid(), menu.cryogelAmount(), menu.cryogelCapacity());
        int power = (int) Math.min(52.0D,
            menu.power() * 52.0D / DfcEmitterBlockEntity.MAX_POWER);
        if (power > 0) {
            graphics.fill(leftPos + 26, topPos + 69 - power, leftPos + 42, topPos + 69,
                0xCCFFAA00);
        }
        int watts = menu.watts() * 34 / 100;
        if (watts > 0) {
            graphics.fill(leftPos + 53, topPos + 45, leftPos + 53 + watts, topPos + 49,
                0xCC55AAFF);
        }
        if (menu.on()) {
            blit(graphics, background, leftPos + TOGGLE_X, topPos + BUTTON_Y,
                192, 0, BUTTON, BUTTON);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, "Output: " + menu.watts() * 100 * 95 / 100 + " J",
            50, 30, 0xFF7F7F, false);
        graphics.drawString(font, "Watts: " + menu.watts(), 53, 34, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8, 72,
            0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft != null && minecraft.gameMode != null
            && (button == 0 || button == 1)) {
            if (isHovering(WATTS_X, BUTTON_Y, BUTTON, BUTTON, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    button == 1 ? DfcEmitterMenu.BUTTON_WATTS_DOWN
                        : DfcEmitterMenu.BUTTON_WATTS_UP);
                return true;
            }
            if (button == 0 && isHovering(TOGGLE_X, BUTTON_Y, BUTTON, BUTTON, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    DfcEmitterMenu.BUTTON_TOGGLE);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(26, 17, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.power()) + " / "
                    + UnitFormat.fe(DfcEmitterBlockEntity.MAX_POWER)));
        }
        if (isHovering(8, 17, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.mb(menu.cryogelAmount()) + " / "
                    + UnitFormat.mb(menu.cryogelCapacity()) + " Cryogel"));
        }
        if (isHovering(WATTS_X, BUTTON_Y, BUTTON, BUTTON, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.dfc_emitter.watts", menu.watts()),
                Component.translatable("gui.hbm1201machine.left_right_10"));
        }
        if (isHovering(TOGGLE_X, BUTTON_Y, BUTTON, BUTTON, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.on() ? "gui.hbm1201machine.dfc_emitter.on" : "gui.hbm1201machine.dfc_emitter.off"));
        }
    }
}
