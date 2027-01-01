package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.api.machine.MachineCapability;
import com.fireflytech.core.api.machine.MachineIoMode;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.MachineFaceConfigMenu;

/**
 * Unified face I/O editor (分析/243 P3a / N2): six face rows × ITEM/FLUID/ENERGY columns, plus
 * "apply to all" and reset. Every click is a vanilla container-button click handled by
 * {@link MachineFaceConfigMenu#clickMenuButton}; the panel itself only mirrors the data slots.
 */
public class MachineFaceConfigScreen extends BaseScreen<MachineFaceConfigMenu> {

    private static final int LABEL_X = 10;
    private static final int HEADER_Y = 30;
    private static final int ROW_TOP = 40;
    private static final int ROW_H = 14;
    private static final int BUTTON_H = 12;
    private static final int COL_X = 64;
    private static final int COL_W = 42;
    private static final int COL_GAP = 4;

    private static final int ALL_Y = ROW_TOP + MachineFaceConfigMenu.SIDES.length * ROW_H + 2;
    private static final int ALL_X = 3;
    private static final int ALL_W = 50;
    private static final int ALL_GAP = 3;
    private static final int ALL_H = 12;
    private static final int RESET_Y = ALL_Y + ALL_H + 4;
    private static final int RESET_X = ALL_X;
    private static final int RESET_W = 50;

