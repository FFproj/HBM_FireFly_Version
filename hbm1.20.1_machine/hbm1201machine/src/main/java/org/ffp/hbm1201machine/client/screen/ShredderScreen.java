package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.ShredderBehavior;
import org.ffp.hbm1201machine.common.menu.ShredderMenu;

/** Shredder, old {@code gui_shredder.png} panel (176x233). Energy/progress/blade gauges. */
public class ShredderScreen extends BaseScreen<ShredderMenu> {

    private static final String[] GEAR_NAMES = {
        "gui.hbm1201machine.shredder.gear.missing",
        "gui.hbm1201machine.shredder.gear.good",
        "gui.hbm1201machine.shredder.gear.worn",
        "gui.hbm1201machine.shredder.gear.broken"};

    public ShredderScreen(ShredderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 233;
        this.background = MachineGuiTextures.SHREDDER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long power = menu.power();
        if (power > 0) {
            int fill = (int) Math.min(88L, power * 88L / ShredderBehavior.CAPACITY);
            // Old GUIMachineShredder: 16x88 fill anchored at (8, 18), source (176, 72..160).
            blit(graphics, background, leftPos + 8, topPos + 106 - fill,
                176, 160 - fill, 16, fill);
        }
        int progress = Math.min(34, menu.progress() * 34 / ShredderBehavior.PROCESS_TIME);
        blit(graphics, background, leftPos + 63, topPos + 89, 176, 54, progress + 1, 18);

        drawGear(graphics, menu.gearLeft(), 43, 71, 176);
        drawGear(graphics, menu.gearRight(), 79, 71, 194);

        if (menu.bladesBroken()) {
            drawInfoIcon(graphics, WARN_RED_LARGE, leftPos - 16, topPos + 36);
        }
    }

    private void drawGear(GuiGraphics graphics, int gear, int x, int y, int u) {
        if (gear <= 0) return;
        int v = switch (gear) {
            case 1 -> 0;
            case 2 -> 18;
            default -> 36;
        };
        blit(graphics, background, leftPos + x, topPos + y, u, v, 18, 18);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(8, 18, 16, 88, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.power() + " / " + ShredderBehavior.CAPACITY + " FE"));
        }
        if (isHovering(43, 71, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                "gui.hbm1201machine.shredder.left_blade",
                Component.translatable(GEAR_NAMES[Math.max(0, Math.min(3, menu.gearLeft()))])));
        }
        if (isHovering(79, 71, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                "gui.hbm1201machine.shredder.right_blade",
                Component.translatable(GEAR_NAMES[Math.max(0, Math.min(3, menu.gearRight()))])));
        }
        if (menu.bladesBroken() && isHovering(-16, 36, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.shredder.error"));
        }
        if (isHovering(63, 89, 35, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                "gui.hbm1201machine.shredder.progress", menu.progress(),
                ShredderBehavior.PROCESS_TIME));
        }
    }
}
