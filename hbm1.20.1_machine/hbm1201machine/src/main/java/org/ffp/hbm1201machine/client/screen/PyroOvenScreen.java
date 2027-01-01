package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.PyroOvenBehavior;
import org.ffp.hbm1201machine.common.menu.PyroOvenMenu;
import org.jetbrains.annotations.Nullable;

/** Pyrolysis oven, old {@code gui_pyrooven.png} panel (176x204). */
public class PyroOvenScreen extends BaseScreen<PyroOvenMenu> {

    private static final int ENERGY_X = 152;
    private static final int ENERGY_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    public PyroOvenScreen(PyroOvenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.PYROOVEN;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long power = menu.power();
        if (power > 0) {
            int fill = (int) Math.min(TANK_H, power * TANK_H / PyroOvenBehavior.MAX_POWER);
            if (fill > 0) {
                blit(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y + TANK_H - fill,
                    176, 64 - fill, 16, fill);
            }
        }

        int progress = Math.min(27, menu.progress() * 27 / menu.processTime());
        if (progress > 0) {
            blit(graphics, background, leftPos + 57, topPos + 47, 176, 0, progress, 12);
        }

        drawFluidGauge(graphics, leftPos + 8, topPos + 18, TANK_W, TANK_H,
            menu.inputFluid(), menu.inputAmount(), PyroOvenBehavior.TANK_CAPACITY);
        drawFluidGauge(graphics, leftPos + 116, topPos + 18, TANK_W, TANK_H,
            menu.outputFluid(), menu.outputAmount(), PyroOvenBehavior.TANK_CAPACITY);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X, ENERGY_Y, 16, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.fe(menu.power()) + " / " + UnitFormat.fe(PyroOvenBehavior.MAX_POWER)
                    + " FE (" + menu.consumption() + " FE/t)"));
        }
        if (isHovering(57, 47, 27, 12, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Progress: " + menu.progress() + " / " + menu.processTime() + " ticks"));
        }
        if (isHovering(8, 18, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.inputFluid(), menu.inputAmount(), PyroOvenBehavior.TANK_CAPACITY));
        }
        if (isHovering(116, 18, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.outputFluid(), menu.outputAmount(), PyroOvenBehavior.TANK_CAPACITY));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity));
    }
}
