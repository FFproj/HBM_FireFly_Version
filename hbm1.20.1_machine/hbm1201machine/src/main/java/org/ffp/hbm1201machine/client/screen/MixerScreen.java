package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.MixerBehavior;
import org.ffp.hbm1201machine.common.menu.MixerMenu;
import org.jetbrains.annotations.Nullable;

/** Mixer, old {@code gui_mixer.png} 176x204. */
public class MixerScreen extends BaseScreen<MixerMenu> {

    // Positions are measured from the port's gui_mixer.png (the sheet is not the same layout as
    // the 1.7.10 ContainerMixer: the whole machine panel sits ~9 px left of the old numbers).
    private static final int IN1_X = 43;
    private static final int IN2_X = 52;
    private static final int OUT_X = 117;
    // The sheet's gauge holes start at y=23 (slots below at y=77); keep the whole machine panel
    // one third of a slot lower than the old ContainerMixer numbers.
    private static final int TANK_Y = 23;
    private static final int IN_W = 7;
    private static final int OUT_W = 16;
    private static final int TANK_H = 52;

    private static final int ENERGY_X = 23;
    private static final int ENERGY_Y = 23;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 52;

    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_Y = 36;
    private static final int PROGRESS_W = 52;
    private static final int PROGRESS_H = 44;

    private static final int RECIPE_X = 62;
    private static final int RECIPE_Y = 22;
    private static final int RECIPE_W = 12;
    private static final int RECIPE_H = 12;

    public MixerScreen(MixerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.MIXER;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && menu.recipeCount() > 1
            && isHovering(RECIPE_X, RECIPE_Y, RECIPE_W, RECIPE_H, mouseX, mouseY)) {
            playButtonClick();
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    MixerMenu.BUTTON_CYCLE_RECIPE);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + IN1_X, topPos + TANK_Y, IN_W, TANK_H,
            menu.input1Fluid(), menu.input1Amount(), MixerBehavior.INPUT_CAPACITY);
        drawFluidGauge(graphics, leftPos + IN2_X, topPos + TANK_Y, IN_W, TANK_H,
            menu.input2Fluid(), menu.input2Amount(), MixerBehavior.INPUT_CAPACITY);
        drawFluidGauge(graphics, leftPos + OUT_X, topPos + TANK_Y, OUT_W, TANK_H,
            menu.outputFluid(), menu.outputAmount(), MixerBehavior.OUTPUT_CAPACITY);

        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 176, 0, 16, 52, menu.energy(), MixerBehavior.MAX_POWER);
        // Old mixer progress is a horizontal arrow strip (width scales), not a vertical fill.
        int progressWidth = (int) Math.min(PROGRESS_W,
            (long) menu.progress() * PROGRESS_W / Math.max(1, menu.duration()));
        if (progressWidth > 0) {
            blit(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
                192, 0, progressWidth, PROGRESS_H);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(IN1_X, TANK_Y, IN_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.input1Fluid(), menu.input1Amount(), MixerBehavior.INPUT_CAPACITY));
        }
        if (isHovering(IN2_X, TANK_Y, IN_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.input2Fluid(), menu.input2Amount(), MixerBehavior.INPUT_CAPACITY));
        }
        if (isHovering(OUT_X, TANK_Y, OUT_W, TANK_H, mouseX, mouseY)) {
            if (menu.outputFluid() == null) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.mixer.empty_no_output"),
                    Component.translatable("gui.hbm1201machine.mixer.insert_identifier"));
            } else {
                tooltip(graphics, mouseX, mouseY,
                    tankLine(menu.outputFluid(), menu.outputAmount(),
                        MixerBehavior.OUTPUT_CAPACITY),
                    Component.translatable("gui.hbm1201machine.mixer.recipes", Math.max(1, menu.recipeCount())));
            }
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(MixerBehavior.MAX_POWER) + " FE"),
                Component.translatable("gui.hbm1201machine.usage_fe_t", UnitFormat.fe(menu.usage())));
        }
        if (isHovering(PROGRESS_X, PROGRESS_Y, PROGRESS_W, PROGRESS_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.progress() + " / " + menu.duration() + " t"));
        }
        if (isHovering(RECIPE_X, RECIPE_Y, RECIPE_W, RECIPE_H, mouseX, mouseY)) {
            if (menu.outputFluid() == null) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.mixer.no_output_fluid"),
                    Component.translatable("gui.hbm1201machine.mixer.insert_identifier"));
            } else if (menu.recipeCount() <= 0) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.mixer.no_recipe_for", new FluidStack(menu.outputFluid(), 1).getDisplayName().getString()));
            } else {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.mixer.recipe", menu.recipeIndex() + 1, menu.recipeCount()),
                    Component.translatable(menu.recipeCount() > 1 ? "gui.hbm1201machine.click_cycle" : "gui.hbm1201machine.mixer.single_recipe"));
            }
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null) return Component.translatable("gui.hbm1201machine.empty");
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2 + 20, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
