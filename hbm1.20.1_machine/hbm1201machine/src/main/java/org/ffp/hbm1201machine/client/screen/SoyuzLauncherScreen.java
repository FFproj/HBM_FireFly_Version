package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.SoyuzLauncherBehavior;
import org.ffp.hbm1201machine.common.menu.SoyuzLauncherMenu;
import org.jetbrains.annotations.Nullable;

/**
 * 1.0.27 {@code GUISoyuzLauncher}: 176x222 {@code gui_soyuz.png}. The four item slots have ghost
 * status icons at (61,17)/(61,35)/(115,17)/(115,35); the two mode buttons are stacked at
 * (88,17) and (88,35); the start button is at (151,17). Tanks (8/26, 36..88) and the energy
 * bar (49, 72..106) are bottom-up gauges. Countdown is drawn at (153.5, 37.5) at half scale.
 */
public class SoyuzLauncherScreen extends BaseScreen<SoyuzLauncherMenu> {

    private static final int TANK_Y = 36;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int KEROSENE_X = 8;
    private static final int OXYGEN_X = 26;
    private static final int ENERGY_X = 49;
    private static final int ENERGY_Y = 72;
    private static final int ENERGY_W = 6;
    private static final int ENERGY_H = 34;

    public SoyuzLauncherScreen(SoyuzLauncherMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.background = MachineGuiTextures.SOYUZ;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            // Mode switch: top icon = satellite (0), bottom icon = cargo (1).
            if (isHovering(88, 17, 18, 18, mouseX, mouseY)) {
                if (menu.mode() != 0) click(SoyuzLauncherMenu.BUTTON_MODE);
                playButtonClick();
                return true;
            }
            if (isHovering(88, 35, 18, 18, mouseX, mouseY)) {
                if (menu.mode() != 1) click(SoyuzLauncherMenu.BUTTON_MODE);
                playButtonClick();
                return true;
            }
            if (isHovering(151, 17, 18, 18, mouseX, mouseY)) {
                click(SoyuzLauncherMenu.BUTTON_START);
                playButtonClick();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void click(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Bottom-up tanks and the 6x34 energy bar from the old texture's right-hand strip.
        drawFluidGauge(graphics, leftPos + KEROSENE_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.keroseneFluid(), menu.keroseneAmount(), SoyuzLauncherBehavior.SATELLITE_FUEL);
        drawFluidGauge(graphics, leftPos + OXYGEN_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.oxygenFluid(), menu.oxygenAmount(), SoyuzLauncherBehavior.SATELLITE_FUEL);
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 194, 18, 6, ENERGY_H,
            menu.energy(), SoyuzLauncherBehavior.MAX_POWER);

        // Selected mode highlight (old x=88, y=17+mode*18, u=176+mode*18, v=18).
        int mode = menu.mode();
        blit(graphics, background, leftPos + 88, topPos + 17 + mode * 18,
            176 + mode * 18, 18, 18, 18);

        // Ghost icons behind the four required-item slots (old 1px up-left of the slot).
        blit(graphics, background, leftPos + 61, topPos + 17,
            176 + (menu.hasRocket() ? 18 : 0), 0, 18, 18);
        int designator = menu.designator();
        if (designator > 0) {
            blit(graphics, background, leftPos + 61, topPos + 35,
                176 + (designator - 1) * 18, 0, 18, 18);
        }
        int orbital = menu.orbital();
        if (orbital > 0) {
            blit(graphics, background, leftPos + 115, topPos + 35,
                176 + (orbital - 1) * 18, 0, 18, 18);
        }
        int satellite = menu.satellite();
        if (satellite > 0) {
            blit(graphics, background, leftPos + 115, topPos + 17,
                176 + (satellite - 1) * 18, 0, 18, 18);
        }

        if (menu.starting()) {
            blit(graphics, background, leftPos + 151, topPos + 17, 176, 54, 18, 18);
        }

        // Fuel/power present indicators: ready = u212, missing = u218, 6x8.
        drawReadyIcon(graphics, 13, 23, menu.keroseneAmount() >= menu.fuelRequired());
        drawReadyIcon(graphics, 31, 23, menu.oxygenAmount() >= menu.fuelRequired());
        drawReadyIcon(graphics, 49, 59, menu.energy() >= SoyuzLauncherBehavior.POWER_REQUIRED);

        // Old half-scale countdown at (153.5, 37.5).
        int countdown = menu.countdown();
        String secs = String.format("%02d", countdown / 20);
        String cents = String.format("%02d", (countdown % 20) * 5);
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0.0F);
        graphics.pose().scale(0.5F, 0.5F, 1.0F);
        graphics.drawString(font, secs + ":" + cents, (int) (153.5F / 0.5F),
            (int) (37.5F / 0.5F), 0xFF0000, false);
        graphics.pose().popPose();
    }

