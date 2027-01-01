package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import org.ffp.hbm1201machine.common.machine.behavior.CyclotronBehavior;
import org.ffp.hbm1201machine.common.menu.CyclotronMenu;

/** Old {@code GUIMachineCyclotron} (190x215): energy, progress and three fluid gauges. */
public class CyclotronScreen extends BaseScreen<CyclotronMenu> {

    private static final int ENERGY_X = 168;
    private static final int ENERGY_BOTTOM = 80;
    private static final int ENERGY_H = 63;
    private static final int PROGRESS_X = 48;
    private static final int PROGRESS_Y = 27;
    private static final int PROGRESS_W = 34;
    private static final int PROGRESS_H = 34;

    private final Fluid waterFluid = FluidIds.byNameOrWater("water");
    private final Fluid steamFluid = FluidIds.byName("hbm1201resource:spentsteam");
    private final Fluid amatFluid = FluidIds.byName("hbm1201resource:amat");

    public CyclotronScreen(CyclotronMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 190;
        this.imageHeight = 215;
        this.background = MachineGuiTextures.CYCLOTRON;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long max = Math.max(1L, menu.capacity());
        int energy = (int) Math.min(ENERGY_H, menu.power() * ENERGY_H / max);
        if (energy > 0) {
            blit(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_BOTTOM - energy,
                190, 62 - energy, 16, energy);
        }
        int progress = Math.min(PROGRESS_W, menu.progress() * PROGRESS_W / menu.duration());
        if (progress > 0) {
            blit(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
                206, 0, progress, PROGRESS_H);
        }
        drawFluidGauge(graphics, leftPos + 11, topPos + 81, 34, 7, waterFluid,
            menu.water(), CyclotronBehavior.WATER_CAPACITY);
        drawFluidGauge(graphics, leftPos + 11, topPos + 90, 34, 7, steamFluid,
            menu.steam(), CyclotronBehavior.STEAM_CAPACITY);
        drawFluidGauge(graphics, leftPos + 107, topPos + 81, 34, 16, amatFluid,
            menu.amat(), CyclotronBehavior.AMAT_CAPACITY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 15,
            imageHeight - 94, 0x404040, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X, ENERGY_BOTTOM - ENERGY_H, 16, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.power()) + " / "
                    + UnitFormat.fe(menu.capacity())));
        }
        if (isHovering(11, 81, 34, 7, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Water: " + UnitFormat.mb(menu.water()) + " / "
                    + UnitFormat.mb(CyclotronBehavior.WATER_CAPACITY)));
        }
        if (isHovering(11, 90, 34, 7, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Spent steam: " + UnitFormat.mb(menu.steam()) + " / "
                    + UnitFormat.mb(CyclotronBehavior.STEAM_CAPACITY)));
        }
        if (isHovering(107, 81, 34, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "AMAT: " + UnitFormat.mb(menu.amat()) + " / "
                    + UnitFormat.mb(CyclotronBehavior.AMAT_CAPACITY)));
        }
    }
}
