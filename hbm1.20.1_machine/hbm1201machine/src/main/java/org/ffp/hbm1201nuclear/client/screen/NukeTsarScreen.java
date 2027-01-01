package org.ffp.hbm1201nuclear.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.menu.NukeTsarMenu;

/**
 * Old {@code GUINukeTsar} (256x233). The schematic sheet is the background; the lens and status
 * highlights come from {@code ivy_mike_schematic.png}, exactly like the old 1.7.10 blits, and the
 * info button uses the shared {@code gui_utility.png}.
 */
public class NukeTsarScreen extends AbstractContainerScreen<NukeTsarMenu> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201machine:textures/gui/weapon/tsar_bomba_schematic.png");
    private static final ResourceLocation MIKE =
        new ResourceLocation("hbm1201machine:textures/gui/weapon/ivy_mike_schematic.png");
    private static final ResourceLocation UTILITY =
        new ResourceLocation("hbm1201machine:textures/gui/gui_utility.png");

    public NukeTsarScreen(NukeTsarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 233;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (mouseX >= leftPos - 16 && mouseX < leftPos
            && mouseY >= topPos + 16 && mouseY < topPos + 32) {
            graphics.renderTooltip(font,
                font.split(Component.translatable("desc.hbm1201nuclear.nuke_tsar.desc"), 200),
                mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        if (menu.isFilled()) {
            graphics.blit(MIKE, leftPos + 18, topPos + 50, 176, 18, 16, 16);
        } else if (menu.isReady()) {
            graphics.blit(MIKE, leftPos + 18, topPos + 50, 176, 0, 16, 16);
        }

        // Old lens highlights: slots 0/2 on the top row, 1/3 on the bottom row.
        if (menu.slotItem(0).is(ModItems.EXPLOSIVE_LENSES.get())) {
            graphics.blit(MIKE, leftPos + 40, topPos + 36, 209, 1, 23, 23);
        }
        if (menu.slotItem(2).is(ModItems.EXPLOSIVE_LENSES.get())) {
            graphics.blit(MIKE, leftPos + 63, topPos + 36, 232, 1, 23, 23);
        }
        if (menu.slotItem(1).is(ModItems.EXPLOSIVE_LENSES.get())) {
            graphics.blit(MIKE, leftPos + 40, topPos + 59, 209, 24, 23, 23);
        }
        if (menu.slotItem(3).is(ModItems.EXPLOSIVE_LENSES.get())) {
            graphics.blit(MIKE, leftPos + 63, topPos + 59, 232, 24, 23, 23);
        }
        if (menu.slotItem(5).is(ModItems.TSAR_CORE.get())) {
            graphics.blit(MIKE, leftPos + 91, topPos + 41, 176, 220, 80, 36);
        }

        graphics.blit(UTILITY, leftPos - 16, topPos + 16, 8, 0, 16, 16);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int titleWidth = font.width(title);
        graphics.drawString(font, title, imageWidth / 2 - titleWidth / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle,
            48, imageHeight - 96 + 2, 4210752, false);
    }
}
