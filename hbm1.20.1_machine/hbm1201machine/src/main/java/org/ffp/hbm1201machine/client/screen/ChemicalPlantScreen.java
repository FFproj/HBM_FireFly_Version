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
import org.ffp.hbm1201machine.common.machine.behavior.ChemicalPlantBehavior;
import org.ffp.hbm1201machine.common.menu.ChemicalPlantMenu;
import org.ffp.hbm1201machine.common.network.RecipeCatalogRequestPacket;
import org.ffp.hbm1201machine.common.network.RecipeSelectPacket;
import org.jetbrains.annotations.Nullable;

/** Chemical plant, old {@code gui_chemplant.png} 176x256. */
public class ChemicalPlantScreen extends BaseScreen<ChemicalPlantMenu> {

    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 34;
    private static final int IN_X = 8;
    private static final int OUT_X = 80;

    private static final int ENERGY_X = 152;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 61;

    private static final int PROGRESS_X = 62;
    private static final int PROGRESS_Y = 126;
    private static final int PROGRESS_W = 70;
    private static final int PROGRESS_H = 16;

    private static final int RECIPE_X = 7;
    private static final int RECIPE_Y = 125;
    private static final int RECIPE_W = 12;
    private static final int RECIPE_H = 12;

    @Nullable private RecipeSelectionPanel panel;

    public ChemicalPlantScreen(ChemicalPlantMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
        this.background = MachineGuiTextures.CHEMICAL_PLANT;
    }

    @Override
    protected void init() {
        super.init();
        // Catalog is requested once per screen open, never per tick.
        if (minecraft != null && minecraft.getConnection() != null) {
            Network.CHANNEL.sendToServer(new RecipeCatalogRequestPacket(menu.containerId));
        }
        panel = new RecipeSelectionPanel(font, leftPos + 4, topPos + 24, 168, 136);
        panel.setOnSelect(id -> Network.CHANNEL.sendToServer(
            new RecipeSelectPacket(menu.containerId, 0, id, RecipeSelectionMode.LOCKED)));
        panel.setOnAuto(() -> Network.CHANNEL.sendToServer(
            new RecipeSelectPacket(menu.containerId, 0, null, RecipeSelectionMode.FIRST_MATCH)));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (panel != null && panel.isOpen()) {
            if (panel.mouseClicked(mouseX, mouseY, button)) return true;
            panel.close();
            return true;
        }
        if (button == 0 && isHovering(RECIPE_X, RECIPE_Y, RECIPE_W, RECIPE_H, mouseX, mouseY)) {
            playButtonClick();
            if (panel != null) {
                panel.open(menu.catalog(), menu.selection(), 0);
            }
            return true;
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
        for (int i = 0; i < 3; i++) {
            drawFluidGauge(graphics, leftPos + IN_X + i * 18, topPos + TANK_Y, TANK_W, TANK_H,
                menu.inputFluid(i), menu.inputAmount(i), ChemicalPlantBehavior.TANK_CAPACITY);
            drawFluidGauge(graphics, leftPos + OUT_X + i * 18, topPos + TANK_Y, TANK_W, TANK_H,
                menu.outputFluid(i), menu.outputAmount(i), ChemicalPlantBehavior.TANK_CAPACITY);
        }

        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 176, 0, 16, 61, menu.energy(),
            beMaxEnergy());

        int duration = Math.max(1, menu.duration());
        int progressWidth = (int) Math.min(PROGRESS_W,
            (long) menu.progress() * PROGRESS_W / duration);
        if (progressWidth > 0) {
            blit(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
                176, 61, progressWidth, PROGRESS_H);
        }

        // Recipe selector: the old sheet has no generic icon for data-driven recipes, so use the
        // shared small star and tint it green while the machine is running.
        drawInfoIcon(graphics, menu.isRunning() ? STAR_BLUE_SMALL : STAR_GREY_SMALL,
            leftPos + RECIPE_X + 2, topPos + RECIPE_Y + 2);

        if (panel != null && panel.isOpen()) {
            if (panel.catalog() == null && menu.catalog() != null) {
                panel.setCatalog(menu.catalog());
                panel.setSelection(menu.selection());
            }
            panel.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    private long beMaxEnergy() {
        return ChemicalPlantBehavior.MAX_POWER;
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (panel != null && panel.isOpen()) return; // panel renders its own row tooltip
        for (int i = 0; i < 3; i++) {
            if (isHovering(IN_X + i * 18, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    tankLine(menu.inputFluid(i), menu.inputAmount(i)));
            }
            if (isHovering(OUT_X + i * 18, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    tankLine(menu.outputFluid(i), menu.outputAmount(i)));
            }
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(ChemicalPlantBehavior.MAX_POWER) + " FE"),
                Component.translatable("gui.hbm1201machine.usage_fe_t", UnitFormat.fe(menu.usage())));
        }
        if (isHovering(PROGRESS_X, PROGRESS_Y, PROGRESS_W, PROGRESS_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(menu.progress() + " / " + Math.max(1, menu.duration()) + " t"));
        }
        if (isHovering(RECIPE_X, RECIPE_Y, RECIPE_W, RECIPE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.chemical_plant.recipe", menu.recipeCount() == 0 ? 0 : menu.recipeIndex() + 1, menu.recipeCount()),
                Component.translatable("gui.hbm1201machine.click_recipe_selector"),
                Component.translatable("gui.hbm1201machine.pick_row_lock"));
        }
        // The old FluidTank slots are visible on the sheet but intentionally inactive for now.
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 6; col++) {
                int x = col < 3 ? IN_X + col * 18 : OUT_X + (col - 3) * 18;
                int y = row == 0 ? 54 : 72;
                if (isHovering(x, y, 16, 16, mouseX, mouseY)) {
                    tooltip(graphics, mouseX, mouseY,
                        Component.translatable("gui.hbm1201machine.chemical_plant.container_inactive"),
                        Component.translatable("gui.hbm1201machine.chemical_plant.feed_tanks"));
                }
            }
        }
    }

    private Component tankLine(@Nullable Fluid fluid, int amount) {
        String name = fluid == null ? "Empty"
            : new net.minecraftforge.fluids.FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + " " + amount + " / "
            + ChemicalPlantBehavior.TANK_CAPACITY + " mB");
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
