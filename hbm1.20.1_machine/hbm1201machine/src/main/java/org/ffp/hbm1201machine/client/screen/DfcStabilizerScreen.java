package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.DfcStabilizerMenu;
import org.ffp.hbm1201machine.common.reactor.dfc.AmsLensItem;

/** Old {@code gui_stabilizer.png}: lens slot, power/watts bars, +/- button. */
public class DfcStabilizerScreen extends BaseScreen<DfcStabilizerMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/dfc/gui_stabilizer.png");
    private static final int BUTTON_X = 124;
    private static final int BUTTON_Y = 52;
    private static final int BUTTON = 18;

    public DfcStabilizerScreen(DfcStabilizerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int power = (int) Math.min(52.0D, menu.power() * 52.0D / 2_500_000_000.0D);
        if (power > 0) {
            graphics.fill(leftPos + 35, topPos + 69 - power, leftPos + 51, topPos + 69,
                0xCCFFAA00);
        }
        int watts = menu.watts() * 34 / 100;
        if (watts > 0) {
            graphics.fill(leftPos + 71, topPos + 45, leftPos + 71 + watts, topPos + 49,
                0xCC55AAFF);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, "Watts: " + menu.watts(), 71, 34, 0x404040, false);
        if (menu.damage() >= 0L) {
            long remaining = AmsLensItem.MAX_DAMAGE - menu.damage();
            graphics.drawString(font,
                "Lens: " + remaining * 100L / AmsLensItem.MAX_DAMAGE + "%",
                71, 70, 0x0088CC, false);
        }
        graphics.drawString(font, Component.translatable("container.inventory"), 8, 72,
            0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft != null && minecraft.gameMode != null
            && (button == 0 || button == 1)
            && isHovering(BUTTON_X, BUTTON_Y, BUTTON, BUTTON, mouseX, mouseY)) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                button == 1 ? DfcStabilizerMenu.BUTTON_WATTS_DOWN
                    : DfcStabilizerMenu.BUTTON_WATTS_UP);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(35, 17, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.power()) + " / "
                    + UnitFormat.fe(2_500_000_000L)));
        }
        if (isHovering(BUTTON_X, BUTTON_Y, BUTTON, BUTTON, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.dfc_stabilizer.field", menu.watts()),
                Component.translatable("gui.hbm1201machine.left_right_10"));
        }
    }
}
