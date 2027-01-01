package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.AssemblyFactoryBehavior;
import org.ffp.hbm1201machine.common.menu.AssemblyFactoryMenu;
import org.jetbrains.annotations.Nullable;

/** Assembly factory, old {@code gui_assembly_factory.png} panel (256x240). */
public class AssemblyFactoryScreen extends BaseScreen<AssemblyFactoryMenu> {

    private static final int ENERGY_X = 234;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_H = 92;

    public AssemblyFactoryScreen(AssemblyFactoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 240;
        this.background = MachineGuiTextures.ASSEMBLY_FACTORY;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long power = menu.power();
        if (power > 0) {
            int fill = (int) Math.min(ENERGY_H, power * ENERGY_H / AssemblyFactoryBehavior.CAPACITY);
            if (fill > 0) {
                blit(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y + ENERGY_H - fill,
                    0, 232 - fill, 16, fill);
            }
        }

        for (int module = 0; module < AssemblyFactoryBehavior.MODULES; module++) {
            int col = module % 2;
            int row = module / 2;
            int x = 45 + col * 109;
            int y = 63 + row * 56;

            int progress = Math.min(37, menu.progress(module) * 37 / menu.processTime(module));
            if (progress > 0) {
                blit(graphics, background, leftPos + x, topPos + y, 0, 240, progress, 6);
            }
            int u = menu.progress(module) > 0 ? 4 : 0;
            if (menu.progress(module) > 0 || power > 0) {
                blit(graphics, background, leftPos + x, topPos + 55 + row * 56, u, 236, 4, 4);
                blit(graphics, background, leftPos + x + 8, topPos + 55 + row * 56, u, 236, 4, 4);
            }

            drawFluidGauge(graphics, leftPos + 105 + col * 109, topPos + 20 + row * 56,
                5, 32, menu.inputFluid(module), menu.inputAmount(module),
                AssemblyFactoryBehavior.TANK_CAPACITY);
            drawFluidGauge(graphics, leftPos + 105 + col * 109, topPos + 54 + row * 56,
                5, 16, menu.outputFluid(module), menu.outputAmount(module),
                AssemblyFactoryBehavior.TANK_CAPACITY);
        }

        drawFluidGauge(graphics, leftPos + 232, topPos + 149, 7, 52,
            net.minecraft.world.level.material.Fluids.WATER, menu.water(),
            AssemblyFactoryBehavior.COOLANT_CAPACITY);
        drawFluidGauge(graphics, leftPos + 241, topPos + 149, 7, 52,
            com.fireflytech.core.api.fluid.FluidIds.byName("hbm1201resource:spentsteam"),
            menu.lps(), AssemblyFactoryBehavior.COOLANT_CAPACITY);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X, ENERGY_Y, 16, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.fe(menu.power()) + " / " + UnitFormat.fe(AssemblyFactoryBehavior.CAPACITY) + " FE"));
        }
        for (int module = 0; module < AssemblyFactoryBehavior.MODULES; module++) {
            int col = module % 2;
            int row = module / 2;
            int tankX = 105 + col * 109;
            if (isHovering(tankX, 20 + row * 56, 5, 32, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY, tankLine(
                    menu.inputFluid(module), menu.inputAmount(module),
                    AssemblyFactoryBehavior.TANK_CAPACITY));
            }
            if (isHovering(tankX, 54 + row * 56, 5, 16, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY, tankLine(
                    menu.outputFluid(module), menu.outputAmount(module),
                    AssemblyFactoryBehavior.TANK_CAPACITY));
            }
            if (isHovering(45 + col * 109, 63 + row * 56, 37, 6, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY, Component.literal(
                    "Module " + (module + 1) + ": " + menu.progress(module) + " / "
                        + menu.processTime(module) + " ticks"));
            }
        }
        if (isHovering(232, 149, 7, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Water: " + UnitFormat.mb(menu.water()) + " / "
                    + UnitFormat.mb(AssemblyFactoryBehavior.COOLANT_CAPACITY)));
        }
        if (isHovering(241, 149, 7, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Spent steam: " + UnitFormat.mb(menu.lps()) + " / "
                    + UnitFormat.mb(AssemblyFactoryBehavior.COOLANT_CAPACITY)));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 113 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 33,
            imageHeight - 94, 0x404040, false);
    }
}
