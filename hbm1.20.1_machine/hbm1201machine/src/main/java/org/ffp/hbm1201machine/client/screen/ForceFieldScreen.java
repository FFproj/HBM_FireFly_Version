package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.ForceFieldBehavior;
import org.ffp.hbm1201machine.common.menu.ForceFieldMenu;

/**
 * Old {@code GUIForceField} (176x168): energy bar at (8,17,16,52) from u=176, field-health bar at
 * (62,17,16,52) from u=192, and the on/off button at (142,34) with its 18x18 overlay at (176,52).
 */
public class ForceFieldScreen extends BaseScreen<ForceFieldMenu> {

    private static final int BAR_X = 8;
    private static final int HEALTH_X = 62;
    private static final int BAR_Y = 17;
    private static final int BAR_W = 16;
    private static final int BAR_H = 52;
    private static final int TOGGLE_X = 142;
    private static final int TOGGLE_Y = 34;

    public ForceFieldScreen(ForceFieldMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.background = MachineGuiTextures.FIELD;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long power = menu.power();
        int energy = (int) Math.min(BAR_H, power * BAR_H / ForceFieldBehavior.CAPACITY);
        if (energy > 0) {
            graphics.blit(background, leftPos + BAR_X, topPos + BAR_Y + BAR_H - energy,
                176, BAR_H - energy, BAR_W, energy);
        }
        int health = menu.maxHealth() <= 0 ? 0
            : Math.min(BAR_H, menu.health() * BAR_H / menu.maxHealth());
        if (health > 0) {
            graphics.blit(background, leftPos + HEALTH_X, topPos + BAR_Y + BAR_H - health,
                192, BAR_H - health, BAR_W, health);
        }
        if (menu.on()) {
            graphics.blit(background, leftPos + TOGGLE_X, topPos + TOGGLE_Y, 176, 52, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"),
            8, imageHeight - 94 + 2, 0x404040, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(BAR_X, BAR_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(
                menu.power() + " / " + ForceFieldBehavior.CAPACITY + " FE"), mouseX, mouseY);
        } else if (isHovering(HEALTH_X, BAR_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(
                menu.health() + " / " + menu.maxHealth() + " HP"), mouseX, mouseY);
        } else if (isHovering(TOGGLE_X, TOGGLE_Y, 18, 18, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(
                menu.on() ? "gui.hbm1201machine.forcefield.off"
                    : "gui.hbm1201machine.forcefield.on"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(TOGGLE_X, TOGGLE_Y, 18, 18, mouseX, mouseY)) {
            playButtonClick();
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    ForceFieldMenu.TOGGLE_BUTTON);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
