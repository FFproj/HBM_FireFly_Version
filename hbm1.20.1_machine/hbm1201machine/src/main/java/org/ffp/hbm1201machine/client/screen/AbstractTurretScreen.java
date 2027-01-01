package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.turret.AbstractTurretMenu;

import java.util.List;

/**
 * Shared turret panel using the old {@code GUITurretBase} constants: 176x222 sheet, a right-hand
 * vertical FE gauge at 152/45/16x52 and the four 10x10 target toggles at {8,22,36,50}x30. The
 * enabled state is drawn as a translucent tint so the old icon artwork stays visible underneath.
 */
public abstract class AbstractTurretScreen<T extends AbstractTurretMenu> extends BaseScreen<T> {

    private static final int POWER_X = 152;
    private static final int POWER_Y = 45;
    private static final int POWER_W = 16;
    private static final int POWER_H = 52;
    private static final int TOGGLE_Y = 30;
    private static final int TOGGLE = 10;
    private static final int[] TOGGLE_X = {8, 22, 36, 50};
    private static final int[] COLORS = {
        0xFFFF5555, 0xFF55CC55, 0xFFFFAA33, 0xFF5599FF
    };
    /** Old 18x18 mode button at 151/16 (meta 5): only for turrets with modes. */
    private static final int MODE_X = 151;
    private static final int MODE_Y = 16;
    private static final int MODE_SIZE = 18;

    protected AbstractTurretScreen(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.background = texture();
    }

    /** Per-turret panel sheet (old {@code gui_turret_*.png}). */
    protected abstract ResourceLocation texture();

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int energy = this.menu.energy();
        int capacity = this.menu.capacity();
        int flags = this.menu.flags();

        int x = this.leftPos + POWER_X;
        int y = this.topPos + POWER_Y;
        int fill = Math.min(POWER_H, POWER_H * energy / Math.max(1, capacity));
        if (fill > 0) {
            graphics.fill(x, y + POWER_H - fill, x + POWER_W, y + POWER_H, 0xFF33AAFF);
        }

        for (int i = 0; i < 4; i++) {
            int bx = this.leftPos + TOGGLE_X[i];
            int by = this.topPos + TOGGLE_Y;
            if ((flags & (1 << i)) != 0) {
                graphics.fill(bx, by, bx + TOGGLE, by + TOGGLE,
                    (COLORS[i] & 0x00FFFFFF) | 0x66000000);
            }
        }
        if (this.menu.modeCount() > 1) {
            int row = this.menu.modeOverlayRow();
            if (row >= 0) {
                blit(graphics, texture(), this.leftPos + MODE_X, this.topPos + MODE_Y,
                    210, row, MODE_SIZE, MODE_SIZE);
            }
        }

        List<Component> status = this.menu.extraStatus();
        if (!status.isEmpty()) {
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(this.leftPos + 8, this.topPos + 44, 0.0F);
            pose.scale(0.75F, 0.75F, 1.0F);
            int lineY = 0;
            for (Component line : status) {
                graphics.drawString(this.font, line, 0, lineY, 0x404040, false);
                lineY += 10;
            }
            pose.popPose();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < 4; i++) {
            int bx = this.leftPos + TOGGLE_X[i];
            int by = this.topPos + TOGGLE_Y;
            if (mouseX >= bx && mouseX < bx + TOGGLE && mouseY >= by && mouseY < by + TOGGLE) {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(
                        this.menu.containerId, i);
                    playButtonClick();
                }
                return true;
            }
        }
        if (this.menu.modeCount() > 1) {
            int bx = this.leftPos + MODE_X;
            int by = this.topPos + MODE_Y;
            if (mouseX >= bx && mouseX < bx + MODE_SIZE
                && mouseY >= by && mouseY < by + MODE_SIZE) {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(
                        this.menu.containerId, 4);
                    playButtonClick();
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltips(graphics, mouseX, mouseY);
        for (int i = 0; i < 4; i++) {
            int bx = this.leftPos + TOGGLE_X[i];
            int by = this.topPos + TOGGLE_Y;
            if (mouseX >= bx && mouseX < bx + TOGGLE && mouseY >= by && mouseY < by + TOGGLE) {
                tooltip(graphics, mouseX, mouseY, Component.translatable(
                    "tooltip.hbm1201machine.turret.target." + i));
            }
        }
        if (this.menu.modeCount() > 1) {
            int bx = this.leftPos + MODE_X;
            int by = this.topPos + MODE_Y;
            if (mouseX >= bx && mouseX < bx + MODE_SIZE
                && mouseY >= by && mouseY < by + MODE_SIZE) {
                tooltip(graphics, mouseX, mouseY, Component.translatable(
                    this.menu.modeKey()));
            }
        }
        int x = this.leftPos + POWER_X;
        int y = this.topPos + POWER_Y;
        if (mouseX >= x && mouseX < x + POWER_W && mouseY >= y && mouseY < y + POWER_H) {
            tooltip(graphics, mouseX, mouseY, Component.literal(this.menu.energy() + " / "
                + this.menu.capacity() + " FE"));
        }
    }
}
