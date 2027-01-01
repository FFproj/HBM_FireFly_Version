package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.GasCentrifugeBehavior;
import org.ffp.hbm1201machine.common.menu.GasCentrifugeMenu;

/** Gas centrifuge, old {@code gui_centrifuge_gas.png} (204x204 panel). */
public class GasCentrifugeScreen extends BaseScreen<GasCentrifugeMenu> {

    // Old GUIMachineGasCent draws two 6-wide columns per tank at x=16/32 (input) and 138/154
    // (output), y=16, height 52. The real UF6/PUF6 tank maps to the left pair, the stage output
    // buffer to the right pair.
    private static final int IN_LEFT_X = 16;
    private static final int IN_RIGHT_X = 32;
    private static final int OUT_LEFT_X = 138;
    private static final int OUT_RIGHT_X = 154;
    private static final int TANK_Y = 16;
    private static final int TANK_W = 6;
    private static final int TANK_H = 52;
    private static final int INFO_X = 14;
    private static final int INFO_Y = 88;

    public GasCentrifugeScreen(GasCentrifugeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 206;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.GASCENT;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Left pair: internal stage input (old GUI's pseudo input tank). This is what actually
        // feeds processing, so the machine can keep running after the real tank is empty.
        drawFluidGauge(graphics, leftPos + IN_LEFT_X, topPos + TANK_Y, TANK_W, TANK_H,
            stageFluid(), menu.inputAmount(), GasCentrifugeBehavior.PSEUDO_CAPACITY);
        drawFluidGauge(graphics, leftPos + IN_RIGHT_X, topPos + TANK_Y, TANK_W, TANK_H,
            stageFluid(), menu.inputAmount(), GasCentrifugeBehavior.PSEUDO_CAPACITY);
        // Right pair: internal stage output (old GUI's pseudo output tank).
        drawFluidGauge(graphics, leftPos + OUT_LEFT_X, topPos + TANK_Y, TANK_W, TANK_H,
            stageFluid(), menu.outputAmount(), GasCentrifugeBehavior.PSEUDO_CAPACITY);
        drawFluidGauge(graphics, leftPos + OUT_RIGHT_X, topPos + TANK_Y, TANK_W, TANK_H,
            stageFluid(), menu.outputAmount(), GasCentrifugeBehavior.PSEUDO_CAPACITY);
        // Old GUIMachineGasCent: energy (182,17,16x52, u=206) and horizontal progress (70,35).
        drawSheetGauge(graphics, background, leftPos + 182, topPos + 17, 16, 52,
            206, 0, 16, 52, menu.energy(), menu.maxEnergy());
        int fill = menu.progress() * 36 / GasCentrifugeBehavior.PROCESS_TIME;
        if (fill > 0) {
            graphics.blit(background, leftPos + 70, topPos + 35, fill, 13,
                206, 52, fill, 13, 256, 256);
        }
        String stage = menu.stageName();
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.gas_centrifuge.stage",
                "NONE".equals(stage) ? "-" : stage),
            leftPos + INFO_X, topPos + INFO_Y, 0x404040, false);
        graphics.drawString(font,
            Component.translatable("gui.hbm1201machine.gas_centrifuge.uf6_tank",
                menu.tankAmount(), GasCentrifugeBehavior.REAL_CAPACITY),
            leftPos + INFO_X, topPos + INFO_Y + 10, 0x404040, false);
        graphics.drawString(font,
            Component.translatable("gui.hbm1201machine.gas_centrifuge.in_out",
                menu.inputAmount(), menu.outputAmount()),
            leftPos + INFO_X, topPos + INFO_Y + 20, 0x404040, false);
        // The old cascade only pushes to the block behind the machine, and the column model is
        // symmetric, so the GUI names that side and whether a partner is already there.
        String side = capitalize(menu.cascadeDirection().getName());
        Component cascade = Component.translatable("gui.hbm1201machine.gas_centrifuge.cascade_out",
                side).append(Component.translatable(menu.cascadePartnerPresent()
                    ? "gui.hbm1201machine.gas_centrifuge.cascade_present"
                    : "gui.hbm1201machine.gas_centrifuge.cascade_empty"));
        graphics.drawString(font, cascade,
            leftPos + INFO_X, topPos + INFO_Y + 30,
            menu.cascadePartnerPresent() ? 0x308030 : 0x806030, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(15, 15, 24, 55, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.gas_centrifuge.stage_input", stageLabel(), menu.inputAmount(), GasCentrifugeBehavior.PSEUDO_CAPACITY),
                tankLine(menu.tankFluid(), menu.tankAmount(), GasCentrifugeBehavior.REAL_CAPACITY));
        }
        if (isHovering(137, 15, 25, 55, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.gas_centrifuge.stage_output", stageLabel(), menu.outputAmount(), GasCentrifugeBehavior.PSEUDO_CAPACITY));
        }
        if (isHovering(182, 17, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.energy", menu.energy(), menu.maxEnergy() + " FE"));
        }
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) return "?";
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private String stageLabel() {
        String stage = menu.stageName();
        return "NONE".equals(stage) ? "-" : stage;
    }

    /** Pseudo stage fluids have no Forge fluid id; tint the output columns with the tank fluid. */
    private net.minecraft.world.level.material.Fluid stageFluid() {
        // Separate returns: a reference-typed ternary breaks the dev verifier (见 [[hbm-devmonitor-verifyerror]]).
        net.minecraft.world.level.material.Fluid fluid = menu.tankFluid();
        if (fluid != null) return fluid;
        return net.minecraft.world.level.material.Fluids.WATER;
    }

    private static Component tankLine(net.minecraft.world.level.material.Fluid fluid,
                                      int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        String name = new net.minecraftforge.fluids.FluidStack(fluid, 1)
            .getDisplayName().getString();
        return Component.literal(name + ": " + com.fireflytech.core.common.util.UnitFormat.mb(amount)
            + " / " + com.fireflytech.core.common.util.UnitFormat.mb(capacity));
    }
}
