package org.ffp.hbm1201machine.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MoltenMaterials;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.RotaryFurnaceBehavior;
import org.ffp.hbm1201machine.common.menu.RotaryFurnaceMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Rotary furnace, old {@code gui_rotary_furnace.png} (176x186). Layout from
 * {@code GUIMachineRotaryFurnace}:
 *
 * <ul>
 *   <li>input fluid: horizontal 52x16 gauge at (8,36);</li>
 *   <li>molten output: vertical 16x52 gauge at (98,18), tinted by the material colour;</li>
 *   <li>steam (134,18) and spent steam (152,18): vertical 16x52 gauges;</li>
 *   <li>progress: 33x10 bar at (63,30), sheet (176,0);</li>
 *   <li>burn time: 14 px tall bar at (26,55..69), sheet (176, 10..24).</li>
 * </ul>
 */
public class RotaryFurnaceScreen extends BaseScreen<RotaryFurnaceMenu> {

    private static final int FLUID_X = 8;
    private static final int FLUID_Y = 36;
    private static final int FLUID_W = 52;
    private static final int FLUID_H = 16;

    private static final int OUT_X = 98;
    private static final int OUT_Y = 18;
    private static final int OUT_W = 16;
    private static final int OUT_H = 52;

    private static final int STEAM_X = 134;
    private static final int SPENT_X = 152;
    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    public RotaryFurnaceScreen(RotaryFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = MachineGuiTextures.ROTARY_FURNACE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawHorizontalFluid(graphics, leftPos + FLUID_X, topPos + FLUID_Y, FLUID_W, FLUID_H,
            menu.fluid(), menu.fluidAmount(), RotaryFurnaceBehavior.FLUID_CAPACITY);

        drawMolten(graphics, leftPos + OUT_X, topPos + OUT_Y);

        drawFluidGauge(graphics, leftPos + STEAM_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.steamFluid(), menu.steamAmount(), RotaryFurnaceBehavior.STEAM_CAPACITY);
        drawFluidGauge(graphics, leftPos + SPENT_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.spentFluid(), menu.spentAmount(), RotaryFurnaceBehavior.SPENT_CAPACITY);

        int progress = Math.round(menu.progress() * 33.0F / 1000.0F);
        if (progress > 0) {
            graphics.blit(background, leftPos + 63, topPos + 30, progress, 10,
                176, 0, progress, 10, 256, 256);
        }
        int maxBurn = menu.maxBurnTime();
        if (maxBurn > 0) {
            int burn = Math.min(14, menu.burnTime() * 14 / maxBurn);
            if (burn > 0) {
                graphics.blit(background, leftPos + 26, topPos + 55 + 14 - burn, 14, burn,
                    176, 24 - burn, 14, burn, 256, 256);
            }
        }
    }

    private void drawMolten(GuiGraphics graphics, int x, int y) {
        int amount = menu.outputAmount();
        if (amount <= 0) return;
        int fill = Math.min(OUT_H, amount * OUT_H / RotaryFurnaceBehavior.MAX_OUTPUT);
        if (fill <= 0) return;
        ResourceLocation id = MoltenMaterials.idAt(menu.outputMaterialIndex());
        int color = MoltenMaterials.colorOf(id);
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(r, g, b, 1.0F);
        graphics.blit(background, x, y + OUT_H - fill, 176, 76 - fill, OUT_W, fill, 256, 256);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.3F);
        graphics.blit(background, x, y + OUT_H - fill, 176, 76 - fill, OUT_W, fill, 256, 256);
        graphics.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /** Horizontal variant of {@link #drawFluidGauge}: fills left-to-right with the fluid icon. */
    private void drawHorizontalFluid(GuiGraphics graphics, int x, int y, int width, int height,
                                     @Nullable Fluid fluid, long amount, long capacity) {
        if (fluid == null || amount <= 0 || capacity <= 0) return;
        int fill = (int) Math.min(width, Math.round((double) amount * width / capacity));
        if (fill <= 0) return;
        ResourceLocation icon = fluidIcon(fluid);
        if (icon == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int tileX = x; tileX < x + fill; ) {
            int tileWidth = Math.min(16, x + fill - tileX);
            for (int tileY = y; tileY < y + height; ) {
                int tileHeight = Math.min(16, y + height - tileY);
                graphics.blit(icon, tileX, tileY, tileWidth, tileHeight,
                    0, 0, tileWidth, tileHeight, 16, 16);
                tileY += tileHeight;
            }
            tileX += tileWidth;
        }
        graphics.flush();
        RenderSystem.disableBlend();
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(FLUID_X, FLUID_Y, FLUID_W, FLUID_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.fluid(), menu.fluidAmount(),
                RotaryFurnaceBehavior.FLUID_CAPACITY));
        }
        if (isHovering(OUT_X, OUT_Y, OUT_W, OUT_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, moltenLine());
        }
        if (isHovering(STEAM_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.steamFluid(), menu.steamAmount(),
                RotaryFurnaceBehavior.STEAM_CAPACITY));
        }
        if (isHovering(SPENT_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.spentFluid(), menu.spentAmount(),
                RotaryFurnaceBehavior.SPENT_CAPACITY));
        }
        if (isHovering(26, 55, 14, 15, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.rotary_furnace.fuel", menu.burnTime(), menu.maxBurnTime()));
        }
    }

    private Component moltenLine() {
        int index = menu.outputMaterialIndex();
        if (index < 0 || menu.outputAmount() <= 0) return Component.translatable("gui.hbm1201machine.empty");
        ResourceLocation id = MoltenMaterials.idAt(index);
        String name = id == null ? "?" : id.getPath().replace('_', ' ');
        int ingots = menu.outputAmount() / MaterialShape.INGOT.quanta();
        int maxIngots = RotaryFurnaceBehavior.MAX_OUTPUT / MaterialShape.INGOT.quanta();
        return Component.literal("§f" + name + ": §7").append(
            Component.translatable("gui.hbm1201machine.rotary_furnace.ingots",
                ingots, maxIngots));
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        return Component.literal(new net.minecraftforge.fluids.FluidStack(fluid, 1)
            .getDisplayName().getString() + ": " + UnitFormat.mb(amount) + " / "
            + UnitFormat.mb(capacity));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 61 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
