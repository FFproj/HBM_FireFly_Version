package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.CrystallizerBehavior;
import org.ffp.hbm1201machine.common.menu.CrystallizerMenu;
import org.jetbrains.annotations.Nullable;

/** Crystallizer, old {@code gui_crystallizer_alt.png} (176x204). */
public class CrystallizerScreen extends BaseScreen<CrystallizerMenu> {

    private static final int TANK_X = 35;
    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int INFO_X = 117;
    private static final int INFO_Y = 22;

    public CrystallizerScreen(CrystallizerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.CRYSTALLIZER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.tankFluid(), menu.tankAmount(), CrystallizerBehavior.TANK_CAPACITY);
        // Old GUICrystallizer: energy fill 52 px ending at y=70 (u=176, v=12..64) and a 28x12 progress bar.
        drawSheetGauge(graphics, background, leftPos + 152, topPos + 18, 16, 52,
            176, 12, 16, 52, menu.energy(), menu.maxEnergy());
        int fill = menu.progress() * 28 / menu.duration();
        if (fill > 0) {
            graphics.blit(background, leftPos + 80, topPos + 47, fill, 12,
                176, 0, fill, 12, 256, 256);
        }
        drawInfoIcon(graphics, STAR_BLUE_SMALL, leftPos + INFO_X, topPos + INFO_Y);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.tankFluid(), menu.tankAmount()));
        }
        if (isHovering(152, 18, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.energy", menu.energy(), menu.maxEnergy() + " FE"));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        return Component.literal(new net.minecraftforge.fluids.FluidStack(fluid, 1)
            .getDisplayName().getString() + ": " + UnitFormat.mb(amount)
            + " / " + UnitFormat.mb(CrystallizerBehavior.TANK_CAPACITY));
    }
}
