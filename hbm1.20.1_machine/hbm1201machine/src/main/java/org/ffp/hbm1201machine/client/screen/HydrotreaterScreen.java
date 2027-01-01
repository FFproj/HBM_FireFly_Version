package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.HydrotreaterBehavior;
import org.ffp.hbm1201machine.common.menu.HydrotreaterMenu;
import org.jetbrains.annotations.Nullable;

/** Hydrotreater, old {@code gui_hydrotreater.png} 176x238. */
public class HydrotreaterScreen extends BaseScreen<HydrotreaterMenu> {

    private static final int OIL_X = 35;
    private static final int HYDROGEN_X = 53;
    private static final int OUTPUT1_X = 125;
    private static final int OUTPUT2_X = 143;
    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    private static final int ENERGY_X = 17;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 52;

    private static final int CATALYST_X = 89;
    private static final int CATALYST_Y = 36;

    public HydrotreaterScreen(HydrotreaterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 238;
        this.background = MachineGuiTextures.HYDROTREATER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + OIL_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.oilFluid(), menu.oilAmount(), HydrotreaterBehavior.OIL_CAPACITY);
        drawFluidGauge(graphics, leftPos + HYDROGEN_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.hydrogenFluid(), menu.hydrogenAmount(), HydrotreaterBehavior.HYDROGEN_CAPACITY);
        drawFluidGauge(graphics, leftPos + OUTPUT1_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.output1Fluid(), menu.output1Amount(), HydrotreaterBehavior.OUTPUT_CAPACITY);
        drawFluidGauge(graphics, leftPos + OUTPUT2_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.output2Fluid(), menu.output2Amount(), HydrotreaterBehavior.OUTPUT_CAPACITY);
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 176, 0, 16, 52,
            menu.energy(), HydrotreaterBehavior.MAX_POWER);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(OIL_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.oilFluid(), menu.oilAmount(),
                    HydrotreaterBehavior.OIL_CAPACITY, 0));
        }
        if (isHovering(HYDROGEN_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.hydrogenFluid(), menu.hydrogenAmount(),
                    HydrotreaterBehavior.HYDROGEN_CAPACITY, menu.hydrogenPressure()));
        }
        if (isHovering(OUTPUT1_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.output1Fluid(), menu.output1Amount(),
                    HydrotreaterBehavior.OUTPUT_CAPACITY, 0));
        }
        if (isHovering(OUTPUT2_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.output2Fluid(), menu.output2Amount(),
                    HydrotreaterBehavior.OUTPUT_CAPACITY, 0));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(HydrotreaterBehavior.MAX_POWER) + " FE"),
                Component.translatable("gui.hbm1201machine.usage_fe_op", UnitFormat.fe(HydrotreaterBehavior.POWER_PER_OP)));
        }
        if (isHovering(CATALYST_X, CATALYST_Y, 16, 16, mouseX, mouseY)
            && menu.slots.get(HydrotreaterBehavior.CATALYST_SLOT).getItem().isEmpty()) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.hydrotreater.requires_converter"));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity, int pressure) {
        if (fluid == null || amount <= 0) {
            return pressure > 0
                ? Component.translatable("gui.hbm1201machine.hydrotreater.empty_pressure", pressure)
                : Component.translatable("gui.hbm1201machine.empty");
        }
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        String line = name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity);
        if (pressure > 0) line += ", " + pressure + " PU";
        return Component.literal(line);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 5, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
