package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.client.screen.widget.RecipeSelectionPanel;
import com.fireflytech.core.common.network.Network;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.ChemicalFactoryBehavior;
import org.ffp.hbm1201machine.common.menu.ChemicalFactoryMenu;
import org.ffp.hbm1201machine.common.network.RecipeCatalogRequestPacket;
import org.ffp.hbm1201machine.common.network.RecipeSelectPacket;
import org.jetbrains.annotations.Nullable;

/** Chemical factory, old {@code gui_chemical_factory.png} 248x216. */
public class ChemicalFactoryScreen extends BaseScreen<ChemicalFactoryMenu> {

    private static final int IN_X = 60;
    private static final int OUT_X = 189;
    private static final int TANK_Y = 20;
    private static final int TANK_W = 3;
    private static final int TANK_H = 16;

    private static final int WATER_X = 224;
    private static final int LPS_X = 233;
    private static final int COOLANT_Y = 125;
    private static final int COOLANT_W = 7;
    private static final int COOLANT_H = 52;

    private static final int ENERGY_X = 224;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 68;

    private static final int PROGRESS_X = 113;
    private static final int PROGRESS_W = 22;
    private static final int PROGRESS_H = 6;

    private static final int RECIPE_X = 74;
    private static final int RECIPE_Y = 19;
    private static final int RECIPE_SIZE = 18;

    @Nullable private RecipeSelectionPanel panel;

    public ChemicalFactoryScreen(ChemicalFactoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 248;
        this.imageHeight = 216;
        this.background = MachineGuiTextures.CHEMICAL_FACTORY;
    }

