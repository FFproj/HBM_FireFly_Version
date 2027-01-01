package com.fireflytech.core.client.screen.widget;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.api.recipe.ModuleSelection;
import com.fireflytech.core.api.recipe.OutputHint;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeChoice;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Reusable recipe-selection panel: search, scroll, output icons, Auto/Locked toggle and
 * row selection. It only knows the core {@link RecipeChoice} DTO; the owning screen sends the
 * selection packet.
 */
public final class RecipeSelectionPanel {

    private static final int ROW_HEIGHT = 18;
    private static final int ICON_SIZE = 16;
    private static final int HEADER_HEIGHT = 22;
    private static final int FOOTER_HEIGHT = 12;
    private static final int AUTO_WIDTH = 52;
    private static final Map<Fluid, ResourceLocation> FLUID_ICONS = new HashMap<>();

    private final Font font;
    private final int x;
    private final int y;
    private final int width;
    private final int height;
    private final EditBox search;
    private final List<RecipeChoice> filtered = new ArrayList<>();

    @Nullable private RecipeCatalog catalog;
    @Nullable private ResourceLocation selectedId;
    private RecipeSelectionMode mode = RecipeSelectionMode.FIRST_MATCH;
    private int module;
    private int scroll;
    private boolean open;
    @Nullable private Consumer<ResourceLocation> onSelect;
    @Nullable private Runnable onAuto;

    public RecipeSelectionPanel(Font font, int x, int y, int width, int height) {
        this.font = font;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.search = new EditBox(font, x + 4, y + 4, Math.max(40, width - AUTO_WIDTH - 12), 12,
            Component.literal("Search"));
        this.search.setMaxLength(64);
        this.search.setBordered(false);
        this.search.setHint(Component.literal("Search recipes"));
        this.search.setResponder(value -> refreshFilter());
    }

    public void setOnSelect(Consumer<ResourceLocation> onSelect) { this.onSelect = onSelect; }
    public void setOnAuto(Runnable onAuto) { this.onAuto = onAuto; }

    public boolean isOpen() { return open; }
    public int module() { return module; }
    @Nullable public RecipeCatalog catalog() { return catalog; }
    @Nullable public ResourceLocation selectedId() { return selectedId; }
    public RecipeSelectionMode mode() { return mode; }

    public void open(@Nullable RecipeCatalog catalog, @Nullable ModuleSelection selection,
                     int module) {
        this.catalog = catalog;
        this.module = module;
        this.mode = selection == null ? RecipeSelectionMode.FIRST_MATCH : selection.mode();
        this.selectedId = selection == null ? null : selection.recipeId();
        this.open = true;
        this.search.setValue("");
        this.search.setFocused(true);
        this.scroll = 0;
        refreshFilter();
        scrollToSelected();
    }

    public void close() {
        open = false;
        search.setFocused(false);
    }

    public void setCatalog(@Nullable RecipeCatalog catalog) {
        this.catalog = catalog;
        refreshFilter();
    }

    public void setSelection(@Nullable ModuleSelection selection) {
        if (selection == null) return;
        mode = selection.mode();
        selectedId = selection.recipeId();
        scrollToSelected();
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!open) return;
        graphics.fill(x, y, x + width, y + height, 0xE0101010);
        graphics.fill(x, y, x + width, y + 1, 0xFF707070);
        graphics.fill(x, y + height - 1, x + width, y + height, 0xFF707070);
        graphics.fill(x, y, x + 1, y + height, 0xFF707070);
        graphics.fill(x + width - 1, y, x + width, y + height, 0xFF707070);

        // Auto/Locked toggle
        int autoX = x + width - AUTO_WIDTH - 4;
        boolean auto = mode == RecipeSelectionMode.FIRST_MATCH;
        graphics.fill(autoX, y + 3, autoX + AUTO_WIDTH, y + 16, auto ? 0xFF1F5F1F : 0xFF5F1F1F);
        graphics.drawString(font, auto ? "Auto" : "Locked", autoX + 8, y + 6, 0xFFFFFF, false);

        search.render(graphics, mouseX, mouseY, partialTick);

        int listY = y + HEADER_HEIGHT;
        int listHeight = height - HEADER_HEIGHT - FOOTER_HEIGHT;
        int visibleRows = Math.max(1, listHeight / ROW_HEIGHT);
        int maxScroll = Math.max(0, filtered.size() - visibleRows);
        scroll = Math.min(scroll, maxScroll);

        int hovered = rowAt(mouseX, mouseY);
        for (int row = 0; row < visibleRows; row++) {
            int index = scroll + row;
            if (index >= filtered.size()) break;
            RecipeChoice choice = filtered.get(index);
            int rowY = listY + row * ROW_HEIGHT;
            boolean selected = choice.id().equals(selectedId);
            boolean hover = hovered == index;
            if (selected) graphics.fill(x + 2, rowY, x + width - 6, rowY + ROW_HEIGHT, 0xFF2F4F2F);
            else if (hover) graphics.fill(x + 2, rowY, x + width - 6, rowY + ROW_HEIGHT, 0xFF303030);

            drawChoiceIcon(graphics, choice, x + 4, rowY + 1);
            String label = font.plainSubstrByWidth(choice.label(), width - 34);
            graphics.drawString(font, label, x + 24, rowY + 5, selected ? 0xFFFFFF : 0xC0C0C0,
                false);
        }

