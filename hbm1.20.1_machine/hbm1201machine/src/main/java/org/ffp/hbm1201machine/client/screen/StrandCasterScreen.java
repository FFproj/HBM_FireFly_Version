package org.ffp.hbm1201machine.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.StrandCasterBehavior;
import org.ffp.hbm1201machine.common.menu.StrandCasterMenu;

/** Strand caster, old {@code gui_strand_caster.png} panel (176x214). */
public class StrandCasterScreen extends BaseScreen<StrandCasterMenu> {

    // Old GUIMachineStrandCaster: molten gauge x=17, bottom y=93, 34x92 textured.
    private static final int MOLTEN_X = 17;
    private static final int MOLTEN_BOTTOM = 93;
    private static final int MOLTEN_W = 34;
    private static final int MOLTEN_H = 92;
    // Fluid tanks (old renderTank): water (82,38), steam (82,89), 16x24.
    private static final int WATER_X = 82;
    private static final int WATER_Y = 14;
    private static final int STEAM_Y = 65;
    private static final int TANK_W = 16;
    private static final int TANK_H = 24;

    public StrandCasterScreen(StrandCasterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 214;
        this.background = MachineGuiTextures.STRAND_CASTER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int capacity = Math.max(1, menu.capacity());
        int height = Math.min(MOLTEN_H, menu.amount() * MOLTEN_H / capacity);
        if (height > 0) {
            // Old GUI: gauge texture at (176, 89 - height) tinted by the molten colour + 30% glow.
            int color = menu.color();
            RenderSystem.setShaderColor(((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
            blit(graphics, background, leftPos + MOLTEN_X, topPos + MOLTEN_BOTTOM - height,
                176, 89 - height, MOLTEN_W, height);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.3F);
            blit(graphics, background, leftPos + MOLTEN_X, topPos + MOLTEN_BOTTOM - height,
                176, 89 - height, MOLTEN_W, height);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        // Old FluidTank.renderTank: tile the 16x16 fluid icon bottom-up.
        drawFluidGauge(graphics, leftPos + WATER_X, topPos + WATER_Y, TANK_W, TANK_H,
            Fluids.WATER, menu.water(), StrandCasterBehavior.WATER_CAPACITY);
        Fluid steam = FluidIds.byName("hbm1201resource:spentsteam");
        if (steam != null) {
            drawFluidGauge(graphics, leftPos + WATER_X, topPos + STEAM_Y, TANK_W, TANK_H,
                steam, menu.steam(), StrandCasterBehavior.STEAM_CAPACITY);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(MOLTEN_X, MOLTEN_BOTTOM - MOLTEN_H, MOLTEN_W, MOLTEN_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Molten: " + menu.amount() + " / " + menu.capacity() + " q"));
        }
        // Old GUIMachineStrandCaster tank-info rects: (82,14) and (82,65), 16x24.
        if (isHovering(82, 14, 16, 24, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Water: " + menu.water() + " / " + StrandCasterBehavior.WATER_CAPACITY + " mB"));
        }
        if (isHovering(82, 65, 16, 24, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Steam: " + menu.steam() + " / " + StrandCasterBehavior.STEAM_CAPACITY + " mB"));
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 4, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