    public MachineFaceConfigScreen(MachineFaceConfigMenu menu, Inventory inventory,
                                   Component title) {
        super(menu, inventory, title);
        this.imageWidth = 216;
        this.imageHeight = RESET_Y + ALL_H + 8;
        this.background = null;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0xE0E0E0, false);
        Component cell = menu.isPortCell()
            ? Component.translatable("gui.hbm1201machine.face_config.port_cell",
                menu.cell().getX(), menu.cell().getY(), menu.cell().getZ())
            : Component.translatable("gui.hbm1201machine.face_config.machine_block");
        graphics.drawString(font, cell, LABEL_X, 18, 0xA8A8A8, false);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0);
        // Column headers.
        for (int c = 0; c < MachineFaceConfigMenu.CAPS; c++) {
            MachineCapability capability = MachineFaceConfigMenu.CAPABILITIES[c];
            String name = capability.name();
            int x = COL_X + c * (COL_W + COL_GAP);
            graphics.drawString(font, name, x + (COL_W - font.width(name)) / 2, HEADER_Y,
                0xD8D8D8, false);
        }
        // "Mixed" marker when the six fluid faces do not agree (barrel/tank global mode overlay).
        if (fluidMixed()) {
            int x = COL_X + 1 * (COL_W + COL_GAP);
            graphics.drawString(font, Component.translatable("gui.hbm1201machine.face_config.mixed").getString(),
                x + 1, HEADER_Y + 10, 0xD07A3A, false);
        }

        for (int f = 0; f < MachineFaceConfigMenu.SIDES.length; f++) {
            int y = ROW_TOP + f * ROW_H;
            String face = MachineFaceConfigMenu.SIDES[f].getSerializedName()
                .toUpperCase(java.util.Locale.ROOT);
            graphics.drawString(font, face, LABEL_X, y + 2, 0xC8C8C8, false);
            if (f == menu.focusFace()) {
                graphics.renderOutline(LABEL_X - 2, y - 1, resolveColumnEnd() - LABEL_X + 4,
                    ROW_H, 0xFFA0A0A0);
            }
            for (int c = 0; c < MachineFaceConfigMenu.CAPS; c++) {
                MachineCapability capability = MachineFaceConfigMenu.CAPABILITIES[c];
                int x = COL_X + c * (COL_W + COL_GAP);
                if (!menu.allowed(f, capability)) {
                    cell(graphics, x, y, COL_W, BUTTON_H, "—", 0xFF2A2A2A);
                } else {
                    MachineIoMode mode = menu.mode(f, capability);
                    cell(graphics, x, y, COL_W, BUTTON_H, modeLabel(mode), colorOf(mode));
                }
            }
        }

        for (int i = 0; i < 4; i++) {
            int x = ALL_X + i * (ALL_W + ALL_GAP);
            MachineIoMode mode = MachineIoMode.values()[i];
            cell(graphics, x, ALL_Y, ALL_W, ALL_H,
                Component.translatable("gui.hbm1201machine.face_config.all_mode", modeLabel(mode)).getString(),
                colorOf(mode));
        }
        cell(graphics, RESET_X, RESET_Y, RESET_W, ALL_H,
            Component.translatable("gui.hbm1201machine.face_config.reset").getString(), 0xFF5A2020);
        graphics.pose().popPose();
    }

    /** Right edge of the three capability columns, for the focus-row outline. */
    private static int resolveColumnEnd() {
        return COL_X + 3 * COL_W + 2 * COL_GAP;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || minecraft == null || minecraft.gameMode == null) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int mouseXRel = (int) (mouseX - leftPos);
        int mouseYRel = (int) (mouseY - topPos);

        for (int f = 0; f < MachineFaceConfigMenu.SIDES.length; f++) {
            int y = ROW_TOP + f * ROW_H;
            for (int c = 0; c < MachineFaceConfigMenu.CAPS; c++) {
                int x = COL_X + c * (COL_W + COL_GAP);
                if (inside(mouseXRel, mouseYRel, x, y, COL_W, BUTTON_H)) {
                    MachineCapability capability = MachineFaceConfigMenu.CAPABILITIES[c];
                    if (!menu.allowed(f, capability)) return true; // disabled: swallow the click
                    click(MachineFaceConfigMenu.index(f, capability));
                    return true;
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            int x = ALL_X + i * (ALL_W + ALL_GAP);
            if (inside(mouseXRel, mouseYRel, x, ALL_Y, ALL_W, ALL_H)) {
                click(MachineFaceConfigMenu.ALL_NONE + i);
                return true;
            }
        }
        if (inside(mouseXRel, mouseYRel, RESET_X, RESET_Y, RESET_W, ALL_H)) {
            click(MachineFaceConfigMenu.RESET);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int f = 0; f < MachineFaceConfigMenu.SIDES.length; f++) {
            int y = ROW_TOP + f * ROW_H;
            for (int c = 0; c < MachineFaceConfigMenu.CAPS; c++) {
                int x = COL_X + c * (COL_W + COL_GAP);
                if (isHovering(x, y, COL_W, BUTTON_H, mouseX, mouseY)) {
                    MachineCapability capability = MachineFaceConfigMenu.CAPABILITIES[c];
                    String face = MachineFaceConfigMenu.SIDES[f].getSerializedName();
                    if (!menu.allowed(f, capability)) {
                        tooltip(graphics, mouseX, mouseY,
                            Component.literal(capability.name() + " / " + face),
                            Component.translatable("gui.hbm1201machine.face_config.not_available"));
                    } else {
                        tooltip(graphics, mouseX, mouseY,
                            Component.literal(capability.name() + " / " + face),
                            Component.literal(modeLabel(menu.mode(f, capability))),
                            Component.translatable("gui.hbm1201machine.face_config.cycle_hint"));
                    }
                    return;
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            int x = ALL_X + i * (ALL_W + ALL_GAP);
            if (isHovering(x, ALL_Y, ALL_W, ALL_H, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.face_config.apply", modeLabel(MachineIoMode.values()[i])));
                return;
            }
        }
        if (isHovering(RESET_X, RESET_Y, RESET_W, ALL_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.face_config.reset_hint"));
        }
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    /** True when the six fluid faces hold more than one effective mode. */
    private boolean fluidMixed() {
        MachineIoMode first = null;
        for (int f = 0; f < MachineFaceConfigMenu.SIDES.length; f++) {
            if (!menu.allowed(f, MachineCapability.FLUID)) continue;
            MachineIoMode mode = menu.mode(f, MachineCapability.FLUID);
            if (first == null) first = mode;
            else if (first != mode) return true;
        }
        return false;
    }

    private void cell(GuiGraphics graphics, int x, int y, int w, int h, String text, int color) {
        graphics.fill(x, y, x + w, y + h, 0x60000000 | (color & 0xFFFFFF));
        graphics.renderOutline(x, y, w, h, 0xFF000000);
        graphics.drawString(font, text, x + (w - font.width(text)) / 2, y + 2, 0xFFFFFF, false);
    }

    private static boolean inside(int x, int y, int bx, int by, int w, int h) {
        return x >= bx && x < bx + w && y >= by && y < by + h;
    }

    private static String modeLabel(MachineIoMode mode) {
        String key = switch (mode) {
            case NONE -> "gui.hbm1201machine.face_config.mode.none";
            case IN -> "gui.hbm1201machine.face_config.mode.in";
            case OUT -> "gui.hbm1201machine.face_config.mode.out";
            case BOTH -> "gui.hbm1201machine.face_config.mode.both";
        };
        return Component.translatable(key).getString();
    }

    private static int colorOf(MachineIoMode mode) {
        return switch (mode) {
            case NONE -> 0x707070;
            case IN -> 0x2F6F3F;
            case OUT -> 0x9A6A10;
            case BOTH -> 0x2F4F8F;
        };
    }
}
