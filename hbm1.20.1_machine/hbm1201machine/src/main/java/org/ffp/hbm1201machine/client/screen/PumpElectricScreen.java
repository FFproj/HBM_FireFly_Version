package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.PumpElectricBehavior;
import org.ffp.hbm1201machine.common.menu.PumpElectricMenu;

/**
 * Electric pump. The old mod had no GUI for it, so it reuses the tank/barrel panel (a pump is a
 * fluid machine) and lays out the two live values in the old frame: the centre cut-out shows the
 * internal water tank, the right column shows the FE buffer, and the old mode-button square is the
 * running LED. The panel's six slot frames stay as UI shell (no interactive slots yet).
 */
public class PumpElectricScreen extends BaseScreen<PumpElectricMenu> {

    private static final int TANK_X = 71;
    private static final int TANK_Y = 17;
    private static final int TANK_W = 34;
    private static final int TANK_H = 52;

    private static final int ENERGY_X = 125;
    private static final int ENERGY_Y = 17;
    private static final int ENERGY_W = 18;
    private static final int ENERGY_H = 54;

    private static final int LED_X = 151;
    private static final int LED_Y = 34;
    private static final int LED_SIZE = 18;

    private static final int INFO_X = 8;
    private static final int INFO_Y = 6;

    private static final int BATTERY_X = 8;
    private static final int BATTERY_Y = 17;

    public PumpElectricScreen(PumpElectricMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.BARREL;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            Fluids.WATER, menu.water(), menu.waterCapacity());
        drawSheetGauge(graphics, MachineGuiTextures.BATTERY,
            leftPos + ENERGY_X, topPos + ENERGY_Y, ENERGY_W, ENERGY_H,
            176, 0, ENERGY_W, 52, menu.energy(), menu.energyMax());

        int ledX = leftPos + LED_X;
        int ledY = topPos + LED_Y;
        graphics.fill(ledX, ledY, ledX + LED_SIZE, ledY + LED_SIZE, 0xFF373737);
        graphics.fill(ledX + 2, ledY + 2, ledX + LED_SIZE - 2, ledY + LED_SIZE - 2,
            menu.isRunning() ? 0xFF55FF55 : 0xFFAA3333);

        drawInfoIcon(graphics, INFO_BLUE_SMALL, leftPos + INFO_X, topPos + INFO_Y);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font,
            Component.translatable(menu.isRunning()
                ? "gui.hbm1201machine.status.on"
                : "gui.hbm1201machine.status.off"),
            152, 17, menu.isRunning() ? 0x008000 : 0x800000, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(BATTERY_X, BATTERY_Y, 16, 16, mouseX, mouseY)) {
            ItemStack battery = menu.batteryStack();
            if (battery.isEmpty()) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.battery.slot"));
            } else {
                IEnergyStorage storage = battery.getCapability(ForgeCapabilities.ENERGY).orElse(null);
                if (storage == null) {
                    tooltip(graphics, mouseX, mouseY,
                        Component.translatable("gui.hbm1201machine.battery.invalid"));
                } else {
                    tooltip(graphics, mouseX, mouseY,
                        Component.translatable("gui.hbm1201machine.battery.energy",
                            UnitFormat.fe(storage.getEnergyStored()),
                            UnitFormat.fe(storage.getMaxEnergyStored())));
                }
            }
        }
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.water",
                    UnitFormat.mb(menu.water()), UnitFormat.mb(menu.waterCapacity())));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.energy",
                    UnitFormat.fe(menu.energy()), UnitFormat.fe(menu.energyMax())));
        }
        if (isHovering(LED_X, LED_Y, LED_SIZE, LED_SIZE, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.isRunning()
                    ? "gui.hbm1201machine.status.running"
                    : "gui.hbm1201machine.status.idle"));
        }
        if (isHovering(INFO_X, INFO_Y, 8, 8, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.pump.rate",
                    UnitFormat.mbPerTick(PumpElectricBehavior.WATER_PER_TICK)),
                Component.translatable("gui.hbm1201machine.pump.cost",
                    UnitFormat.fePerTick(PumpElectricBehavior.FE_PER_TICK)));
        }
    }
}
