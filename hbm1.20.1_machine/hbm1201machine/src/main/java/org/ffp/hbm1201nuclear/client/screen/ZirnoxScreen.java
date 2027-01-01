package org.ffp.hbm1201nuclear.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.client.screen.MachineGuiTextures;
import org.ffp.hbm1201nuclear.common.machine.ZirnoxBehavior;
import org.ffp.hbm1201nuclear.common.menu.ZirnoxMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code GUIReactorZirnox} (203x256). The printed sheet carries the dial faces and slot art;
 * the needles, tank indicators, the ON glow grid and the info icons are drawn on top exactly like
 * the 1.7.10 original.
 */
public class ZirnoxScreen extends BaseScreen<ZirnoxMenu> {

    private static final int HEAT_DIAL_X = 169;
    private static final int HEAT_DIAL_Y = 42;
    private static final int PRESSURE_DIAL_X = 187;
    private static final int PRESSURE_DIAL_Y = 42;

    private static final int CO2_GAUGE_X = 144;
    private static final int WATER_GAUGE_X = 180;
    private static final int STEAM_GAUGE_X = 162;
    private static final int TANK_GAUGE_Y = 114;
    private static final int TANK_GAUGE_SCALE = 14;

    private static final int TOGGLE_X = 144;
    private static final int TOGGLE_Y = 35;
    private static final int TOGGLE_W = 14;
    private static final int TOGGLE_H = 14;

    private static final int VENT_X = 151;
    private static final int VENT_Y = 51;
    private static final int VENT_W = 36;
    private static final int VENT_H = 36;

