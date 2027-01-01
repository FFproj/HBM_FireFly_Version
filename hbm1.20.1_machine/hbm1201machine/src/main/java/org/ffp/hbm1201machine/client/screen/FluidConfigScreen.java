package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.FluidTags;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.FluidConfigMenu;

/**
 * Fluid IO panel: filter row on top (cartridge slot, white/blacklist toggle, clear, tag grid) and
 * one row per face with a coloured NONE/INPUT/OUTPUT/BOTH button, plus four "set all" buttons.
 * Every click is a vanilla container-button click handled by
 * {@link FluidConfigMenu#clickMenuButton}.
 */
public class FluidConfigScreen extends BaseScreen<FluidConfigMenu> {

    private static final int LABEL_X = 12;
    private static final int ROW_H = 14;
    private static final int BUTTON_X = 92;
    private static final int BUTTON_W = 96;
    private static final int BUTTON_H = 12;

    private static final int TOGGLE_X = 150;
    private static final int TOGGLE_W = 38;
    private static final int FILTER_Y = 20;

    private static final int FACES_Y = 46;
    private static final int ALL_Y = FACES_Y + FluidConfigMenu.SIDES.length * ROW_H + 2;
    private static final int ALL_W = 42;
    private static final int ALL_H = 12;

    private static final int TAG_COLUMNS = 6;
    private static final int TAG_W = 28;
    private static final int TAG_H = 11;
    private static final int TAG_GAP = 3;
    private static final int TAGS_Y = ALL_Y + ALL_H + 5;

    public FluidConfigScreen(FluidConfigMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 214;
        int rows = (FluidTags.ALL.size() + TAG_COLUMNS - 1) / TAG_COLUMNS;
        this.imageHeight = TAGS_Y + rows * (TAG_H + TAG_GAP) + 6;
        this.background = null;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0xE0E0E0, false);
        String filter = menu.filterLabel() + (menu.blacklist()
            ? Component.translatable("gui.hbm1201machine.fluid_config.blacklist").getString()
            : "");
        graphics.drawString(font, filter, LABEL_X + 22, FILTER_Y + 4, 0xA8D8FF, false);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0);
        // Filter cartridge slot background (the item itself is drawn by the superclass).
        int sx = FluidConfigMenu.SLOT_X;
        int sy = FluidConfigMenu.SLOT_Y;
        graphics.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF373737);
        graphics.renderOutline(sx - 1, sy - 1, 18, 18, 0xFF000000);

        // White/blacklist toggle and clear button.
        button(graphics, TOGGLE_X, FILTER_Y, TOGGLE_W, BUTTON_H,
            menu.blacklist() ? "BLACK" : "WHITE", menu.blacklist() ? 0xFF7A3A3A : 0xFF2F6F3F);
        button(graphics, TOGGLE_X + TOGGLE_W + 4, FILTER_Y, 8 + font.width("X") + 4, BUTTON_H,
            "X", 0xFF5A2020);

        for (int i = 0; i < FluidConfigMenu.SIDES.length; i++) {
            int y = FACES_Y + i * ROW_H;
            graphics.drawString(font, sideLabel(i), LABEL_X, y + 2, 0xC8C8C8, false);
            FluidSideMode mode = menu.modeOf(i);
            button(graphics, BUTTON_X, y, BUTTON_W, BUTTON_H,
                mode == null ? "N/A" : mode.name(), colorOf(mode));
        }
        for (int i = 0; i < 4; i++) {
            int x = LABEL_X + i * (ALL_W + 4);
            FluidSideMode mode = FluidSideMode.values()[i];
            button(graphics, x, ALL_Y, ALL_W, ALL_H, mode.name(), colorOf(mode));
        }
        for (int i = 0; i < FluidTags.ALL.size(); i++) {
            int col = i % TAG_COLUMNS;
            int row = i / TAG_COLUMNS;
            int x = LABEL_X + col * (TAG_W + TAG_GAP);
            int y = TAGS_Y + row * (TAG_H + TAG_GAP);
            String name = FluidConfigMenu.tagName(FluidTags.ALL.get(i));
            if (font.width(name) > TAG_W - 2) name = name.substring(0, 3);
            button(graphics, x, y, TAG_W, TAG_H, name, 0xFF2B2B2B);
        }
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || minecraft == null || minecraft.gameMode == null) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int x = (int) (mouseX - leftPos);
        int y = (int) (mouseY - topPos);

        if (inside(x, y, TOGGLE_X, FILTER_Y, TOGGLE_W, BUTTON_H)) {
            click(FluidConfigMenu.FILTER_TOGGLE_BLACKLIST);
            return true;
        }
        int clearW = 8 + font.width("X") + 4;
        if (inside(x, y, TOGGLE_X + TOGGLE_W + 4, FILTER_Y, clearW, BUTTON_H)) {
            click(FluidConfigMenu.FILTER_CLEAR);
            return true;
        }
        for (int i = 0; i < FluidConfigMenu.SIDES.length; i++) {
            int ry = FACES_Y + i * ROW_H;
            if (inside(x, y, BUTTON_X, ry, BUTTON_W, BUTTON_H)) {
                click(i);
                return true;
            }
        }
        for (int i = 0; i < 4; i++) {
            int bx = LABEL_X + i * (ALL_W + 4);
            if (inside(x, y, bx, ALL_Y, ALL_W, ALL_H)) {
                click(FluidConfigMenu.ALL_NONE + i);
                return true;
            }
        }
        for (int i = 0; i < FluidTags.ALL.size(); i++) {
            int col = i % TAG_COLUMNS;
            int row = i / TAG_COLUMNS;
            int bx = LABEL_X + col * (TAG_W + TAG_GAP);
            int by = TAGS_Y + row * (TAG_H + TAG_GAP);
            if (inside(x, y, bx, by, TAG_W, TAG_H)) {
                click(FluidConfigMenu.FILTER_TAG_BASE + i);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private void button(GuiGraphics graphics, int x, int y, int w, int h, String text, int color) {
        graphics.fill(x, y, x + w, y + h, 0x60000000 | (color & 0xFFFFFF));
        graphics.renderOutline(x, y, w, h, 0xFF000000);
        graphics.drawString(font, Component.literal(text), x + (w - font.width(text)) / 2, y + 2,
            0xFFFFFF, false);
    }

    private static boolean inside(int x, int y, int bx, int by, int w, int h) {
        return x >= bx && x < bx + w && y >= by && y < by + h;
    }

    private static String sideLabel(int index) {
        return FluidConfigMenu.SIDES[index].getSerializedName().toUpperCase(java.util.Locale.ROOT);
    }

    private static int colorOf(FluidSideMode mode) {
        if (mode == null) return 0x555555;
        return switch (mode) {
            case NONE -> 0x808080;
            case INPUT -> 0x3FA34D;
            case OUTPUT -> 0xD08A2A;
            case BOTH -> 0x3A6FD8;
        };
    }
}
