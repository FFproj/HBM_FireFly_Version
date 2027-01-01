package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.menu.WoodBurnerMenu;

/** Wood burner, old {@code gui_wood_burner_alt.png} layout, including the liquid-mode panels. */
public class WoodBurnerScreen extends BaseScreen<WoodBurnerMenu> {

    private static final int TANK_X = 80;
    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int SWITCH_X = 46;
    private static final int SWITCH_Y = 37;
    private static final int SWITCH_W = 30;
    private static final int SWITCH_H = 14;

    public WoodBurnerScreen(WoodBurnerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = MachineGuiTextures.WOOD_BURNER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Old liquid-mode background panels: (16,17) 60x54 and (79,17) 36x54.
        if (menu.isLiquidBurn()) {
            blit(graphics, background, leftPos + 16, topPos + 17, 176, 52, 60, 54);
            blit(graphics, background, leftPos + 79, topPos + 17, 176, 106, 36, 54);
        }

        long max = Math.max(1, menu.maxEnergy());
        int power = (int) (menu.energy() * 34 / max);
        if (power > 0) blit(graphics, background, leftPos + 143, topPos + 52 - power, 176, 52 - power, 16, power);

        if (menu.isLiquidBurn()) {
            drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
                menu.fluid(), menu.amount(), menu.capacity());
        } else {
            int burn = menu.burnTime() * 52 / menu.maxBurnTime();
            if (burn > 0) blit(graphics, background, leftPos + 17, topPos + 70 - burn, 192, 52 - burn, 4, burn);
        }

        if (menu.isOn()) blit(graphics, background, leftPos + 53, topPos + 17, 196, 0, 16, 15);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(143, 18, 16, 34, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / " + UnitFormat.fe(menu.maxEnergy())));
        }
        if (!menu.isLiquidBurn() && isHovering(16, 17, 8, 54, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(menu.burnTime() / 20 + "s"));
        }
        if (menu.isLiquidBurn() && isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            if (menu.fluid() == null) {
                tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.empty"));
            } else {
                tooltip(graphics, mouseX, mouseY,
                    new FluidStack(menu.fluid(), 1).getDisplayName(),
                    Component.literal(UnitFormat.mb(menu.amount()) + " / " + UnitFormat.mb(menu.capacity())));
            }
        }
        if (isHovering(53, 17, 16, 15, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(menu.isOn() ? "gui.hbm1201machine.wood_burner.on_hint"
                : "gui.hbm1201machine.wood_burner.off_hint"));
        }
        if (isHovering(SWITCH_X, SWITCH_Y, SWITCH_W, SWITCH_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.isLiquidBurn() ? "gui.hbm1201machine.wood_burner.liquid_mode"
                : "gui.hbm1201machine.wood_burner.solid_mode"));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isHovering(53, 17, 16, 15, mouseX, mouseY)) {
                sendButton(WoodBurnerMenu.BUTTON_TOGGLE);
                return true;
            }
            if (isHovering(SWITCH_X, SWITCH_Y, SWITCH_W, SWITCH_H, mouseX, mouseY)) {
                sendButton(WoodBurnerMenu.BUTTON_SWITCH);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void sendButton(int id) {
        playButtonClick();
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
