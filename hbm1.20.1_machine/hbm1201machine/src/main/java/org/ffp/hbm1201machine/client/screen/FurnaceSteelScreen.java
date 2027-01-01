package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceSteelBehavior;
import org.ffp.hbm1201machine.common.menu.FurnaceSteelMenu;

/** Steel furnace, using the old {@code gui_furnace_steel.png} panel. */
public class FurnaceSteelScreen extends BaseScreen<FurnaceSteelMenu> {

    private static final int BAR_X = 54;
    private static final int BAR_W = 69;

    public FurnaceSteelScreen(FurnaceSteelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.FURNACE_STEEL;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int i = 0; i < 3; i++) {
            int progress = Math.min(menu.progress(i), FurnaceSteelBehavior.PROCESS_TIME);
            int pw = BAR_W * progress / FurnaceSteelBehavior.PROCESS_TIME;
            if (pw > 0) blit(graphics, background, leftPos + BAR_X, topPos + 18 + 18 * i, 176, 18, pw, 5);

            int bonus = Math.min(100, menu.bonus(i));
            int bw = BAR_W * bonus / 100;
            if (bw > 0) blit(graphics, background, leftPos + BAR_X, topPos + 27 + 18 * i, 176, 23, bw, 5);

            if (menu.isSmelting()) {
                blit(graphics, background, leftPos + 16, topPos + 16 + 18 * i, 176, 0, 18, 18);
            }
        }

        int height = 48 * (int) Math.min(FurnaceSteelBehavior.MAX_HEAT, menu.heat()) / FurnaceSteelBehavior.MAX_HEAT;
        if (height > 0) {
            blit(graphics, background, leftPos + 152, topPos + 67 - height, 176, 76 - height, 7, height);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < 3; i++) {
            if (isHovering(53, 17 + 18 * i, 70, 7, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    Component.literal(menu.progress(i) + " / " + FurnaceSteelBehavior.PROCESS_TIME + " TU"));
            }
            if (isHovering(53, 26 + 18 * i, 70, 7, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.furnace_steel.bonus", menu.bonus(i)));
            }
        }
        if (isHovering(151, 18, 9, 50, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(menu.heat() + " / " + FurnaceSteelBehavior.MAX_HEAT + " TU"));
        }
    }
}