    @Override
    protected void init() {
        super.init();
        if (minecraft != null && minecraft.getConnection() != null) {
            Network.CHANNEL.sendToServer(new RecipeCatalogRequestPacket(menu.containerId));
        }
        RecipeSelectionPanel selectionPanel =
            new RecipeSelectionPanel(font, leftPos + 4, topPos + 24, 240, 106);
        panel = selectionPanel;
        selectionPanel.setOnSelect(id -> Network.CHANNEL.sendToServer(
            new RecipeSelectPacket(menu.containerId, selectionPanel.module(), id,
                RecipeSelectionMode.LOCKED)));
        selectionPanel.setOnAuto(() -> Network.CHANNEL.sendToServer(
            new RecipeSelectPacket(menu.containerId, selectionPanel.module(), null,
                RecipeSelectionMode.FIRST_MATCH)));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // The old sheet is two panels: machine (0,0,248x116) and player inventory (18,116,230x100).
        blit(graphics, background, leftPos, topPos, 0, 0, 248, 116);
        blit(graphics, background, leftPos + 18, topPos + 116, 18, 116, 230, 100);
        renderPanel(graphics, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        if (panel != null && panel.isOpen()) return; // panel covers the machine area
        graphics.drawString(font, title, 106 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 26,
            imageHeight - 94, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (panel != null && panel.isOpen()) {
            if (panel.mouseClicked(mouseX, mouseY, button)) return true;
            panel.close();
            return true;
        }
        if (button == 0) {
            for (int module = 0; module < 4; module++) {
                if (isHovering(RECIPE_X, RECIPE_Y + module * 22, RECIPE_SIZE, RECIPE_SIZE,
                    mouseX, mouseY)) {
                    playButtonClick();
                    if (panel != null) {
                        panel.open(menu.catalog(), menu.selection(module), module);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (panel != null && panel.isOpen() && panel.mouseScrolled(mouseX, mouseY, delta)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (panel != null && panel.isOpen() && panel.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (panel != null && panel.isOpen() && panel.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int module = 0; module < 4; module++) {
            int y = TANK_Y + module * 22;
            for (int i = 0; i < 3; i++) {
                drawFluidGauge(graphics, leftPos + IN_X + i * 5, topPos + y, TANK_W, TANK_H,
                    menu.inputFluid(module, i), menu.inputAmount(module, i),
                    ChemicalFactoryBehavior.TANK_CAPACITY);
                drawFluidGauge(graphics, leftPos + OUT_X + i * 5, topPos + y, TANK_W, TANK_H,
                    menu.outputFluid(module, i), menu.outputAmount(module, i),
                    ChemicalFactoryBehavior.TANK_CAPACITY);
            }

            int progressWidth = (int) Math.min(PROGRESS_W,
                (long) menu.moduleProgress(module) * PROGRESS_W
                    / Math.max(1, menu.moduleDuration(module)));
            if (progressWidth > 0) {
                blit(graphics, background, leftPos + PROGRESS_X, topPos + 29 + module * 22,
                    0, 216, progressWidth, PROGRESS_H);
            }
            drawInfoIcon(graphics, menu.moduleRunning(module) ? STAR_BLUE_SMALL : STAR_GREY_SMALL,
                leftPos + RECIPE_X + 5, topPos + RECIPE_Y + module * 22 + 5);
        }

        drawFluidGauge(graphics, leftPos + WATER_X, topPos + COOLANT_Y, COOLANT_W, COOLANT_H,
            menu.waterFluid(), menu.waterAmount(), ChemicalFactoryBehavior.COOLANT_CAPACITY);
        drawFluidGauge(graphics, leftPos + LPS_X, topPos + COOLANT_Y, COOLANT_W, COOLANT_H,
            menu.lpsFluid(), menu.lpsAmount(), ChemicalFactoryBehavior.COOLANT_CAPACITY);

        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 0, 116, 16, 68, menu.energy(),
            ChemicalFactoryBehavior.MAX_POWER);

        if (panel != null && panel.isOpen()) {
            if (panel.catalog() == null && menu.catalog() != null) {
                panel.setCatalog(menu.catalog());
                panel.setSelection(menu.selection(panel.module()));
            }
            panel.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (panel != null && panel.isOpen()) return;
        for (int module = 0; module < 4; module++) {
            for (int i = 0; i < 3; i++) {
                if (isHovering(IN_X + i * 5, TANK_Y + module * 22, TANK_W, TANK_H,
                    mouseX, mouseY)) {
                    tooltip(graphics, mouseX, mouseY,
                        tankLine(menu.inputFluid(module, i), menu.inputAmount(module, i)));
                }
                if (isHovering(OUT_X + i * 5, TANK_Y + module * 22, TANK_W, TANK_H,
                    mouseX, mouseY)) {
                    tooltip(graphics, mouseX, mouseY,
                        tankLine(menu.outputFluid(module, i), menu.outputAmount(module, i)));
                }
            }
            if (isHovering(RECIPE_X, RECIPE_Y + module * 22, RECIPE_SIZE, RECIPE_SIZE,
                mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.chemical_factory.module_recipe", module + 1, menu.moduleRecipeCount(module) == 0 ? 0 : menu.moduleRecipeIndex(module) + 1, menu.moduleRecipeCount(module)),
                    Component.translatable("gui.hbm1201machine.click_module_recipe_selector"),
                    Component.translatable("gui.hbm1201machine.pick_row_lock"));
            }
        }
        if (isHovering(WATER_X, COOLANT_Y, COOLANT_W, COOLANT_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.waterFluid(), menu.waterAmount()),
                Component.translatable("gui.hbm1201machine.chemical_factory.coolant_each"));
        }
        if (isHovering(LPS_X, COOLANT_Y, COOLANT_W, COOLANT_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.lpsFluid(), menu.lpsAmount()),
                Component.translatable("gui.hbm1201machine.chemical_factory.coolant_output"));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(ChemicalFactoryBehavior.MAX_POWER) + " FE"));
        }
        for (int module = 0; module < 4; module++) {
            if (isHovering(PROGRESS_X, 29 + module * 22, PROGRESS_W, PROGRESS_H,
                mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    Component.literal(menu.moduleProgress(module) + " / "
                        + Math.max(1, menu.moduleDuration(module)) + " t"));
            }
        }
    }

    private Component tankLine(@Nullable Fluid fluid, int amount) {
        String name = fluid == null ? "Empty"
            : new net.minecraftforge.fluids.FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + " " + amount + " mB");
    }
}
