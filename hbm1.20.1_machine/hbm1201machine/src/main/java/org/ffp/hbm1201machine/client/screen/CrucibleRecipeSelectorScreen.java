package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import com.fireflytech.core.client.screen.widget.RecipeSelectionPanel;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.common.menu.CrucibleMenu;
import org.ffp.hbm1201machine.common.network.RecipeSelectPacket;
import org.jetbrains.annotations.Nullable;

/**
 * Full-screen recipe selector, replacing the old {@code GUIScreenRecipeSelector} (decision 1A):
 * the shared {@link RecipeSelectionPanel} already provides the search box, paging and mouse wheel,
 * so this screen only expands it to the whole window and returns to the crucible on close.
 */
public class CrucibleRecipeSelectorScreen extends Screen {

    private final Screen parent;
    private final CrucibleMenu menu;
    @Nullable
    private RecipeSelectionPanel panel;

    public CrucibleRecipeSelectorScreen(Screen parent, CrucibleMenu menu) {
        super(Component.translatable("gui.hbm1201machine.crucible.recipe_selector"));
        this.parent = parent;
        this.menu = menu;
    }

    @Override
    protected void init() {
        super.init();
        panel = new RecipeSelectionPanel(font, 16, 40, width - 32, height - 72);
        panel.setOnSelect(id -> {
            Network.CHANNEL.sendToServer(
                new RecipeSelectPacket(menu.containerId, 0, id, RecipeSelectionMode.LOCKED));
            onClose();
        });
        panel.setOnAuto(() -> {
            Network.CHANNEL.sendToServer(
                new RecipeSelectPacket(menu.containerId, 0, null, RecipeSelectionMode.FIRST_MATCH));
            onClose();
        });
        panel.open(menu.catalog(), menu.selection(), 0);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (panel != null) {
            if (panel.catalog() == null && menu.catalog() != null) {
                panel.setCatalog(menu.catalog());
                panel.setSelection(menu.selection());
            }
            panel.render(graphics, mouseX, mouseY, partialTick);
        }
        graphics.drawCenteredString(font, title, width / 2, 16, 0xFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (panel != null && panel.mouseClicked(mouseX, mouseY, button)) return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (panel != null && panel.mouseScrolled(mouseX, mouseY, delta)) return true;
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // ESC
            onClose();
            return true;
        }
        if (panel != null && panel.keyPressed(keyCode, scanCode, modifiers)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (panel != null && panel.charTyped(codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
