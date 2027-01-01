package org.ffp.hbm1201nuclear.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201nuclear.common.menu.NukeBoyMenu;

/**
 * Old {@code GUINukeBoy} (176x222). The schematic sheet carries the bomb drawing; the component
 * highlights and the "armed" tick are the same sprites the 1.7.10 screen blitted at x=176.
 */
public class NukeBoyScreen extends AbstractContainerScreen<NukeBoyMenu> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201machine:textures/gui/weapon/lilboy_schematic.png");

    public NukeBoyScreen(NukeBoyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        if (menu.isReady()) {
            graphics.blit(TEXTURE, leftPos + 142, topPos + 90, 176, 0, 16, 16);
        }
        if (!menu.slotItem(0).isEmpty()) {
            graphics.blit(TEXTURE, leftPos + 27, topPos + 87, 176, 16, 21, 22);
        }
        if (!menu.slotItem(1).isEmpty()) {
            graphics.blit(TEXTURE, leftPos + 27, topPos + 89, 176, 38, 21, 18);
        }
        if (!menu.slotItem(2).isEmpty()) {
            graphics.blit(TEXTURE, leftPos + 74, topPos + 94, 176, 57, 19, 8);
        }
        if (!menu.slotItem(3).isEmpty()) {
            graphics.blit(TEXTURE, leftPos + 92, topPos + 95, 176, 66, 12, 6);
        }
        if (!menu.slotItem(4).isEmpty()) {
            graphics.blit(TEXTURE, leftPos + 107, topPos + 91, 176, 75, 16, 14);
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
