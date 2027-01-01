package org.ffp.hbm1201nuclear.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201nuclear.common.menu.NukeN2Menu;

/**
 * Old {@code GUINukeN2} (176x222). The rising bar starts at y=120 and grows by 6 px per loaded
 * charge, using the sprites at x=176 of the schematic sheet.
 */
public class NukeN2Screen extends AbstractContainerScreen<NukeN2Menu> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201machine:textures/gui/weapon/n2_schematic.png");

    public NukeN2Screen(NukeN2Menu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        int count = menu.chargeCount();
        if (count > 0) {
            graphics.blit(TEXTURE, leftPos + 35, topPos + 120 - 6 * count,
                176, 0, 34, 6 * count);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int titleWidth = font.width(title);
        graphics.drawString(font, title, imageWidth / 2 - titleWidth / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle,
            8, imageHeight - 96 + 2, 4210752, false);
    }
}
