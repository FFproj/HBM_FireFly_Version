package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.ElectrolyserBehavior;
import org.ffp.hbm1201machine.common.menu.ElectrolyserMenu;
import org.jetbrains.annotations.Nullable;

/** Electrolyser fluid mode, old {@code gui_electrolyser_fluid.png} 210x204. */
public class ElectrolyserScreen extends BaseScreen<ElectrolyserMenu> {

    private static final int INPUT_X = 42;
    private static final int OUTPUT1_X = 96;
    private static final int OUTPUT2_X = 116;
    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    private static final int ENERGY_X = 186;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 89;
    /** Old "enough power" lamp at (190,4), source (226,40) 9x12. */
    private static final int READY_X = 190;
    private static final int READY_Y = 4;

    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_Y = 26;
    private static final int PROGRESS_W = 12;
    private static final int PROGRESS_H = 41;

    public ElectrolyserScreen(ElectrolyserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 210;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.ELECTROLYSER_FLUID;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + INPUT_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.inputFluid(), menu.inputAmount(), ElectrolyserBehavior.TANK_CAPACITY);
        drawFluidGauge(graphics, leftPos + OUTPUT1_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.output1Fluid(), menu.output1Amount(), ElectrolyserBehavior.TANK_CAPACITY);
        drawFluidGauge(graphics, leftPos + OUTPUT2_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.output2Fluid(), menu.output2Amount(), ElectrolyserBehavior.TANK_CAPACITY);

        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 210, 0, 16, 89, menu.energy(), ElectrolyserBehavior.MAX_POWER);
        drawSheetGauge(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
            PROGRESS_W, PROGRESS_H, 226, 0, 12, 41,
            menu.progress(), Math.max(1, menu.duration()));

        if (menu.energy() >= menu.usage()) {
            blit(graphics, background, leftPos + READY_X, topPos + READY_Y, 226, 40, 9, 12);
        }
    }

    /** Old tab rect: (8,82) 54x12 switches to the metal view. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0
            && mouseX >= leftPos + 8 && mouseX < leftPos + 62
            && mouseY >= topPos + 82 && mouseY < topPos + 94
            && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(INPUT_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.inputFluid(), menu.inputAmount(), ElectrolyserBehavior.TANK_CAPACITY));
        }
        if (isHovering(OUTPUT1_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.output1Fluid(), menu.output1Amount(), ElectrolyserBehavior.TANK_CAPACITY));
        }
        if (isHovering(OUTPUT2_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.output2Fluid(), menu.output2Amount(), ElectrolyserBehavior.TANK_CAPACITY));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(ElectrolyserBehavior.MAX_POWER) + " FE"),
                Component.translatable("gui.hbm1201machine.usage_fe_op", UnitFormat.fe(menu.usage())));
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

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2 - 16, 7, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
