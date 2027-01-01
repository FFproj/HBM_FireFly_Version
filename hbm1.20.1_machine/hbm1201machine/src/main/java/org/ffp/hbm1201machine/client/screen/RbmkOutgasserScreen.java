package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkOutgasserMenu;

/** Old {@code gui_rbmk_outgasser.png}: input/output slots, irradiation bar and tritium tank. */
public class RbmkOutgasserScreen extends BaseScreen<RbmkOutgasserMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_rbmk_outgasser.png");
    private static final int BAR_X = 82;
    private static final int BAR_Y = 50;
    private static final int BAR_MAX = 50;
    private static final int BAR_H = 6;
    private static final int GAS_X = 115;
    private static final int GAS_BOTTOM = 66;
    private static final int GAS_W = 10;
    private static final int GAS_H = 42;

    public RbmkOutgasserScreen(RbmkOutgasserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int progress = Math.max(0, Math.min(BAR_MAX,
            menu.progress() * BAR_MAX / 1000));
        if (progress > 0) {
            blit(graphics, TEXTURE, leftPos + BAR_X, topPos + BAR_Y,
                176, 0, progress, BAR_H);
        }

        int gas = menu.gasCapacity() <= 0 ? 0 : (int) Math.min(GAS_H,
            menu.gasAmount() * GAS_H / menu.gasCapacity());
        if (gas > 0) {
            blit(graphics, TEXTURE, leftPos + GAS_X, topPos + GAS_BOTTOM - gas,
                188, GAS_H - gas, GAS_W, gas);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + BAR_X, topPos + BAR_Y,
            BAR_MAX, BAR_H)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Irradiation: " + menu.progress() / 10 + "%"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + GAS_X, topPos + GAS_BOTTOM - GAS_H,
            GAS_W, GAS_H)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Tritium: " + menu.gasAmount() + " / " + menu.gasCapacity() + " mB"));
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
