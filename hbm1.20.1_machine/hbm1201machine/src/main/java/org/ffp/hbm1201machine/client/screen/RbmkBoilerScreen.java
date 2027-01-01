package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkBoilerMenu;

/** Old {@code gui_rbmk_boiler.png}: feedwater/steam tanks and the compressor stage icon. */
public class RbmkBoilerScreen extends BaseScreen<RbmkBoilerMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_rbmk_boiler.png");
    private static final int WATER_X = 126;
    private static final int WATER_Y = 24;
    private static final int WATER_W = 16;
    private static final int WATER_H = 56;
    private static final int STEAM_X = 89;
    private static final int STEAM_Y = 39;
    private static final int STEAM_W = 8;
    private static final int STEAM_H = 28;
    private static final int COMPRESSOR_X = 33;
    private static final int COMPRESSOR_Y = 21;
    private static final int COMPRESSOR_W = 20;
    private static final int COMPRESSOR_H = 64;

    public RbmkBoilerScreen(RbmkBoilerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        blit(graphics, TEXTURE, leftPos + 36, topPos + 24,
            194 + Math.max(0, Math.min(3, menu.compression())) * 14, 0, 14, 58);

        drawFluidGauge(graphics, leftPos + WATER_X, topPos + WATER_Y, WATER_W, WATER_H,
            menu.waterFluid(), menu.waterAmount(), menu.waterCapacity());
        drawFluidGauge(graphics, leftPos + STEAM_X, topPos + STEAM_Y, STEAM_W, STEAM_H,
            menu.steamFluid(), menu.steamAmount(), menu.steamCapacity());
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + WATER_X, topPos + WATER_Y,
            WATER_W, WATER_H)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                "gui.hbm1201machine.rbmk_boiler.feedwater", menu.waterAmount(), menu.waterCapacity()));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + STEAM_X, topPos + STEAM_Y,
            STEAM_W, STEAM_H)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                "gui.hbm1201machine.rbmk_boiler.steam", menu.steamAmount(), menu.steamCapacity()));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + COMPRESSOR_X, topPos + COMPRESSOR_Y,
            COMPRESSOR_W, COMPRESSOR_H)) {
            String steamKey = switch (menu.compression()) {
                case 1 -> "gui.hbm1201machine.rbmk_boiler.steam_type.hot";
                case 2 -> "gui.hbm1201machine.rbmk_boiler.steam_type.superhot";
                case 3 -> "gui.hbm1201machine.rbmk_boiler.steam_type.ultrahot";
                default -> "gui.hbm1201machine.rbmk_boiler.steam_type.steam";
            };
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                "gui.hbm1201machine.rbmk_boiler.compressor",
                Component.translatable(steamKey), menu.heat()));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft != null && minecraft.gameMode != null
            && inside(mouseX, mouseY, leftPos + COMPRESSOR_X, topPos + COMPRESSOR_Y,
                COMPRESSOR_W, COMPRESSOR_H)) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                RbmkBoilerMenu.BUTTON_COMPRESSOR);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
