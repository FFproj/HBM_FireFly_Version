package org.ffp.hbm1201nuclear.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.network.AnvilCraftPacket;
import org.ffp.hbm1201machine.common.recipe.AnvilConstructionRecipe;
import org.ffp.hbm1201nuclear.common.menu.AnvilMenu;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Old {@code GUIAnvil} panel (176x222) from the recovered {@code gui_anvil.png}.
 *
 * <p>Top row: the two smithing slots and the result. Below them the texture already contains
 * the construction browser: a 5x2 icon grid (10 recipes per page), page arrows at (7,71) and
 * (106,71), a magnifier at (97,107) and a beige search field at (10,111,84,12). This screen
 * reproduces that layout: grid icons are clickable (shift-click = repeat), the wheel/arrows
 * page through recipes filtered by the anvil tier and the search text.
 */
public class AnvilScreen extends BaseScreen<AnvilMenu> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201nuclear", "textures/gui/gui_anvil.png");

    private static final int GRID_X = 16;
    private static final int GRID_Y = 71;
    private static final int CELL = 18;
    private static final int COLS = 5;
    private static final int ROWS = 2;
    private static final int PER_PAGE = COLS * ROWS;
    private static final int SEARCH_X = 10;
    private static final int SEARCH_Y = 111;
    private static final int SEARCH_W = 84;
    private static final int SEARCH_H = 12;
    private static final int ARROW_LEFT_X = 7;
    private static final int ARROW_RIGHT_X = 106;
    private static final int ARROW_Y = 71;
    private static final int ARROW_W = 9;
    private static final int ARROW_H = 36;

    private final List<AnvilConstructionRecipe> all = new ArrayList<>();
    private final List<AnvilConstructionRecipe> shown = new ArrayList<>();
    private EditBox search;
    private int page;

    public AnvilScreen(AnvilMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        all.clear();
        page = 0;
        Level level = Minecraft.getInstance().level;
        if (level != null) {
            for (AnvilConstructionRecipe recipe : level.getRecipeManager()
                    .getAllRecipesFor(ModRecipeTypes.ANVIL_CONSTRUCTION.get())) {
                if (recipe.isTierValid(menu.tier())) all.add(recipe);
            }
        }
        search = new EditBox(font, leftPos + SEARCH_X, topPos + SEARCH_Y, SEARCH_W, SEARCH_H,
            Component.translatable("gui.hbm1201nuclear.anvil.search"));
        search.setMaxLength(32);
        search.setBordered(false);
        search.setTextColor(0x404040);
        search.setResponder(text -> rebuild());
        addRenderableWidget(search);
        rebuild();
    }

    private void rebuild() {
        shown.clear();
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        for (AnvilConstructionRecipe recipe : all) {
            ItemStack out = outputOf(recipe);
            if (query.isEmpty() || out.getHoverName().getString().toLowerCase(Locale.ROOT)
                    .contains(query)) {
                shown.add(recipe);
            }
        }
        page = clampPage(page);
    }

    private int pages() {
        return Math.max(1, (shown.size() + PER_PAGE - 1) / PER_PAGE);
    }

    private int clampPage(int value) {
        return Math.max(0, Math.min(value, pages() - 1));
    }

    private static ItemStack outputOf(AnvilConstructionRecipe recipe) {
        if (recipe.outputs().isEmpty()) return ItemStack.EMPTY;
        return recipe.outputs().get(0).stack();
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (shown.isEmpty()) {
            graphics.drawString(font, Component.translatable("gui.hbm1201nuclear.anvil.none"),
                leftPos + GRID_X, topPos + GRID_Y + 4, 0x808080, false);
            return;
        }
        int start = page * PER_PAGE;
        int end = Math.min(shown.size(), start + PER_PAGE);
        for (int index = start; index < end; index++) {
            int local = index - start;
            int col = local / ROWS;
            int row = local % ROWS;
            int x = leftPos + GRID_X + col * CELL;
            int y = topPos + GRID_Y + row * CELL;
            ItemStack out = outputOf(shown.get(index));
            if (!out.isEmpty()) {
                graphics.renderItem(out, x, y);
            }
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                graphics.fill(x, y, x + 16, y + 16, 0x33FFFFFF);
            }
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        int index = recipeAt(mouseX, mouseY);
        if (index < 0) return;
        AnvilConstructionRecipe recipe = shown.get(index);
        ItemStack out = outputOf(recipe);
        if (out.isEmpty()) return;
        Component tier = tierText(recipe);
        tooltip(graphics, mouseX, mouseY, out.getHoverName(), tier);
    }

    private Component tierText(AnvilConstructionRecipe recipe) {
        if (recipe.tierUpper() < 0) {
            return Component.translatable("gui.hbm1201nuclear.anvil.tier", recipe.tierLower());
        }
        return Component.translatable("gui.hbm1201nuclear.anvil.tier_range",
            recipe.tierLower(), recipe.tierUpper());
    }

    /** Index into {@link #shown} for a grid cell, or -1. */
    private int recipeAt(double mouseX, double mouseY) {
        int gridX = leftPos + GRID_X;
        int gridY = topPos + GRID_Y;
        int gridW = COLS * CELL;
        int gridH = ROWS * CELL;
        if (mouseX < gridX || mouseX >= gridX + gridW) return -1;
        if (mouseY < gridY || mouseY >= gridY + gridH) return -1;
        int col = (int) ((mouseX - gridX) / CELL);
        int row = (int) ((mouseY - gridY) / CELL);
        int index = page * PER_PAGE + col * ROWS + row;
        return index < shown.size() ? index : -1;
    }

    private boolean insideArrow(double mouseX, double mouseY, int arrowX) {
        return mouseX >= leftPos + arrowX && mouseX < leftPos + arrowX + ARROW_W
            && mouseY >= topPos + ARROW_Y && mouseY < topPos + ARROW_Y + ARROW_H;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (insideArrow(mouseX, mouseY, ARROW_LEFT_X)) {
                page = clampPage(page - 1);
                return true;
            }
            if (insideArrow(mouseX, mouseY, ARROW_RIGHT_X)) {
                page = clampPage(page + 1);
                return true;
            }
            int index = recipeAt(mouseX, mouseY);
            if (index >= 0) {
                int mode = hasShiftDown() ? 1 : 0;
                Network.CHANNEL.sendToServer(
                    new AnvilCraftPacket(shown.get(index).getId(), mode));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int gridX = leftPos + GRID_X;
        int gridY = topPos + GRID_Y;
        int gridW = COLS * CELL;
        int gridH = ROWS * CELL;
        if (mouseX >= gridX && mouseX < gridX + gridW
            && mouseY >= gridY && mouseY < gridY + gridH) {
            page = clampPage(page + (delta < 0 ? 1 : -1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (search != null && search.charTyped(codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }
}
