package org.ffp.hbm1201machine.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.client.screen.widget.RecipeSelectionPanel;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.common.machine.behavior.AssemblyMachineBehavior;
import org.ffp.hbm1201machine.common.menu.AssemblyMachineMenu;
import org.ffp.hbm1201machine.common.network.RecipeCatalogRequestPacket;
import org.ffp.hbm1201machine.common.network.RecipeSelectPacket;
import org.jetbrains.annotations.Nullable;

/**
 * Assembly machine, old {@code gui_assembler.png} panel (176x256): two horizontal 4,000 mB tanks,
 * a 61 px energy bar, a 70 px progress bar and the recipe selector. The selector opens the shared
 * searchable {@link RecipeSelectionPanel} (分析/229 后续), like the chemical plant.
 */
public class AssemblyMachineScreen extends BaseScreen<AssemblyMachineMenu> {

    @Nullable private RecipeSelectionPanel panel;

    public AssemblyMachineScreen(AssemblyMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
        this.background = MachineGuiTextures.ASSEMBLY_MACHINE;
    }

    @Override
    protected void init() {
        super.init();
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
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long power = menu.power();
        long capacity = Math.max(1L, menu.displayedCapacity());
        if (power > 0) {
            int fill = (int) Math.min(61L, power * 61L / capacity);
            blit(graphics, background, leftPos + 152, topPos + 79 - fill,
                176, 61 - fill, 16, fill);
        }

        int width = menu.progress() <= 0 ? 0
            : (int) Math.ceil(70.0D * menu.progress() / menu.duration());
        if (width > 0) {
            blit(graphics, background, leftPos + 62, topPos + 126, 176, 61,
                Math.min(70, width), 16);
        }

        // Old FluidTank#renderTank draws upward from y=115, i.e. the strip occupies 99..115.
        drawTank(graphics, 8, 99, menu.inputFluid(), menu.inputAmount());
        drawTank(graphics, 80, 99, menu.outputFluid(), menu.outputAmount());

        // Old selector knob at (7,125): show the selected recipe's output there.
        ItemStack result = menu.selectedResult();
        if (result != null && !result.isEmpty()) {
            graphics.renderItem(result, leftPos + 8, topPos + 126);
        }

        graphics.drawString(font, statusText(), leftPos + 62, topPos + 144,
            statusColor(), false);

        if (panel != null && panel.isOpen()) {
            if (panel.catalog() == null && menu.catalog() != null) {
                panel.setCatalog(menu.catalog());
                panel.setSelection(menu.selection());
            }
            panel.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    private Component statusText() {
        return switch (menu.status()) {
            case AssemblyMachineBehavior.STATUS_RUNNING -> Component.translatable("gui.hbm1201machine.status.running");
            case AssemblyMachineBehavior.STATUS_MISSING_INPUT -> Component.translatable("gui.hbm1201machine.status.missing_input");
            case AssemblyMachineBehavior.STATUS_OUTPUT_BLOCKED -> Component.translatable("gui.hbm1201machine.status.output_blocked");
            case AssemblyMachineBehavior.STATUS_NO_ENERGY -> Component.translatable("gui.hbm1201machine.status.no_energy");
            default -> Component.translatable("gui.hbm1201machine.status.idle");
        };
    }

    private int statusColor() {
        return switch (menu.status()) {
            case AssemblyMachineBehavior.STATUS_RUNNING -> 0x00A000;
            case AssemblyMachineBehavior.STATUS_MISSING_INPUT,
                 AssemblyMachineBehavior.STATUS_OUTPUT_BLOCKED,
                 AssemblyMachineBehavior.STATUS_NO_ENERGY -> 0xA00000;
            default -> 0x404040;
        };
    }

    /** Old FluidTank#renderTank horizontal strip: tile the 16x16 fluid icon across the gauge. */
    private void drawTank(GuiGraphics graphics, int x, int y, @Nullable Fluid fluid, int amount) {
        if (fluid == null || amount <= 0) return;
        ResourceLocation icon = fluidIcon(fluid);
        if (icon == null) return;
        int width = (int) Math.min(52L, (long) amount * 52L / AssemblyMachineBehavior.TANK_CAPACITY);
        if (width <= 0) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int offset = 0; offset < width; offset += 16) {
            int tile = Math.min(16, width - offset);
            graphics.blit(icon, leftPos + x + offset, topPos + y, tile, 16,
                0, 0, tile, 16, 16, 16);
        }
        graphics.flush();
        RenderSystem.disableBlend();
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (panel != null && panel.isOpen()) return; // the panel renders its own row tooltip
        if (isHovering(152, 18, 16, 61, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.power() + " / " + menu.displayedCapacity() + " FE"));
        }
        if (isHovering(8, 99, 52, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankTooltip(menu.inputFluid(), menu.inputAmount()));
        }
        if (isHovering(80, 99, 52, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankTooltip(menu.outputFluid(), menu.outputAmount()));
        }
        if (isHovering(62, 126, 70, 16, mouseX, mouseY)
            || isHovering(62, 144, 80, 9, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.assembly.status", statusText().getString()),
                Component.translatable("gui.hbm1201machine.assembly.progress", menu.progress(), menu.duration()));
        }
        if (isHovering(7, 121, 18, 18, mouseX, mouseY)) {
            int index = menu.recipeIndex();
            Component recipeLine = index < 0
                ? Component.translatable("gui.hbm1201machine.no_recipe_selected")
                : Component.translatable("gui.hbm1201machine.assembly.recipe", index + 1, menu.recipeCount());
            Component hint = Component.translatable(index < 0
                ? "gui.hbm1201machine.assembly.put_or_choose"
                : "gui.hbm1201machine.assembly.click_selector");
            ItemStack result = menu.selectedResult();
            if (result != null && !result.isEmpty()) {
                tooltip(graphics, mouseX, mouseY, result.getHoverName(), recipeLine, hint);
            } else {
                tooltip(graphics, mouseX, mouseY, recipeLine, hint);
            }
        }
    }

    private Component tankTooltip(@Nullable Fluid fluid, int amount) {
        String name = fluid == null ? "empty"
            : Component.translatable(fluid.getFluidType().getDescriptionId()).getString();
        return Component.literal(name + ": " + amount + " / "
            + AssemblyMachineBehavior.TANK_CAPACITY + " mB");
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (panel != null && panel.isOpen()) {
            if (panel.mouseClicked(mouseX, mouseY, button)) return true;
            panel.close();
            return true;
        }
        if (button == 0 && isHovering(7, 121, 18, 18, mouseX, mouseY)) {
            playButtonClick();
            if (panel != null) panel.open(menu.catalog(), menu.selection(), 0);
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
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