        if (maxScroll > 0) {
            int trackX = x + width - 5;
            int trackTop = listY;
            int trackHeight = visibleRows * ROW_HEIGHT;
            graphics.fill(trackX, trackTop, trackX + 3, trackTop + trackHeight, 0xFF202020);
            float ratio = (float) visibleRows / (float) filtered.size();
            int thumb = Math.max(10, (int) (trackHeight * ratio));
            int thumbY = trackTop + (int) ((trackHeight - thumb)
                * ((float) scroll / (float) maxScroll));
            graphics.fill(trackX, thumbY, trackX + 3, thumbY + thumb, 0xFF909090);
        }

        String footer = catalog == null ? "Loading recipes..."
            : filtered.size() + " / " + catalog.choices().size() + " recipes";
        graphics.drawString(font, footer, x + 4, y + height - 10, 0x808080, false);

        if (hovered >= 0 && hovered < filtered.size()) {
            RecipeChoice choice = filtered.get(hovered);
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(choice.label()));
            for (String line : choice.inputLines()) lines.add(Component.literal("  " + line));
            lines.add(Component.literal("  " + choice.duration() + " t · "
                + choice.power() + " FE/t"));
            lines.add(Component.literal("  " + choice.id()));
            graphics.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!open || button != 0) return false;
        if (!inside(mouseX, mouseY)) return false;
        if (search.mouseClicked(mouseX, mouseY, button)) return true;

        int autoX = x + width - AUTO_WIDTH - 4;
        if (mouseX >= autoX && mouseX < autoX + AUTO_WIDTH
            && mouseY >= y + 3 && mouseY < y + 16) {
            mode = RecipeSelectionMode.FIRST_MATCH;
            selectedId = null;
            if (onAuto != null) onAuto.run();
            return true;
        }

        int index = rowAt((int) mouseX, (int) mouseY);
        if (index >= 0 && index < filtered.size()) {
            RecipeChoice choice = filtered.get(index);
            selectedId = choice.id();
            mode = RecipeSelectionMode.LOCKED;
            if (onSelect != null) onSelect.accept(choice.id());
            return true;
        }
        return true;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!open || !inside(mouseX, mouseY)) return false;
        int listY = y + HEADER_HEIGHT;
        int listHeight = height - HEADER_HEIGHT - FOOTER_HEIGHT;
        if (mouseY < listY || mouseY >= listY + listHeight) return false;
        int visibleRows = Math.max(1, listHeight / ROW_HEIGHT);
        int maxScroll = Math.max(0, filtered.size() - visibleRows);
        if (maxScroll <= 0) return false;
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(delta)));
        return true;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!open) return false;
        if (keyCode == 256) { // Esc
            close();
            return true;
        }
        return search.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean charTyped(char codePoint, int modifiers) {
        return open && search.charTyped(codePoint, modifiers);
    }

    private void refreshFilter() {
        filtered.clear();
        if (catalog != null) {
            for (RecipeChoice choice : catalog.choices()) {
                if (choice.matchesSearch(search.getValue())) filtered.add(choice);
            }
        }
        int visibleRows = visibleRows();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, filtered.size() - visibleRows)));
    }

    private void scrollToSelected() {
        if (selectedId == null) return;
        for (int i = 0; i < filtered.size(); i++) {
            if (filtered.get(i).id().equals(selectedId)) {
                int visibleRows = visibleRows();
                if (i < scroll) scroll = i;
                else if (i >= scroll + visibleRows) scroll = i - visibleRows + 1;
                return;
            }
        }
    }

    private int visibleRows() {
        int listHeight = height - HEADER_HEIGHT - FOOTER_HEIGHT;
        return Math.max(1, listHeight / ROW_HEIGHT);
    }

    private int rowAt(int mouseX, int mouseY) {
        int listY = y + HEADER_HEIGHT;
        int listHeight = height - HEADER_HEIGHT - FOOTER_HEIGHT;
        if (mouseX < x + 2 || mouseX >= x + width - 6 || mouseY < listY
            || mouseY >= listY + listHeight) return -1;
        int index = scroll + (mouseY - listY) / ROW_HEIGHT;
        return index >= 0 && index < filtered.size() ? index : -1;
    }

    private boolean inside(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private void drawChoiceIcon(GuiGraphics graphics, RecipeChoice choice, int iconX, int iconY) {
        if (!choice.outputs().isEmpty()) {
            OutputHint hint = choice.outputs().get(0);
            if (hint.item() != null) {
                graphics.renderItem(hint.item(), iconX, iconY);
                return;
            }
            if (hint.fluid() != null) {
                drawFluidIcon(graphics, hint.fluid(), iconX, iconY);
                return;
            }
        }
        graphics.fill(iconX, iconY, iconX + ICON_SIZE, iconY + ICON_SIZE, 0xFF303030);
        graphics.drawString(font, "?", iconX + 6, iconY + 4, 0xA0A0A0, false);
    }

    private void drawFluidIcon(GuiGraphics graphics, FluidStack stack, int iconX, int iconY) {
        ResourceLocation icon = fluidIcon(stack.getFluid());
        RenderSystem.enableBlend();
        graphics.blit(icon, iconX, iconY, 0, 0, 16, 16, 16, 16);
        graphics.flush();
        RenderSystem.disableBlend();
    }

    private static ResourceLocation fluidIcon(Fluid fluid) {
        ResourceLocation cached = FLUID_ICONS.get(fluid);
        if (cached != null) return cached;
        ResourceLocation key = BuiltInRegistries.FLUID.getKey(fluid);
        ResourceLocation icon = new ResourceLocation(FireFlyTechCore.MODID,
            "textures/gui/fluids/" + key.getPath() + ".png");
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getResourceManager() == null
            || minecraft.getResourceManager().getResource(icon).isEmpty()) {
            icon = new ResourceLocation(FireFlyTechCore.MODID, "textures/gui/fluids/water.png");
        }
        FLUID_ICONS.put(fluid, icon);
        return icon;
    }
}
