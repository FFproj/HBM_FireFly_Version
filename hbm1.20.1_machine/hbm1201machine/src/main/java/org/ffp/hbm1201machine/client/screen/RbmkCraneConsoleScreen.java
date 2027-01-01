package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkCraneConsoleMenu;

/** Crane console: movement, load cycle and rotation on the shared HBM panel style. */
public class RbmkCraneConsoleScreen extends BaseScreen<RbmkCraneConsoleMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_crane_console.png");

    private static final int BUTTON_W = 20;
    private static final int BUTTON_H = 20;
    private static final int UP_X = 190;
    private static final int UP_Y = 28;
    private static final int DOWN_X = 190;
    private static final int DOWN_Y = 56;
    private static final int LEFT_X = 166;
    private static final int LEFT_Y = 42;
    private static final int RIGHT_X = 214;
    private static final int RIGHT_Y = 42;
    private static final int LOAD_X = 176;
    private static final int LOAD_Y = 84;
    private static final int ROTATE_X = 176;
    private static final int ROTATE_Y = 108;
    private static final int LOAD_W = 56;
    private static final int LOAD_H = 18;

    private static final int TEXT = 0xFF404040;
    private static final int VALUE = 0xFF7A4A00;
    private static final int OK = 0xFF006000;
    private static final int BAD = 0xFFA00000;

    public RbmkCraneConsoleScreen(RbmkCraneConsoleMenu menu, Inventory inventory,
                                  Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 166;
        this.background = TEXTURE;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6,
            0xFF404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8, 72,
            0xFF404040, false);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawButton(graphics, leftPos + UP_X, topPos + UP_Y,
            Component.literal("▲"), mouseX, mouseY);
        drawButton(graphics, leftPos + DOWN_X, topPos + DOWN_Y,
            Component.literal("▼"), mouseX, mouseY);
        drawButton(graphics, leftPos + LEFT_X, topPos + LEFT_Y,
            Component.literal("◀"), mouseX, mouseY);
        drawButton(graphics, leftPos + RIGHT_X, topPos + RIGHT_Y,
            Component.literal("▶"), mouseX, mouseY);

        drawWideButton(graphics, leftPos + LOAD_X, topPos + LOAD_Y, LOAD_W, LOAD_H,
            Component.translatable("gui.hbm1201machine.crane.load"), mouseX, mouseY);
        drawWideButton(graphics, leftPos + ROTATE_X, topPos + ROTATE_Y, LOAD_W, LOAD_H,
            Component.translatable("gui.hbm1201machine.crane.rotate"), mouseX, mouseY);

        int x = leftPos + 8;
        graphics.drawString(font, Component.translatable(menu.setUp()
                ? "gui.hbm1201machine.crane.ready"
                : "gui.hbm1201machine.crane.no_crane"),
            x, topPos + 18, menu.setUp() ? OK : BAD, false);
        graphics.drawString(font, Component.translatable(
                "gui.hbm1201machine.crane.front_left",
                format(menu.front()), format(menu.left())),
            x, topPos + 29, TEXT, false);
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.crane.target",
                menu.targetX(), menu.targetZ()),
            x, topPos + 40, TEXT, false);
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.crane.cycle",
                menu.progress() / 10),
            x, topPos + 51, TEXT, false);
        if (menu.hasItemLoaded()) {
            graphics.drawString(font, Component.translatable("gui.hbm1201machine.crane.rod",
                    menu.heat(), String.format("%.1f", menu.enrichment() / 10.0D)),
                x, topPos + 62, VALUE, false);
        } else {
            graphics.drawString(font,
                Component.translatable("gui.hbm1201machine.crane.empty"),
                x, topPos + 62, 0xFF606060, false);
        }
    }

    private void drawButton(GuiGraphics graphics, int x, int y, Component label,
                            int mouseX, int mouseY) {
        drawButtonFace(graphics, x, y, BUTTON_W, BUTTON_H,
            inside(mouseX, mouseY, x, y, BUTTON_W, BUTTON_H));
        int width = font.width(label);
        graphics.drawString(font, label, x + (BUTTON_W - width) / 2,
            y + (BUTTON_H - 8) / 2, VALUE, false);
    }

    private void drawWideButton(GuiGraphics graphics, int x, int y, int width, int height,
                                Component label, int mouseX, int mouseY) {
        drawButtonFace(graphics, x, y, width, height,
            inside(mouseX, mouseY, x, y, width, height));
        graphics.drawString(font, label, x + (width - font.width(label)) / 2,
            y + (height - 8) / 2, VALUE, false);
    }

    /** The button wells are baked into the panel texture; only hover adds a light overlay. */
    private void drawButtonFace(GuiGraphics graphics, int x, int y, int width, int height,
                                boolean hover) {
        if (hover) graphics.fill(x, y, x + width, y + height, 0x30FFFFFF);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + UP_X, topPos + UP_Y, BUTTON_W, BUTTON_H)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.crane.up.tip"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + DOWN_X, topPos + DOWN_Y, BUTTON_W, BUTTON_H)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.crane.down.tip"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + LEFT_X, topPos + LEFT_Y, BUTTON_W, BUTTON_H)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.crane.left.tip"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + RIGHT_X, topPos + RIGHT_Y, BUTTON_W, BUTTON_H)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.crane.right.tip"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + LOAD_X, topPos + LOAD_Y, LOAD_W, LOAD_H)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.crane.load.tip"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + ROTATE_X, topPos + ROTATE_Y, LOAD_W, LOAD_H)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.crane.rotate.tip"));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            if (inside(mouseX, mouseY, leftPos + UP_X, topPos + UP_Y, BUTTON_W, BUTTON_H)) {
                return click(RbmkCraneConsoleMenu.BUTTON_UP);
            }
            if (inside(mouseX, mouseY, leftPos + DOWN_X, topPos + DOWN_Y,
                BUTTON_W, BUTTON_H)) {
                return click(RbmkCraneConsoleMenu.BUTTON_DOWN);
            }
            if (inside(mouseX, mouseY, leftPos + LEFT_X, topPos + LEFT_Y,
                BUTTON_W, BUTTON_H)) {
                return click(RbmkCraneConsoleMenu.BUTTON_LEFT);
            }
            if (inside(mouseX, mouseY, leftPos + RIGHT_X, topPos + RIGHT_Y,
                BUTTON_W, BUTTON_H)) {
                return click(RbmkCraneConsoleMenu.BUTTON_RIGHT);
            }
            if (inside(mouseX, mouseY, leftPos + LOAD_X, topPos + LOAD_Y, LOAD_W, LOAD_H)) {
                return click(RbmkCraneConsoleMenu.BUTTON_LOAD);
            }
            if (inside(mouseX, mouseY, leftPos + ROTATE_X, topPos + ROTATE_Y,
                LOAD_W, LOAD_H)) {
                return click(RbmkCraneConsoleMenu.BUTTON_ROTATE);
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean click(int id) {
        playButtonClick();
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        return true;
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static String format(int milli) {
        return String.format("%.1f", milli / 1_000.0D);
    }
}
