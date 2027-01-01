package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.GasTurbineBehavior;
import org.ffp.hbm1201machine.common.menu.GasTurbineMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Gas turbine, old {@code generators/gui_turbinegas.png} 176x223. Tanks/sprites/slots use the old
 * coordinates; the old smooth pie RPM dial and the animated startup digits are replaced by a
 * numeric RPM readout, and the thermometer is a plain filled bar.
 */
public class GasTurbineScreen extends BaseScreen<GasTurbineMenu> {

    private static final int GAS_X = 8, GAS_Y = 17, GAS_W = 16, GAS_H = 48;
    private static final int LUBE_X = 8, LUBE_Y = 71, LUBE_W = 16, LUBE_H = 32;
    private static final int WATER_X = 147, WATER_Y = 62, WATER_W = 16, WATER_H = 36;
    private static final int STEAM_X = 147, STEAM_Y = 22, STEAM_W = 16, STEAM_H = 36;

    private static final int ENERGY_X = 26, ENERGY_Y = 109, ENERGY_W = 142, ENERGY_H = 16;
    private static final int STATE_X = 80, STATE_Y = 32, STATE_W = 16, STATE_H = 16;
    private static final int AUTO_X = 74, AUTO_Y = 86, AUTO_W = 29, AUTO_H = 13;
    private static final int SLIDER_X = 36, SLIDER_Y = 37, SLIDER_W = 16, SLIDER_H = 66;
    private static final int THERMO_X = 133, THERMO_Y = 23, THERMO_W = 8, THERMO_H = 72;
    private static final int DIAL_X = 64, DIAL_Y = 16, DIAL_W = 48, DIAL_H = 48;

