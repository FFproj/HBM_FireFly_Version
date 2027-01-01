package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.menu.CompressorMenu;

/** Old compressor panel (176x204): input/output tank gauges, energy, progress, pressure selector. */
public class CompressorScreen extends BaseScreen<CompressorMenu> {

    private static final int IN_X = 17;
    private static final int IN_Y = 18;
    private static final int OUT_X = 107;
    private static final int OUT_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int ENERGY_X = 152;
    private static final int ENERGY_Y = 18;

    public CompressorScreen(CompressorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.COMPRESSOR;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + IN_X, topPos + IN_Y, TANK_W, TANK_H,
            menu.inputFluid(), menu.inputAmount(), menu.capacity());
        drawFluidGauge(graphics, leftPos + OUT_X, topPos + OUT_Y, TANK_W, TANK_H,
            menu.outputFluid(), menu.outputAmount(), menu.capacity());

        long max = 100_000L;
        int energy = (int) Math.min(TANK_H, menu.energy() * TANK_H / max);
        if (energy > 0) {
            blit(graphics, background, leftPos + ENERGY_X, topPos + 70 - energy,
                176, 52 - energy, TANK_W, energy);
        }

        int progress = menu.progress() * 55 / menu.processTime();
        if (progress > 0) {
            blit(graphics, background, leftPos + 42, topPos + 26, 192, 0, progress, 17);
        }
        if (menu.progress() > 0) {
            blit(graphics, background, leftPos + 156, topPos + 4, 176, 52, 9, 12);
        }
        blit(graphics, background, leftPos + 43 + menu.compression() * 11, topPos + 46,
            193, 18, 8, 124);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = 0; i < 5; i++) {
                if (isHovering(43 + i * 11, 46, 8, 14, mouseX, mouseY)) {
                    playButtonClick();
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                            CompressorMenu.BUTTON_COMPRESSION_0 + i);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(IN_X, IN_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.inputFluid(), menu.inputAmount(), menu.inputPressure()));
        }
        if (isHovering(OUT_X, OUT_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.outputFluid(), menu.outputAmount(), menu.outputPressure()));
        }
        if (isHovering(ENERGY_X, 18, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / " + UnitFormat.fe(100_000L)));
        }
        for (int i = 0; i < 5; i++) {
            if (isHovering(43 + i * 11, 46, 8, 14, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY, Component.literal(i + " PU -> " + (i + 1) + " PU"));
            }
        }
    }

    private static Component tankLine(net.minecraft.world.level.material.Fluid fluid, int amount, int pressure) {
        if (fluid == null) return Component.translatable("gui.hbm1201machine.empty");
        String name = new net.minecraftforge.fluids.FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + amount + " / " + 16_000 + " mB, " + pressure + " PU");
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0xC7C1A3, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
