package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.TurbofanBehavior;
import org.ffp.hbm1201machine.common.menu.TurbofanMenu;
import org.jetbrains.annotations.Nullable;

/** Turbofan, old {@code generators/gui_turbofan.png} 176x203. */
public class TurbofanScreen extends BaseScreen<TurbofanMenu> {

    private static final int TANK_X = 35;
    private static final int TANK_Y = 17;
    private static final int TANK_W = 34;
    private static final int TANK_H = 52;

    private static final int ENERGY_X = 143;
    private static final int ENERGY_Y = 17;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 52;

    public TurbofanScreen(TurbofanMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 203;
        this.background = MachineGuiTextures.TURBOFAN;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.tankFluid(), menu.tankAmount(), TurbofanBehavior.TANK_CAPACITY);
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 192, 0, 16, 52, menu.energy(), TurbofanBehavior.MAX_POWER);
        int afterburner = menu.afterburner();
        if (afterburner > 0) {
            int icon = Math.min(afterburner, 6) - 1;
            graphics.blit(background, leftPos + 98, topPos + 44, 176, icon * 16, 16, 16);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (menu.afterburner() > 0 && isHovering(98, 44, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.turbofan.afterburner", roman(menu.afterburner())),
                Component.translatable("gui.hbm1201machine.turbofan.fuel", 1 + menu.afterburner()),
                Component.translatable("gui.hbm1201machine.turbofan.output", UnitFormat.fe(menu.output())));
        }
        tankEnergyTooltips(graphics, mouseX, mouseY);
    }

    private static String roman(int value) {
        return switch (value) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            default -> Integer.toString(value);
        };
    }

    private void tankEnergyTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.tankFluid(), menu.tankAmount()));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(TurbofanBehavior.MAX_POWER) + " FE"));
        }
    }

    private Component tankLine(@Nullable Fluid fluid, int amount) {
        if (fluid == null) return Component.translatable("gui.hbm1201machine.empty");
        return Component.literal(new net.minecraftforge.fluids.FluidStack(fluid, 1)
            .getDisplayName().getString() + " " + UnitFormat.mb(amount) + " / "
            + UnitFormat.mb(TurbofanBehavior.TANK_CAPACITY));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 43 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
