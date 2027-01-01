package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.ExcavatorBehavior;
import org.ffp.hbm1201machine.common.menu.ExcavatorMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Mining drill, old {@code gui_mining_drill.png} (242x204). The old panel is two sheets:
 * {@code (0,0,242,96)} and {@code (33,104,176,100)}; the space between is transparent.
 */
public class ExcavatorScreen extends BaseScreen<ExcavatorMenu> {

    private static final int TANK_X = 202;
    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    private static final int ENERGY_X = 220;
    private static final int ENERGY_Y = 18;

    private static final int READY_X = 224;
    private static final int READY_Y = 4;

    private static final int WARN_X = 171;
    private static final int WARN_Y = 74;

    private static final int TOGGLE_Y = 42;
    private static final int TOGGLE_W = 20;
    private static final int TOGGLE_H = 40;

    /** Drill, crusher, walling, vein miner, silk touch — same order as the old GUI. */
    private static final int[] TOGGLE_X = {6, 30, 54, 78, 102};
    private static final int[] ICON_X = {11, 35, 59, 83, 107};
    private static final int ICON_Y = 5;

    private static final int[] BUTTON_IDS = {
        ExcavatorBehavior.BUTTON_DRILL, ExcavatorBehavior.BUTTON_CRUSHER,
        ExcavatorBehavior.BUTTON_WALLING, ExcavatorBehavior.BUTTON_VEIN,
        ExcavatorBehavior.BUTTON_SILK
    };

    public ExcavatorScreen(ExcavatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 242;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.MINING_DRILL;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        blit(graphics, background, leftPos, topPos, 0, 0, 242, 96);
        blit(graphics, background, leftPos + 33, topPos + 104, 33, 104, 176, 100);
        renderPanel(graphics, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Old drill GUI shows no title, only the inventory label at x=41.
        graphics.drawString(font, Component.translatable("container.inventory"), 41,
            imageHeight - 94, 0x404040, false);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.tankFluid(), menu.tankAmount(), ExcavatorBehavior.TANK_CAPACITY);
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            TANK_W, TANK_H, 229, 104, TANK_W, TANK_H, menu.energy(), ExcavatorBehavior.MAX_POWER);

        if (menu.energy() > 0) {
            blit(graphics, background, leftPos + READY_X, topPos + READY_Y, 239, 156, 9, 12);
        }

        boolean blink = System.currentTimeMillis() % 1000 < 500;
        if (menu.drillTier() <= 0 && blink) {
            blit(graphics, background, leftPos + WARN_X, topPos + WARN_Y, 209, 154, 18, 18);
        }

        boolean[] toggles = {menu.drill(), menu.crusher(), menu.walling(), menu.vein(), menu.silk()};
        for (int i = 0; i < toggles.length; i++) {
            if (!toggles[i]) continue;
            blit(graphics, background, leftPos + TOGGLE_X[i], topPos + TOGGLE_Y,
                209, 114, TOGGLE_W, TOGGLE_H);
        }

        boolean ready = menu.drill() && menu.drillTier() > 0
            && menu.energy() >= Math.max(1, menu.consumption());
        drawIndicator(graphics, 0, menu.drill(), ready, blink);
        drawIndicator(graphics, 1, menu.crusher(), menu.crusher(), blink);
        drawIndicator(graphics, 2, menu.walling(), menu.walling(), blink);
        drawIndicator(graphics, 3, menu.vein(), menu.vein() && menu.drillVein(), blink);
        drawIndicator(graphics, 4, menu.silk(), menu.silk() && menu.drillSilk(), blink);
    }

    private void drawIndicator(GuiGraphics graphics, int index, boolean enabled, boolean good,
                               boolean blink) {
        if (!enabled) return;
        if (good) {
            blit(graphics, background, leftPos + ICON_X[index], topPos + ICON_Y, 209, 104, 10, 10);
        } else if (blink) {
            blit(graphics, background, leftPos + ICON_X[index], topPos + ICON_Y, 219, 104, 10, 10);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        String[] tips = {"gui.hbm1201machine.excavator.tip.drill",
            "gui.hbm1201machine.excavator.tip.crusher",
            "gui.hbm1201machine.excavator.tip.walling",
            "gui.hbm1201machine.excavator.tip.vein",
            "gui.hbm1201machine.excavator.tip.silk"};
        boolean[] toggles = {menu.drill(), menu.crusher(), menu.walling(), menu.vein(), menu.silk()};
        for (int i = 0; i < tips.length; i++) {
            if (!isHovering(TOGGLE_X[i], TOGGLE_Y, TOGGLE_W, TOGGLE_H, mouseX, mouseY)) continue;
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.tip_state", Component.translatable(tips[i]),
                    Component.translatable(toggles[i] ? "gui.hbm1201machine.state.on"
                        : "gui.hbm1201machine.state.off")),
                Component.translatable("gui.hbm1201machine.click_toggle"));
        }
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.tankFluid(), menu.tankAmount(), ExcavatorBehavior.TANK_CAPACITY));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(ExcavatorBehavior.MAX_POWER) + " FE"),
                Component.translatable("gui.hbm1201machine.excavator.drill", menu.drillTier(), menu.drillSpeed()));
        }
        if (isHovering(WARN_X, WARN_Y, 18, 18, mouseX, mouseY) && menu.drillTier() <= 0) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.excavator.no_drill"));
        }
        if (isHovering(136, 5, 54, 54, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Depth: " + menu.depth() + " (buffer fills, then spills)"));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = 0; i < TOGGLE_X.length; i++) {
                if (!isHovering(TOGGLE_X[i], TOGGLE_Y, TOGGLE_W, TOGGLE_H, mouseX, mouseY)) continue;
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BUTTON_IDS[i]);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity));
    }
}
