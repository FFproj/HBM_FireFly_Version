package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.OreSlopperBehavior;
import org.ffp.hbm1201machine.common.menu.OreSlopperMenu;
import org.jetbrains.annotations.Nullable;

/** Ore slopper, old {@code gui_ore_slopper.png} 176x204: water/slop gauges, energy, progress. */
public class OreSlopperScreen extends BaseScreen<OreSlopperMenu> {

    private static final int WATER_X = 26;
    private static final int WATER_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    private static final int SLOP_X = 116;

    private static final int ENERGY_X = 8;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_W = 16;

    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_Y = 18;
    private static final int PROGRESS_W = 34;
    private static final int PROGRESS_H = 34;

    private static final int READY_X = 12;
    private static final int READY_Y = 4;

    public OreSlopperScreen(OreSlopperMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.ORESLOPPER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + WATER_X, topPos + WATER_Y, TANK_W, TANK_H,
            menu.waterFluid(), menu.waterAmount(), OreSlopperBehavior.TANK_CAPACITY);
        drawFluidGauge(graphics, leftPos + SLOP_X, topPos + WATER_Y, TANK_W, TANK_H,
            menu.slopFluid(), menu.slopAmount(), OreSlopperBehavior.TANK_CAPACITY);
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, TANK_H, 176, 34, 16, 52, menu.energy(), OreSlopperBehavior.MAX_POWER);
        drawSheetGauge(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
            PROGRESS_W, PROGRESS_H, 176, 0, PROGRESS_W, PROGRESS_H,
            menu.progress(), Math.max(1, menu.duration()));
        if (menu.usage() > 0 && menu.energy() >= menu.usage()) {
            blit(graphics, background, leftPos + READY_X, topPos + READY_Y, 202, 34, 9, 12);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(WATER_X, WATER_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.waterFluid(), menu.waterAmount(), OreSlopperBehavior.TANK_CAPACITY));
        }
        if (isHovering(SLOP_X, WATER_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.slopFluid(), menu.slopAmount(), OreSlopperBehavior.TANK_CAPACITY));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(OreSlopperBehavior.MAX_POWER) + " FE"),
                Component.translatable("gui.hbm1201machine.usage_fe_t", UnitFormat.fe(menu.usage())));
        }
        if (isHovering(PROGRESS_X, PROGRESS_Y, PROGRESS_W, PROGRESS_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.progress() + " / " + menu.duration() + " t"));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity));
    }
}
