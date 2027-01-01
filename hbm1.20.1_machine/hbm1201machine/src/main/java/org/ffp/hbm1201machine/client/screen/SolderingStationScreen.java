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
import org.ffp.hbm1201machine.common.machine.behavior.SolderingStationBehavior;
import org.ffp.hbm1201machine.common.menu.SolderingStationMenu;
import org.jetbrains.annotations.Nullable;

/** Soldering station, old {@code gui_soldering_station.png} panel (176x204). */
public class SolderingStationScreen extends BaseScreen<SolderingStationMenu> {

    private static final int ENERGY_X = 152;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 52;
    private static final int TANK_X = 35;
    private static final int TANK_Y = 63;
    private static final int TANK_W = 34;
    private static final int TANK_H = 16;

    public SolderingStationScreen(SolderingStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.SOLDERING_STATION;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long power = menu.power();
        if (power > 0) {
            int fill = (int) Math.min(ENERGY_H, power * ENERGY_H / SolderingStationBehavior.CAPACITY);
            if (fill > 0) {
                blit(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y + ENERGY_H - fill,
                    176, ENERGY_H - fill, ENERGY_W, fill);
            }
        }

        int progress = Math.min(33, menu.progress() * 33 / menu.processTime());
        if (progress > 0) {
            blit(graphics, background, leftPos + 72, topPos + 28, 192, 0, progress, 14);
        }

        if (power >= menu.consumption()) {
            blit(graphics, background, leftPos + 156, topPos + 4, 176, 52, 9, 12);
        }

        if (menu.collisionPrevention()) {
            blit(graphics, background, leftPos + 5, topPos + 66, 192, 14, 10, 10);
        }

        drawHorizontalTank(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.tankFluid(), menu.tankAmount(), SolderingStationBehavior.TANK_CAPACITY);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.fe(menu.power()) + " / " + UnitFormat.fe(SolderingStationBehavior.CAPACITY) + " FE"));
        }
        if (isHovering(72, 28, 33, 14, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Progress: " + menu.progress() + " / " + menu.processTime()
                    + " ticks (" + menu.consumption() + " FE/t)"));
        }
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.tankFluid(), menu.tankAmount(), SolderingStationBehavior.TANK_CAPACITY));
        }
        if (isHovering(5, 66, 10, 10, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.collisionPrevention() ? "gui.hbm1201machine.soldering.collision_on" : "gui.hbm1201machine.soldering.collision_off"),
                Component.translatable("gui.hbm1201machine.soldering.collision_hint"));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(5, 66, 10, 10, mouseX, mouseY)) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                SolderingStationMenu.BUTTON_COLLISION);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
}