    public GasTurbineScreen(GasTurbineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 223;
        this.background = MachineGuiTextures.TURBINEGAS;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            double cx = leftPos + STATE_X + STATE_W / 2.0D;
            double cy = topPos + STATE_Y + STATE_H / 2.0D;
            if (Math.hypot(mouseX - cx, mouseY - cy) <= 8.0D) {
                playButtonClick();
                click(GasTurbineMenu.BUTTON_STATE);
                return true;
            }
            if (isHovering(AUTO_X, AUTO_Y, AUTO_W, AUTO_H, mouseX, mouseY)) {
                playButtonClick();
                click(GasTurbineMenu.BUTTON_AUTO);
                return true;
            }
            if (isHovering(SLIDER_X, SLIDER_Y, SLIDER_W, SLIDER_H, mouseX, mouseY)) {
                playButtonClick();
                setSliderFromMouse(mouseY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX,
                                double dragY) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null
            && isHovering(SLIDER_X, SLIDER_Y, SLIDER_W, SLIDER_H, mouseX, mouseY)) {
            setSliderFromMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    private void setSliderFromMouse(double mouseY) {
        int pos = (int) Math.round(topPos + 100 - mouseY);
        pos = Math.max(0, Math.min(GasTurbineBehavior.MAX_SLIDER, pos));
        click(GasTurbineMenu.BUTTON_SLIDER_BASE + pos);
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + GAS_X, topPos + GAS_Y, GAS_W, GAS_H,
            menu.gasFluid(), menu.gasAmount(), GasTurbineBehavior.GAS_CAPACITY);
        drawFluidGauge(graphics, leftPos + LUBE_X, topPos + LUBE_Y, LUBE_W, LUBE_H,
            fluid("lubricant"), menu.lubeAmount(),
            GasTurbineBehavior.LUBE_CAPACITY);
        drawFluidGauge(graphics, leftPos + WATER_X, topPos + WATER_Y, WATER_W, WATER_H,
            net.minecraft.world.level.material.Fluids.WATER, menu.waterAmount(),
            GasTurbineBehavior.WATER_CAPACITY);
        drawFluidGauge(graphics, leftPos + STEAM_X, topPos + STEAM_Y, STEAM_W, STEAM_H,
            fluid("hotsteam"), menu.steamAmount(),
            GasTurbineBehavior.STEAM_CAPACITY);

        int fill = (int) Math.min(ENERGY_W,
            menu.energy() * ENERGY_W / GasTurbineBehavior.MAX_POWER);
        if (fill > 0) {
            graphics.blit(background, leftPos + ENERGY_X, topPos + ENERGY_Y, 0, 223,
                fill, ENERGY_H);
        }

        int stateU = switch (menu.state()) {
            case -1 -> 194;
            case 1 -> 210;
            default -> 178;
        };
        graphics.blit(background, leftPos + STATE_X, topPos + STATE_Y, stateU, 38,
            STATE_W, STATE_H);

        graphics.blit(background, leftPos + AUTO_X, topPos + AUTO_Y, 194,
            menu.autoMode() ? 11 : 24, AUTO_W, AUTO_H);

        int thumbY = topPos + 97 - menu.slider();
        graphics.blit(background, leftPos + SLIDER_X, thumbY, 178, 0, SLIDER_W, 6);

        int tempFill = (int) Math.min(THERMO_H, Math.max(0, menu.temp()) * THERMO_H / 800.0F);
        if (tempFill > 0) {
            int color = menu.temp() >= 600 ? 0xFFFF4A2A
                : menu.temp() >= 400 ? 0xFFFFA02A : 0xFFFFD84A;
            graphics.fill(leftPos + THERMO_X, topPos + THERMO_Y + THERMO_H - tempFill,
                leftPos + THERMO_X + THERMO_W, topPos + THERMO_Y + THERMO_H, color);
        }

        // Old smooth pie dial: numeric readout in the same 48x48 area.
        String rpm = Integer.toString(menu.rpm());
        int color = menu.state() == 1 ? 0xFFE0FFE0 : 0xFFC0C0C0;
        graphics.drawString(font, rpm,
            leftPos + DIAL_X + DIAL_W / 2 - font.width(rpm) / 2,
            topPos + DIAL_Y + DIAL_H / 2 - 4, color, false);
        Component label = Component.translatable(switch (menu.state()) {
            case -1 -> "gui.hbm1201machine.gas_turbine.dial_start";
            case 1 -> "gui.hbm1201machine.gas_turbine.dial_online";
            default -> "gui.hbm1201machine.gas_turbine.dial_offline";
        });
        graphics.drawString(font, label,
            leftPos + DIAL_X + DIAL_W / 2 - font.width(label) / 2,
            topPos + DIAL_Y + DIAL_H + 1, color, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(GAS_X, GAS_Y, GAS_W, GAS_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.gasFluid(), menu.gasAmount(),
                GasTurbineBehavior.GAS_CAPACITY, "Fuel gas"));
        }
        if (isHovering(LUBE_X, LUBE_Y, LUBE_W, LUBE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.gas_turbine.lubricant", menu.lubeAmount(), GasTurbineBehavior.LUBE_CAPACITY));
        }
        if (isHovering(WATER_X, WATER_Y, WATER_W, WATER_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.gas_turbine.water", menu.waterAmount(), GasTurbineBehavior.WATER_CAPACITY));
        }
        if (isHovering(STEAM_X, STEAM_Y, STEAM_W, STEAM_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.gas_turbine.steam", menu.steamAmount(), GasTurbineBehavior.STEAM_CAPACITY));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(GasTurbineBehavior.MAX_POWER) + " FE"));
        }
        if (isHovering(SLIDER_X, SLIDER_Y, SLIDER_W, SLIDER_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.gas_turbine.power", menu.slider() * 100 / GasTurbineBehavior.MAX_SLIDER),
                Component.translatable("gui.hbm1201machine.gas_turbine.throttle", menu.throttle()));
        }
        if (isHovering(AUTO_X, AUTO_Y, AUTO_W, AUTO_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.autoMode() ? "gui.hbm1201machine.gas_turbine.auto_on"
                    : "gui.hbm1201machine.gas_turbine.auto_off"));
        }
        if (isHovering(STATE_X, STATE_Y, STATE_W, STATE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                menu.state() == 1 ? "gui.hbm1201machine.gas_turbine.state_running"
                    : menu.state() == -1 ? "gui.hbm1201machine.gas_turbine.state_starting"
                    : "gui.hbm1201machine.gas_turbine.state_offline"));
        }
        if (isHovering(THERMO_X, THERMO_Y, THERMO_W, THERMO_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.gas_turbine.temperature", menu.temp()));
        }
        if (isHovering(DIAL_X, DIAL_Y, DIAL_W, DIAL_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.gas_turbine.rpm", menu.rpm()),
                Component.translatable("gui.hbm1201machine.turbofan.output", UnitFormat.fe(menu.output())));
        }
    }

    private Component tankLine(@Nullable Fluid fluid, int amount, int capacity, String fallback) {
        String name = fluid == null ? fallback
            : new net.minecraftforge.fluids.FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + " " + amount + " / " + capacity + " mB");
    }

    @Nullable
    private static Fluid fluid(String path) {
        return net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(
            new net.minecraft.resources.ResourceLocation("hbm1201resource", path));
    }
}
