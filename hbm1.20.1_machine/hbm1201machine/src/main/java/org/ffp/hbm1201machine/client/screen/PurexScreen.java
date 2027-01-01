package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.PurexBehavior;
import org.ffp.hbm1201machine.common.menu.PurexMenu;
import org.jetbrains.annotations.Nullable;

/** Old {@code GUIMachinePUREX} (176x256): three input tanks, output tank, energy and progress. */
public class PurexScreen extends BaseScreen<PurexMenu> {

    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int[] INPUT_X = {8, 26, 44};
    private static final int OUTPUT_X = 116;
    private static final int OUTPUT_Y = 36;
    private static final int ENERGY_X = 152;
    private static final int ENERGY_H = 61;
    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_Y = 126;
    private static final int PROGRESS_W = 70;

    public PurexScreen(PurexMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
        this.background = MachineGuiTextures.PUREX;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + TANK_Y,
            TANK_W, ENERGY_H, 176, 0, TANK_W, ENERGY_H,
            menu.energy(), PurexBehavior.MAX_POWER);
        for (int i = 0; i < 3; i++) {
            Fluid fluid = fluid(menu.inputFluid(i));
            drawFluidGauge(graphics, leftPos + INPUT_X[i], topPos + TANK_Y, TANK_W, TANK_H,
                fluid, menu.inputAmount(i), PurexBehavior.TANK_CAPACITY);
        }
        drawFluidGauge(graphics, leftPos + OUTPUT_X, topPos + OUTPUT_Y, TANK_W, TANK_H,
            fluid(menu.outputFluid()), menu.outputAmount(), PurexBehavior.TANK_CAPACITY);
        if (menu.duration() > 0) {
            int fill = Math.min(PROGRESS_W,
                (int) Math.ceil(PROGRESS_W * (double) menu.progress() / menu.duration()));
            if (fill > 0) {
                blit(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
                    176, 61, fill, 16);
            }
        }
    }

    private static @Nullable Fluid fluid(int id) {
        return id < 0 ? null : FluidIds.byId(id);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X, TANK_Y, TANK_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.fe(menu.energy()) + " / " + UnitFormat.fe(PurexBehavior.MAX_POWER)));
        }
        for (int i = 0; i < 3; i++) {
            if (isHovering(INPUT_X[i], TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    tankLine(menu.inputFluid(i), menu.inputAmount(i)));
            }
        }
        if (isHovering(OUTPUT_X, OUTPUT_Y, TANK_W, TANK_H, mouseX, mouseY)) {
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
            + " / " + UnitFormat.mb(PurexBehavior.TANK_CAPACITY));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
