package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.FluidPortMenu;

/**
 * Generic per-port editor (分析/213, generalised in 分析/215 S1). Click a port's button to cycle
 * OFF → BOTH → INPUT → OUTPUT; the row shows the role and, when the port serves a single fluid,
 * that fluid's name. The change re-registers only that port into the selected fluid graph.
 */
public class FluidPortScreen extends BaseScreen<FluidPortMenu> {

    private static final int LABEL_X = 8;
    private static final int BUTTON_X = 48;
    private static final int BUTTON_W = 104;
    private static final int BUTTON_H = 12;
    private static final int FACE_X = 156;
    private static final int FACE_W = 32;

    public FluidPortScreen(FluidPortMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 200;
        this.imageHeight = FluidPortMenu.playerInvY(menu.portCount()) + 58 + 14;
        this.background = null;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int i = 0; i < menu.portCount(); i++) {
            int y = FluidPortMenu.TOP + i * FluidPortMenu.ROW_H;
            FluidPortRole role = menu.role(i);
            // Same colour language as the in-world port overlay: in = blue, out = yellow.
            int colour = switch (role) {
                case INPUT -> 0xFF2F4F8F;
                case OUTPUT -> 0xFF9A7A10;
                case BOTH -> 0xFF5A4A20;
                case UNSPECIFIED -> 0xFF3A3A3A;
            };
            graphics.fill(leftPos + BUTTON_X, topPos + y, leftPos + BUTTON_X + BUTTON_W,
                topPos + y + BUTTON_H, colour);
            graphics.renderOutline(leftPos + BUTTON_X, topPos + y, BUTTON_W, BUTTON_H, 0xFF000000);
            String label = rowLabel(i);
            graphics.drawString(font, label,
                leftPos + BUTTON_X + (BUTTON_W - font.width(label)) / 2, topPos + y + 2,
                0xE8E8E8, false);
            // Face panel: six faces × item/fluid/energy for this exact port cell (N2).
            graphics.fill(leftPos + FACE_X, topPos + y, leftPos + FACE_X + FACE_W,
                topPos + y + BUTTON_H, 0xFF3A3A3A);
            graphics.renderOutline(leftPos + FACE_X, topPos + y, FACE_W, BUTTON_H, 0xFF000000);
            graphics.drawString(font, "FACE",
                leftPos + FACE_X + (FACE_W - font.width("FACE")) / 2, topPos + y + 2,
                0xE8E8E8, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0xE0E0E0, false);
        for (int i = 0; i < menu.portCount(); i++) {
            int y = FluidPortMenu.TOP + i * FluidPortMenu.ROW_H + 2;
            var offset = menu.portOffset(i);
            graphics.drawString(font, offset.getX() + "," + offset.getY() + "," + offset.getZ(),
                LABEL_X, y, 0xA8A8A8, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = 0; i < menu.portCount(); i++) {
                int y = FluidPortMenu.TOP + i * FluidPortMenu.ROW_H;
                if (isHovering(BUTTON_X, y, BUTTON_W, BUTTON_H, mouseX, mouseY)) {
                    playButtonClick();
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                    }
                    return true;
                }
                if (isHovering(FACE_X, y, FACE_W, BUTTON_H, mouseX, mouseY)) {
                    playButtonClick();
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                            FluidPortMenu.FACE_BASE + i);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < menu.portCount(); i++) {
            int y = FluidPortMenu.TOP + i * FluidPortMenu.ROW_H;
            if (isHovering(BUTTON_X, y, BUTTON_W, BUTTON_H, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.fluid_port.port", menu.portOffset(i).toShortString()),
                    Component.literal(rowLabel(i)),
                    Component.translatable("gui.hbm1201machine.fluid_port.cycle_hint"));
                return;
            }
            if (isHovering(FACE_X, y, FACE_W, BUTTON_H, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.fluid_port.face_io", menu.portOffset(i).toShortString()),
                    Component.translatable("gui.hbm1201machine.six_faces"));
                return;
            }
        }
    }

    private String rowLabel(int index) {
        String role = roleLabel(menu.role(index));
        Fluid fluid = menu.fluid(index);
        if (fluid == null) return role;
        return role + " (" + fluidName(fluid) + ")";
    }

    private static String fluidName(Fluid fluid) {
        return new FluidStack(fluid, 1).getDisplayName().getString();
    }

    private static String roleLabel(FluidPortRole role) {
        return switch (role) {
            case INPUT -> "INPUT";
            case OUTPUT -> "OUTPUT";
            case BOTH -> "BOTH";
            case UNSPECIFIED -> "OFF";
        };
    }
}
