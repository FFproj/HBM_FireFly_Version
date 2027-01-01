package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.item.FelCrystalItem;
import org.ffp.hbm1201machine.common.machine.behavior.SilexBehavior;
import org.ffp.hbm1201machine.common.menu.SilexMenu;
import org.jetbrains.annotations.Nullable;

/**
 * SILEX, old {@code gui_silex.png} (176x222). Tank bar (8,42) 52x7, buffer bar (26,124-f)
 * 16xf, progress (45,82) up to 69x43, mode text above the wave slot.
 */
public class SilexScreen extends BaseScreen<SilexMenu> {

    private static final int TANK_X = 8;
    private static final int TANK_Y = 42;
    private static final int TANK_W = 52;
    private static final int TANK_H = 7;

    private static final int BUFFER_X = 26;
    private static final int BUFFER_BOTTOM = 124;
    private static final int BUFFER_W = 16;
    private static final int BUFFER_H = 52;

    public SilexScreen(SilexMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.background = MachineGuiTextures.SILEX;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int tankFill = menu.tankAmount() * TANK_W / SilexBehavior.TANK_CAPACITY;
        if (tankFill > 0 && menu.tankFluid() != null) {
            drawHorizontalFluid(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
                menu.tankFluid(), menu.tankAmount(), SilexBehavior.TANK_CAPACITY);
        }

        int buffer = menu.currentFill() * BUFFER_H / SilexBehavior.BUFFER_CAPACITY;
        if (buffer > 0) {
            graphics.blit(background, leftPos + BUFFER_X, topPos + BUFFER_BOTTOM - buffer,
                176, 109 - buffer, BUFFER_W, buffer, 256, 256);
        }

        int progress = menu.progress() * 69 / SilexBehavior.PROCESS_TIME;
        if (progress > 0) {
            graphics.blit(background, leftPos + 45, topPos + 82, progress, 43,
                176, 0, progress, 43, 256, 256);
        }

        FelCrystalItem.Wavelength mode =
            FelCrystalItem.Wavelength.byOrdinal(menu.modeOrdinal());
        if (mode != FelCrystalItem.Wavelength.NULL) {
            String name = mode.display();
            int width = font.width(name);
            graphics.drawString(font, name, leftPos + 100 + (32 - width / 2),
                topPos + 16, mode.guiColor(), false);
        } else {
            graphics.drawString(font, Component.translatable("gui.hbm1201machine.silex.no_laser"),
                leftPos + 100, topPos + 16, 0x606060, false);
        }
    }

    /** Horizontal fluid bar tiling the old 16x16 fluid icon. */
    private void drawHorizontalFluid(GuiGraphics graphics, int x, int y, int width, int height,
                                     @Nullable Fluid fluid, long amount, long capacity) {
        if (fluid == null || amount <= 0 || capacity <= 0) return;
        int fill = (int) Math.min(width, Math.round((double) amount * width / capacity));
        if (fill <= 0) return;
        net.minecraft.resources.ResourceLocation icon = fluidIcon(fluid);
        if (icon == null) return;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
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
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.tankFluid(), menu.tankAmount(),
                SilexBehavior.TANK_CAPACITY));
        }
        if (isHovering(BUFFER_X + 1, 72, BUFFER_W, BUFFER_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.silex.laser_buffer", menu.currentFill(), SilexBehavior.BUFFER_CAPACITY));
        }
        if (isHovering(45, 82, 69, 43, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.silex.progress", menu.progress(), SilexBehavior.PROCESS_TIME));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        return Component.literal(new net.minecraftforge.fluids.FluidStack(fluid, 1)
            .getDisplayName().getString() + ": " + UnitFormat.mb(amount) + " / "
            + UnitFormat.mb(capacity));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2 - 54, 8, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
