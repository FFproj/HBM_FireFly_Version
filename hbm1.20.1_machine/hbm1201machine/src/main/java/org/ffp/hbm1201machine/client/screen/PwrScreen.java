package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.menu.PwrMenu;
import org.ffp.hbm1201machine.common.reactor.pwr.PwrFuel;

import java.util.Locale;

/** Old {@code gui_pwr.png}: coolant tanks, progress bar, rod slider and the core/hull gauges. */
public class PwrScreen extends BaseScreen<PwrMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_pwr.png");
    private EditBox levelField;

    public PwrScreen(PwrMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 188;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        levelField = new EditBox(font, leftPos + 57, topPos + 63, 30, 8, Component.empty());
        levelField.setBordered(false);
        levelField.setTextColor(0x00FF00);
        levelField.setMaxLength(3);
        levelField.setValue(Integer.toString(100 - menu.rodTarget()));
        addRenderableWidget(levelField);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 8, topPos + 5, 16, 52,
            menu.coolantFluid(), menu.coolantAmount(), menu.coolantCapacity());
        drawFluidGauge(graphics, leftPos + 26, topPos + 5, 16, 52,
            menu.hotFluid(), menu.hotAmount(), menu.hotCapacity());

        long processTime = Math.max(1L, menu.processTime());
        int progress = (int) Math.min(33L, menu.progress() * 33L / processTime);
        if (progress > 0) {
            blit(graphics, TEXTURE, leftPos + 54, topPos + 33, 176, 0, progress, 14);
        }
        int rods = Math.max(0, Math.min(52, menu.rodLevel() * 52 / 100));
        if (rods > 0) {
            blit(graphics, TEXTURE, leftPos + 53, topPos + 54, 176, 40, rods, 2);
        }

        if (menu.coreHeat() * 5L > menu.coreCapacity() * 4L
            || menu.hullHeat() * 5L > menu.hullCapacity() * 4L) {
            blit(graphics, TEXTURE, leftPos + 147, topPos, 176, 14, 26, 26);
        }

        // Old smooth gauges, drawn as a small filled bar (the 1.7.10 version was a drawn arc).
        drawHeatBar(graphics, leftPos + 124, topPos + 40, menu.coreHeat(), menu.coreCapacity());
        drawHeatBar(graphics, leftPos + 160, topPos + 40, menu.hullHeat(), menu.hullCapacity());

        ItemStack loaded = loadedFuel();
        if (!loaded.isEmpty()) {
            graphics.renderItem(loaded, leftPos + 89, topPos + 5);
            graphics.drawString(font, menu.amountLoaded() + "/" + menu.rodCount(),
                leftPos + 108, topPos + 10, 0xFFFF00, false);
        }
        graphics.drawString(font, String.format(Locale.US, "%,.1f", menu.flux()),
            leftPos + 128, topPos + 64, 0x00FF00, false);
    }

    private void drawHeatBar(GuiGraphics graphics, int x, int y, long value, long capacity) {
        double ratio = capacity <= 0 ? 0.0D : (double) value / (double) capacity;
        if (ratio <= 0.0D) return;
        int width = (int) Math.min(10.0D, Math.round(ratio * 10.0D));
        if (width <= 0) width = 1;
        graphics.fill(x - 5, y - 1, x - 5 + width, y + 1, 0xFF7F0000);
    }

    private ItemStack loadedFuel() {
        int index = menu.fuelIndex();
        if (index < 0 || index >= PwrFuel.values().length) return ItemStack.EMPTY;
        String id = PwrFuel.values()[index].id();
        var item = ModItems.PWR_FUELS.get(id);
        if (item == null) return ItemStack.EMPTY;
        return new ItemStack(item.get());
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Old gui_pwr has no title line; only the inventory label.
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft != null && minecraft.gameMode != null
            && inside(mouseX, mouseY, leftPos + 88, topPos + 58, 18, 18)) {
            String text = levelField == null ? "" : levelField.getValue();
            int level;
            try {
                level = Integer.parseInt(text);
            } catch (NumberFormatException ignored) {
                level = -1;
            }
            if (level >= 0 && level <= 100) {
                playButtonClick();
                // Old field holds the extraction percent, the internal target is the inverse.
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 100 - level);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleFieldKey(keyCode, scanCode, modifiers, new EditBox[]{levelField})) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (levelField != null && levelField.isFocused() && levelField.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + 115, topPos + 31, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Core: " + menu.coreHeat() + " / " + menu.coreCapacity() + " TU"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + 151, topPos + 31, 18, 18)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Hull: " + menu.hullHeat() + " / " + menu.hullCapacity() + " TU"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + 52, topPos + 31, 36, 18)) {
            long process = Math.max(1L, menu.processTime());
            tooltip(graphics, mouseX, mouseY, Component.literal(
                (menu.progress() * 100L / process) + "%"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + 52, topPos + 53, 54, 4)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Control rod level: " + (100 - menu.rodLevel()) + "%"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + 88, topPos + 4, 18, 18)) {
            ItemStack loaded = loadedFuel();
            if (!loaded.isEmpty()) {
                tooltip(graphics, mouseX, mouseY, loaded.getHoverName());
            }
        }
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width,
                                  int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
