package org.ffp.hbm1201nuclear.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201nuclear.common.menu.ArmorTableMenu;

/**
 * Old {@code GUIArmorTable} panel (176×222).
 *
 * <p>2026-11-19: the 22px player-armor strip on the left is not drawn. Its four slots exposed the
 * player's worn armor inside the table GUI (and let it be taken out), which reads as a duplicated
 * set; the container no longer has those slots either.</p>
 */
public class ArmorTableScreen extends AbstractContainerScreen<ArmorTableMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201nuclear:textures/gui/gui_armor_modifier.png");

    public ArmorTableScreen(ArmorTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6,
            4210752, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY,
            4210752, false);
    }
}
