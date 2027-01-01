package org.ffp.hbm1201machine.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.SupercomputerBehavior;
import org.ffp.hbm1201machine.common.menu.SupercomputerMenu;
import org.jetbrains.annotations.Nullable;

/** Old {@code GUIMachineSuperComputer} (176x211): energy at (152,18), tanks at y=70. */
public class SupercomputerScreen extends BaseScreen<SupercomputerMenu> {

    private static final int POWER_X = 152;
    private static final int POWER_Y = 18;
    private static final int POWER_W = 16;
    private static final int POWER_H = 61;
    private static final int INPUT_X = 8;
    private static final int OUTPUT_X = 80;
    private static final int TANK_Y = 54;
    private static final int TANK_W = 52;
    private static final int TANK_H = 16;
    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_Y = 81;
    private static final int PROGRESS_W = 70;

    public SupercomputerScreen(SupercomputerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 211;
        this.background = MachineGuiTextures.SUPERCOMPUTER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawSheetGauge(graphics, background, leftPos + POWER_X, topPos + POWER_Y,
            POWER_W, POWER_H, 176, 0, POWER_W, POWER_H,
            menu.energy(), SupercomputerBehavior.MAX_POWER);
        drawHorizontalTank(graphics, leftPos + INPUT_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.inputFluid(), menu.inputAmount());
        drawHorizontalTank(graphics, leftPos + OUTPUT_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.outputFluid(), menu.outputAmount());
        if (menu.duration() > 0) {
            int fill = Math.min(PROGRESS_W,
                (int) Math.ceil(PROGRESS_W * (double) menu.progress() / menu.duration()));
            if (fill > 0) {
                blit(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
                    176, 61, fill, 16);
            }
        }
    }

    private void drawHorizontalTank(GuiGraphics graphics, int x, int y, int width, int height,
                                    int fluidId, long amount) {
        if (fluidId < 0 || amount <= 0) return;
        Fluid fluid = FluidIds.byId(fluidId);
        ResourceLocation icon = fluidIcon(fluid);
        if (icon == null) return;
        int fill = (int) Math.min(width, Math.round(
            (double) amount * width / SupercomputerBehavior.TANK_CAPACITY));
        if (fill <= 0) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int tileX = x; tileX < x + fill; ) {
            int tileWidth = Math.min(16, x + fill - tileX);
            graphics.blit(icon, tileX, y, tileWidth, height, 0, 0, tileWidth, height, 16, 16);
            tileX += tileWidth;
        }
        graphics.flush();
        RenderSystem.disableBlend();
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(POWER_X, POWER_Y, POWER_W, POWER_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.fe(menu.energy()) + " / " + UnitFormat.fe(SupercomputerBehavior.MAX_POWER)));
        }
        if (isHovering(INPUT_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.inputFluid(), menu.inputAmount()));
        }
        if (isHovering(OUTPUT_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.outputFluid(), menu.outputAmount()));
        }
        if (isHovering(PROGRESS_X, PROGRESS_Y, PROGRESS_W, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Progress: " + menu.progress() + " / " + menu.duration()));
        }
    }

    private static Component tankLine(int fluidId, long amount) {
        if (fluidId < 0 || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        Fluid fluid = FluidIds.byId(fluidId);
        String name = fluid == null ? "?" : new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + UnitFormat.mb(amount)
            + " / " + UnitFormat.mb(SupercomputerBehavior.TANK_CAPACITY));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
