package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.machine.behavior.BlastFurnaceBehavior;
import org.ffp.hbm1201machine.common.menu.BlastFurnaceMenu;

/**
 * NT blast furnace, old {@code GUIBlastFurnace} ({@code processing/gui_blast_furnace.png},
 * 176x222): vertical progress/fuel column at (62,18..106), flame icon at (81,64), the two small
 * round gauges at (34,80) / (34,26), and the old slot layout.
 */
public class BlastFurnaceScreen extends BaseScreen<BlastFurnaceMenu> {

    private static final int COLUMN_X = 62;
    private static final int COLUMN_BOTTOM = 106;
    private static final int FUEL_HEIGHT = 26;
    private static final int GAUGE_X = 34;
    private static final int FLUE_GAUGE_Y = 26;
    private static final int AIRBLAST_GAUGE_Y = 80;

    public BlastFurnaceScreen(BlastFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.background = MachineGuiTextures.BLAST_FURNACE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int fuel = (int) Math.round((double) menu.fuel() * FUEL_HEIGHT
            / BlastFurnaceBehavior.MAX_FUEL);
        double progress = (double) menu.progress() / BlastFurnaceBehavior.PROCESS_TIME;
        int prog = (int) Math.round(progress * (88D - fuel));

        if (prog > 0) {
            blit(graphics, background, leftPos + COLUMN_X,
                topPos + COLUMN_BOTTOM - prog - fuel,
                176, 102 - prog - fuel, 56, prog);
        }
        if (fuel > 0) {
            blit(graphics, background, leftPos + COLUMN_X, topPos + COLUMN_BOTTOM - fuel,
                176, 128 - fuel, 56, fuel);
        }
        if (menu.isProcessing()) {
            blit(graphics, background, leftPos + 81, topPos + 64, 176, 0, 14, 14);
        }

        drawSmoothGauge(graphics, GAUGE_X, AIRBLAST_GAUGE_Y,
            (double) menu.airblast() / BlastFurnaceBehavior.TANK_CAPACITY);
        drawSmoothGauge(graphics, GAUGE_X, FLUE_GAUGE_Y,
            (double) menu.flue() / BlastFurnaceBehavior.TANK_CAPACITY);
    }

    /** Old {@code GUIElements.drawSmoothGauge(x, y, z, progress, 5, 2, 1, 0x800000)}. */
    private void drawSmoothGauge(GuiGraphics graphics, int x, int y, double progress) {
        double clamped = Math.max(0.0D, Math.min(1.0D, progress));
        float angle = (float) (-clamped * 270.0D - 45.0D);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(leftPos + x, topPos + y, 0.0D);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        graphics.fill(-1, -5, 1, 1, 0xFF800000);
        pose.popPose();
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(79, 62, 18, 18, mouseX, mouseY)) {
            int boost = menu.airblast() * 8 / BlastFurnaceBehavior.TANK_CAPACITY;
            int speed = Math.max(1, Math.min(5, 1 + boost)) * 100;
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.blast_furnace.speed", speed));
        }
        if (isHovering(25, 71, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.blast_furnace.airblast",
                menu.airblast(), BlastFurnaceBehavior.TANK_CAPACITY));
        }
        if (isHovering(25, 17, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.blast_furnace.flue_gas",
                menu.flue(), BlastFurnaceBehavior.TANK_CAPACITY));
        }
        if (isHovering(COLUMN_X, 18, 56, 88, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.blast_furnace.progress_fuel",
                menu.progress(), BlastFurnaceBehavior.PROCESS_TIME,
                menu.fuel(), BlastFurnaceBehavior.MAX_FUEL));
        }
    }
}
