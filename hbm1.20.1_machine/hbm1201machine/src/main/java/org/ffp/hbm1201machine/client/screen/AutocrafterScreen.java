package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.AutocrafterBehavior;
import org.ffp.hbm1201machine.common.menu.AutocrafterMenu;

/** Auto-crafter, old {@code gui_autocrafter.png} panel (176x240). */
public class AutocrafterScreen extends BaseScreen<AutocrafterMenu> {

    public AutocrafterScreen(AutocrafterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 240;
        this.background = MachineGuiTextures.AUTOCRAFTER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long power = menu.power();
        if (power > 0) {
            int fill = (int) Math.min(52L, power * 52L / AutocrafterBehavior.CAPACITY);
            blit(graphics, background, leftPos + 17, topPos + 97 - fill, 176, 52 - fill, 16, fill);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(17, 45, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.power() + " / " + AutocrafterBehavior.CAPACITY + " FE"));
        }
        if (isHovering(116, 40, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.right_click_change"),
                menu.recipeCount() == 0
                    ? Component.translatable("gui.hbm1201machine.autocrafter.no_recipe")
                    : Component.literal((menu.recipeIndex() + 1) + " / " + menu.recipeCount()));
        }
        for (int i = 0; i < 9; i++) {
            int x = 44 + (i % 3) * 18;
            int y = 22 + (i / 3) * 18;
            if (isHovering(x, y, 16, 16, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.template_slot"));
                break;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1 && isHovering(116, 40, 16, 16, mouseX, mouseY)) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                AutocrafterMenu.BUTTON_NEXT_RECIPE);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