    private void drawReadyIcon(GuiGraphics graphics, int x, int y, boolean ready) {
        blit(graphics, background, leftPos + x, topPos + y, ready ? 212 : 218, 0, 6, 8);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(KEROSENE_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                fuelLines(menu.keroseneFluid(), menu.keroseneAmount(),
                    "gui.hbm1201machine.soyuz.kerosene"));
        }
        if (isHovering(OXYGEN_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                fuelLines(menu.oxygenFluid(), menu.oxygenAmount(),
                    "gui.hbm1201machine.soyuz.oxygen"));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(SoyuzLauncherBehavior.MAX_POWER) + " FE"),
                Component.translatable("gui.hbm1201machine.soyuz.power_required",
                    UnitFormat.fe(SoyuzLauncherBehavior.POWER_REQUIRED)));
        }

        // Required fuel directly on the fuel input slots.
        if (isHovering(8, 90, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                fuelSlotLines(menu.keroseneFluid(), menu.keroseneAmount(),
                    "gui.hbm1201machine.soyuz.kerosene"));
        }
        if (isHovering(26, 90, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                fuelSlotLines(menu.oxygenFluid(), menu.oxygenAmount(),
                    "gui.hbm1201machine.soyuz.oxygen"));
        }
        if (isHovering(8, 108, 16, 16, mouseX, mouseY)
            || isHovering(26, 108, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.soyuz.empty_output"));
        }

        // Old slot explanations (jar hover boxes at 43/133; also cover the actual slots).
        if (isHovering(43, 17, 18, 18, mouseX, mouseY)
            || isHovering(61, 17, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("desc.gui.soyuz.rocket"));
        }
        if (isHovering(43, 35, 18, 18, mouseX, mouseY)
            || isHovering(61, 35, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("desc.gui.soyuz.designator"));
        }
        if (isHovering(115, 17, 18, 18, mouseX, mouseY)
            || isHovering(133, 17, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("desc.gui.soyuz.payload"));
        }
        if (isHovering(115, 35, 18, 18, mouseX, mouseY)
            || isHovering(133, 35, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("desc.gui.soyuz.orbital"));
        }

        if (isHovering(88, 17, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("desc.gui.soyuz.satellite"));
        }
        if (isHovering(88, 35, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("desc.gui.soyuz.cargo"));
        }
        if (isHovering(151, 17, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.soyuz.start"));
        }
    }

    private Component[] fuelLines(@Nullable Fluid fluid, int amount, String fallbackKey) {
        Component name = fluid == null
            ? Component.translatable(fallbackKey)
            : fluid.getFluidType().getDescription();
        return new Component[]{
            name,
            Component.translatable("gui.hbm1201machine.soyuz.fuel_required",
                menu.fuelRequired()),
            Component.translatable("gui.hbm1201machine.soyuz.fuel_stored", amount,
                SoyuzLauncherBehavior.SATELLITE_FUEL)
        };
    }

    private Component[] fuelSlotLines(@Nullable Fluid fluid, int amount, String fallbackKey) {
        Component[] base = fuelLines(fluid, amount, fallbackKey);
        Component[] all = java.util.Arrays.copyOf(base, base.length + 1);
        all[base.length] = Component.translatable("gui.hbm1201machine.soyuz.fuel_input_hint");
        return all;
    }
}
