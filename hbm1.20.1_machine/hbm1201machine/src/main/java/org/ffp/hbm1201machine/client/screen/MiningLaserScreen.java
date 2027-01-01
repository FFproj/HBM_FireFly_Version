package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.MiningLaserBehavior;
import org.ffp.hbm1201machine.common.menu.MiningLaserMenu;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import org.jetbrains.annotations.Nullable;

/** Old {@code gui_laser_miner.png} (176x222): energy bar, oil tank, on button, break progress. */
public class MiningLaserScreen extends BaseScreen<MiningLaserMenu> {

    private static final int POWER_X = 8;
    private static final int POWER_Y = 18;
    private static final int POWER_W = 16;
    private static final int POWER_H = 88;

    private static final int TANK_X = 35;
    private static final int TANK_Y = 72;
    private static final int TANK_W = 7;
    private static final int TANK_H = 52;

    private static final int ON_X = 61;
    private static final int ON_Y = 17;
    private static final int ON_W = 18;
    private static final int ON_H = 18;

    private static final int PROGRESS_X = 66;
    private static final int PROGRESS_Y = 36;
    private static final int PROGRESS_W = 8;
    private static final int PROGRESS_H = 34;

    public MiningLaserScreen(MiningLaserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.background = MachineGuiTextures.LASER_MINER;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component title = Component.translatable("block.hbm1201machine.machine_mining_laser");
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 4, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 96 + 2, 0x404040, false);
        String range = Integer.toString(menu.range());
        graphics.drawString(font, range, 43 - font.width(range) / 2, 26, 0xFFFFFF, false);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int power = (int) Math.min(POWER_H,
            menu.power() * POWER_H / Math.max(1L, MiningLaserBehavior.MAX_POWER));
        if (power > 0) {
            blit(graphics, background, leftPos + POWER_X, topPos + POWER_Y + POWER_H - power,
                176, POWER_H - power, POWER_W, power);
        }

        if (menu.isOn()) {
            blit(graphics, background, leftPos + ON_X, topPos + ON_Y, 200, 0, ON_W, ON_H);
        }

        int progress = menu.progressScaled(PROGRESS_H);
        if (progress > 0) {
            blit(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
                192, 0, PROGRESS_W, progress);
        }

        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            oil(), menu.amount(), menu.capacity());
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(POWER_X, POWER_Y, POWER_W, POWER_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.power() + " / " + MiningLaserBehavior.MAX_POWER + " FE"));
        }
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(oil(), menu.amount(), menu.capacity()));
        }
        if (isHovering(ON_X, ON_Y, ON_W, ON_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.isOn() ? "gui.hbm1201machine.mining_laser.laser_on" : "gui.hbm1201machine.mining_laser.laser_off"),
                Component.translatable("gui.hbm1201machine.click_toggle"));
        }
        if (isHovering(PROGRESS_X, PROGRESS_Y, PROGRESS_W, PROGRESS_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.mining_laser.breaking_progress"));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(ON_X, ON_Y, ON_W, ON_H, mouseX, mouseY)) {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    MiningLaserBehavior.BUTTON_TOGGLE);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Nullable
    private static Fluid oil() {
        return ResourceFluids.byId("oil");
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null) return Component.translatable("gui.hbm1201machine.empty");
        return Component.literal(new net.minecraftforge.fluids.FluidStack(fluid, 1)
            .getDisplayName().getString() + " " + UnitFormat.mb(amount) + " / "
            + UnitFormat.mb(capacity));
    }
}
