package org.ffp.hbm1201machine.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.PrecAssBehavior;
import org.ffp.hbm1201machine.common.menu.PrecAssMenu;
import org.jetbrains.annotations.Nullable;

/** Precision assembly machine, old {@code gui_precass.png} panel (176x256). */
public class PrecAssScreen extends BaseScreen<PrecAssMenu> {

    private static final int ENERGY_X = 152;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_H = 61;
    private static final int TANK_Y = 99;
    private static final int TANK_W = 52;
    private static final int TANK_H = 16;

    public PrecAssScreen(PrecAssMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
        this.background = MachineGuiTextures.PRECASS;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long power = menu.power();
        if (power > 0) {
            int fill = (int) Math.min(ENERGY_H, power * ENERGY_H / PrecAssBehavior.CAPACITY);
            if (fill > 0) {
                blit(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y + ENERGY_H - fill,
                    176, ENERGY_H - fill, 16, fill);
            }
        }

        int progress = Math.min(70, menu.progress() * 70 / menu.processTime());
        if (progress > 0) {
            blit(graphics, background, leftPos + 62, topPos + 126, 176, 61, progress, 16);
        }

        // Old left/right LEDs: green while processing, yellow when only the recipe/power is ready.
        int u = menu.progress() > 0 ? 195 : 192;
        if (menu.progress() > 0 || power > 0) {
            blit(graphics, background, leftPos + 51, topPos + 121, u, 0, 3, 6);
            blit(graphics, background, leftPos + 56, topPos + 121, u, 0, 3, 6);
        }

        drawHorizontalTank(graphics, leftPos + 8, topPos + TANK_Y, TANK_W, TANK_H,
            menu.inputFluid(), menu.inputAmount(), PrecAssBehavior.TANK_CAPACITY);
        drawHorizontalTank(graphics, leftPos + 80, topPos + TANK_Y, TANK_W, TANK_H,
            menu.outputFluid(), menu.outputAmount(), PrecAssBehavior.TANK_CAPACITY);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X, ENERGY_Y, 16, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.fe(menu.power()) + " / " + UnitFormat.fe(PrecAssBehavior.CAPACITY)
                    + " FE (" + menu.consumption() + " FE/t)"));
        }
        if (isHovering(62, 126, 70, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Progress: " + menu.progress() + " / " + menu.processTime() + " ticks"));
        }
        if (isHovering(8, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.inputFluid(), menu.inputAmount(), PrecAssBehavior.TANK_CAPACITY));
        }
        if (isHovering(80, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.outputFluid(), menu.outputAmount(), PrecAssBehavior.TANK_CAPACITY));
        }
    }

    /** Old {@code FluidTank#renderTank(..., 1)}: horizontal, filled left to right. */
    private void drawHorizontalTank(GuiGraphics graphics, int x, int y, int width, int height,
                                    @Nullable Fluid fluid, long amount, long capacity) {
        if (capacity <= 0 || amount <= 0 || width <= 0 || height <= 0) return;
        int fill = (int) Math.min(width, Math.round((double) amount * width / capacity));
        if (fill <= 0) return;
        ResourceLocation icon = fluidIcon(fluid);
        if (icon == null) return;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int tileX = x; tileX < x + fill; ) {
            int tileWidth = Math.min(16, x + fill - tileX);
            for (int tileY = y; tileY < y + height; ) {
                int tileHeight = Math.min(16, y + height - tileY);
                graphics.blit(icon, tileX, tileY, tileWidth, tileHeight,
                    0, 0, tileWidth, tileHeight, 16, 16);
                tileY += tileHeight;
            }
            tileX += tileWidth;
        }
        graphics.flush();
        RenderSystem.disableBlend();
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
