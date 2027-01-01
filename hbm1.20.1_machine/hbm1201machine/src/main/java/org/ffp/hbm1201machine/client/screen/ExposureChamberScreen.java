package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.ExposureChamberMenu;

/** Old {@code GUIMachineExposureChamber} (176x186): progress, particle cache and energy bars. */
public class ExposureChamberScreen extends BaseScreen<ExposureChamberMenu> {

    private static final int PROGRESS_X = 36;
    private static final int PROGRESS_Y = 39;
    private static final int PROGRESS_W = 42;
    private static final int PARTICLE_X = 26;
    private static final int PARTICLE_BOTTOM = 52;
    private static final int PARTICLE_MAX_H = 16;
    private static final int ENERGY_X = 152;
    private static final int ENERGY_BOTTOM = 52;
    private static final int ENERGY_H = 34;

    public ExposureChamberScreen(ExposureChamberMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = MachineGuiTextures.EXPOSURE_CHAMBER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int progress = Math.min(PROGRESS_W, menu.progress() * PROGRESS_W / menu.processTime());
        if (progress > 0) {
            blit(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
                192, 0, progress, 10);
        }
        int particles = Math.min(PARTICLE_MAX_H,
            menu.particles() * PARTICLE_MAX_H / Math.max(1, menu.maxParticles()));
        if (particles > 0) {
            blit(graphics, background, leftPos + PARTICLE_X, topPos + PARTICLE_BOTTOM - particles,
                192, PARTICLE_MAX_H - particles, 9, particles);
        }
        long max = Math.max(1L, menu.capacity());
        int energy = (int) Math.min(ENERGY_H, menu.power() * ENERGY_H / max);
        if (energy > 0) {
            blit(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_BOTTOM - energy,
                176, ENERGY_H - energy, 16, energy);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(PARTICLE_X, PARTICLE_BOTTOM - PARTICLE_MAX_H, 9, PARTICLE_MAX_H,
            mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(menu.particles() + " / " + menu.maxParticles()));
        }
        if (isHovering(ENERGY_X, ENERGY_BOTTOM - ENERGY_H, 16, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.power()) + " / "
                    + UnitFormat.fe(menu.capacity())));
        }
        if (isHovering(PROGRESS_X, PROGRESS_Y, PROGRESS_W, 10, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(menu.progress() + " / " + menu.processTime()));
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