    public ZirnoxScreen(ZirnoxMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 203;
        this.imageHeight = 256;
        this.background = MachineGuiTextures.ZIRNOX;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            if (isHovering(TOGGLE_X, TOGGLE_Y, TOGGLE_W, TOGGLE_H, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    ZirnoxMenu.BUTTON_TOGGLE);
                return true;
            }
            if (isHovering(VENT_X, VENT_Y, VENT_W, VENT_H, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    ZirnoxMenu.BUTTON_VENT);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Tank indicators: old drawSmoothLinearGauge, a 7 px tick sliding along a 14 px track.
        linearGauge(graphics, leftPos + CO2_GAUGE_X, topPos + TANK_GAUGE_Y,
            fraction(menu.carbonDioxideAmount(), menu.carbonDioxideCapacity()));
        linearGauge(graphics, leftPos + WATER_GAUGE_X, topPos + TANK_GAUGE_Y,
            fraction(menu.waterAmount(), menu.waterCapacity()));
        linearGauge(graphics, leftPos + STEAM_GAUGE_X, topPos + TANK_GAUGE_Y,
            fraction(menu.steamAmount(), menu.steamCapacity()));

        // Heat and pressure dials: old drawSmoothGauge needle, 270° sweep starting at 1:30.
        needle(graphics, leftPos + HEAT_DIAL_X, topPos + HEAT_DIAL_Y,
            fraction(menu.heat(), ZirnoxBehavior.MAX_HEAT));
        needle(graphics, leftPos + PRESSURE_DIAL_X, topPos + PRESSURE_DIAL_Y,
            fraction(menu.pressure(), ZirnoxBehavior.MAX_PRESSURE));

        if (menu.isOn()) {
            for (int x = 0; x < 4; x++) {
                for (int y = 0; y < 4; y++) {
                    blit(graphics, background, leftPos + 7 + 36 * x, topPos + 15 + 36 * y,
                        238, 238, 18, 18);
                }
            }
            for (int x = 0; x < 3; x++) {
                for (int y = 0; y < 3; y++) {
                    blit(graphics, background, leftPos + 25 + 36 * x, topPos + 33 + 36 * y,
                        238, 238, 18, 18);
                }
            }
            blit(graphics, background, leftPos + 142, topPos + 15, 220, 238, 18, 18);
        }

        drawInfoIcon(graphics, INFO_BLUE_LARGE, leftPos - 16, topPos + 36);
        drawInfoIcon(graphics, INFO_GREEN_LARGE, leftPos - 16, topPos + 52);
        if (menu.waterAmount() <= 0) {
            drawInfoIcon(graphics, WARN_RED_LARGE, leftPos - 16, topPos + 68);
        }
        if (menu.carbonDioxideAmount() <= 4_000) {
            drawInfoIcon(graphics, WARN_RED_LARGE, leftPos - 16, topPos + 84);
        }
    }

    /** One horizontal tick: 2 px wide, 7 px tall, sliding 14 px to the right. */
    private void linearGauge(GuiGraphics graphics, int x, int y, double progress) {
        int dx = (int) Math.round(progress * TANK_GAUGE_SCALE);
        graphics.fill(x + dx - 1, y - 2, x + dx + 1, y + 5, 0xFF7F0000);
    }

    /** Old drawSmoothGauge needle: 5 px long, sweeping -45°..-315° (1:30 clockwise onto 10:30). */
    private void needle(GuiGraphics graphics, int cx, int cy, double progress) {
        double angle = Math.toRadians(-progress * 270.0D - 45.0D);
        double dx = -Math.sin(angle) * 5.0D;
        double dy = Math.cos(angle) * 5.0D;
        for (int i = 0; i <= 5; i++) {
            int px = (int) Math.round(cx + dx * i / 5.0D);
            int py = (int) Math.round(cy + dy * i / 5.0D);
            graphics.fill(px, py, px + 2, py + 2, 0xFF7F0000);
        }
    }

    private static double fraction(long value, long capacity) {
        if (capacity <= 0) return 0.0D;
        return Math.max(0.0D, Math.min(1.0D, (double) value / capacity));
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(142, 108, 18, 12, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.carbonDioxideFluid(), menu.carbonDioxideAmount(),
                    menu.carbonDioxideCapacity()));
        }
        if (isHovering(178, 108, 18, 12, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.waterFluid(), menu.waterAmount(), menu.waterCapacity()));
        }
        if (isHovering(160, 108, 18, 12, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.steamFluid(), menu.steamAmount(), menu.steamCapacity()));
        }
        if (isHovering(160, 33, 18, 17, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                "gui.hbm1201nuclear.zirnox.temperature",
                Math.round(menu.heat() * 0.00001D * 780.0D + 20.0D)));
        }
        if (isHovering(178, 33, 18, 17, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                "gui.hbm1201nuclear.zirnox.pressure",
                Math.round(menu.pressure() * 0.00001D * 30.0D)));
        }
        if (isHovering(-16, 36, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, desc("coolant"));
        }
        if (isHovering(-16, 52, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, desc("pressure"));
        }
        if (isHovering(-16, 68, 16, 16, mouseX, mouseY) && menu.waterAmount() <= 0) {
            tooltip(graphics, mouseX, mouseY, desc("warning1"));
        }
        if (isHovering(-16, 84, 16, 16, mouseX, mouseY) && menu.carbonDioxideAmount() <= 4_000) {
            tooltip(graphics, mouseX, mouseY, desc("warning2"));
        }
        if (isHovering(TOGGLE_X, TOGGLE_Y, TOGGLE_W, TOGGLE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.isOn()
                    ? "gui.hbm1201nuclear.zirnox.on" : "gui.hbm1201nuclear.zirnox.off"),
                menu.isRedstonePowered()
                    ? Component.translatable("gui.hbm1201nuclear.zirnox.redstone")
                    : Component.translatable("gui.hbm1201nuclear.zirnox.toggle"));
        }
        if (isHovering(VENT_X, VENT_Y, VENT_W, VENT_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201nuclear.zirnox.vent",
                    ZirnoxBehavior.VENT_AMOUNT));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        String name = fluid == null ? "Empty"
            : new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + " " + amount + " / " + capacity + " mB");
    }

    private static Component desc(String key) {
        return Component.translatable("desc.hbm1201nuclear.zirnox." + key);
    }
}
