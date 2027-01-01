package org.ffp.hbm1201machine.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.material.MoltenMaterial;
import com.fireflytech.core.api.material.MoltenMaterials;
import com.fireflytech.core.api.recipe.RecipeChoice;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.common.machine.behavior.CrucibleBehavior;
import org.ffp.hbm1201machine.common.menu.CrucibleMenu;
import org.ffp.hbm1201machine.common.network.RecipeCatalogRequestPacket;
import org.ffp.hbm1201resource.common.item.MaterialItemLookup;

import java.util.ArrayList;
import java.util.List;

/**
 * Crucible, old {@code gui_crucible.png} panel (176x214). The recipe button opens the full-screen
 * {@link CrucibleRecipeSelectorScreen}, the modern equivalent of {@code GUIScreenRecipeSelector}
 * (decision 1A).
 */
public class CrucibleScreen extends BaseScreen<CrucibleMenu> {

    private static final int PROGRESS_X = 126;
    private static final int PROGRESS_Y = 82;
    private static final int HEAT_Y = 91;
    private static final int BAR_W = 33;
    private static final int RECIPE_X = 106;
    private static final int RECIPE_Y = 80;
    private static final int GAUGE_W = 34;
    private static final int GAUGE_TOP = 97;
    private static final int GAUGE_H = 79;

    public CrucibleScreen(CrucibleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 214;
        this.background = MachineGuiTextures.CRUCIBLE;
    }

    @Override
    protected void init() {
        super.init();
        if (minecraft != null && minecraft.getConnection() != null) {
            Network.CHANNEL.sendToServer(new RecipeCatalogRequestPacket(menu.containerId));
        }
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int progress = menu.progress() * BAR_W / CrucibleBehavior.PROCESS_TIME;
        if (progress > 0) {
            blit(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y, 176, 0,
                progress, 5);
        }
        int heat = menu.heat() * BAR_W / CrucibleBehavior.MAX_HEAT;
        if (heat > 0) {
            blit(graphics, background, leftPos + PROGRESS_X, topPos + HEAT_Y, 176, 5, heat, 5);
        }

        // Old GUICrucible.drawStack: one textured segment per material, tinted by its molten colour.
        drawGauge(graphics, 17, menu.contentsWaste(), CrucibleBehavior.WASTE_CAPACITY);
        drawGauge(graphics, 62, menu.contentsRecipe(), CrucibleBehavior.RECIPE_CAPACITY);

        // Recipe button: opens the full-screen selector (old GUIScreenRecipeSelector).
        int recipe = menu.selectedRecipe();
        graphics.fill(leftPos + RECIPE_X, topPos + RECIPE_Y,
            leftPos + RECIPE_X + 18, topPos + RECIPE_Y + 18, 0x66000000);
        String label = recipe < 0 ? "-" : String.valueOf(recipe + 1);
        graphics.drawString(font, label, leftPos + RECIPE_X + 9 - font.width(label) / 2,
            topPos + RECIPE_Y + 5, 0xFFFFFF, false);
    }

    /**
     * Old {@code drawStack}: bottom-up segments of {@code GAUGE_H} pixels, each textured with the
     * gauge column at (176, 89 - segmentTop) and tinted with the material's molten colour, plus a
     * 30% white glow overlay. Additive materials use the alternate column at u=210.
     */
    private void drawGauge(GuiGraphics graphics, int x, List<MaterialStack> stacks, int capacity) {
        if (stacks.isEmpty() || capacity <= 0) return;
        int accumulated = 0;
        int total = 0;
        for (MaterialStack stack : stacks) {
            total += stack.amount();
            int top = Math.min(GAUGE_H, total * GAUGE_H / capacity);
            if (top <= accumulated) continue;

            MoltenMaterial material = MoltenMaterials.get(stack.material());
            int color = material == null ? 0xFFFFFF : material.moltenColor();
            int u = 176 + (material != null && material.isAdditive() ? 34 : 0);
            int v = 89 - top;
            int h = top - accumulated;
            int drawY = topPos + GAUGE_TOP - top;

            RenderSystem.setShaderColor(((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
            blit(graphics, background, leftPos + x, drawY, u, v, GAUGE_W, h);
            // Old glow pass: same quad at 30% white.
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.3F);
            blit(graphics, background, leftPos + x, drawY, u, v, GAUGE_W, h);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

            accumulated = top;
        }
    }

    /** Old {@code Mats.formatAmount}: beams/blocks/ingots/nuggets/quanta, Shift shows mB. */
    private static String formatAmount(int quanta, boolean shift) {
        if (shift) return (quanta * 2) + " mB";
        int blocks = quanta / 648;
        quanta %= 648;
        int ingots = quanta / 72;
        quanta %= 72;
        int nuggets = quanta / 8;
        int rest = quanta % 8;
        StringBuilder out = new StringBuilder();
        appendUnit(out, blocks, "gui.hbm1201machine.crucible.unit.block",
            "gui.hbm1201machine.crucible.unit.blocks");
        appendUnit(out, ingots, "gui.hbm1201machine.crucible.unit.ingot",
            "gui.hbm1201machine.crucible.unit.ingots");
        appendUnit(out, nuggets, "gui.hbm1201machine.crucible.unit.nugget",
            "gui.hbm1201machine.crucible.unit.nuggets");
        appendUnit(out, rest, "gui.hbm1201machine.crucible.unit.quantum",
            "gui.hbm1201machine.crucible.unit.quanta");
        return out.length() == 0 ? "0" : out.toString();
    }

    private static void appendUnit(StringBuilder out, int count, String singular, String plural) {
        if (count <= 0) return;
        if (out.length() > 0) out.append(' ');
        out.append(Component.translatable(count == 1 ? singular : plural, count).getString());
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        // Old GUICrucible tooltip rects: bars 125/81 and 125/90 (34x7), gauges 16/17 and 61/17.
        if (isHovering(125, 81, 34, 7, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                String.format("%,d / %,d TU", menu.progress(), CrucibleBehavior.PROCESS_TIME)));
        }
        if (isHovering(125, 90, 34, 7, mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>(2);
            lines.add(Component.literal(
                String.format("%,d / %,d TU", menu.heat(), CrucibleBehavior.MAX_HEAT)));
            if (menu.heat() < CrucibleBehavior.MAX_HEAT / 2) {
                lines.add(Component.translatable("gui.hbm1201machine.crucible.too_cold"));
            }
            graphics.renderTooltip(font, lines, java.util.Optional.empty(), mouseX, mouseY);
        }
        // The 3x3 grid is the smelting input (slots 1..9; slot 0 is the hidden scrap slot).
        if (isHovering(107, 18, 54, 54, mouseX, mouseY)) {
            int col = (int) ((mouseX - leftPos - 107) / 18);
            int row = (int) ((mouseY - topPos - 18) / 18);
            if (col >= 0 && col < 3 && row >= 0 && row < 3) {
                int slot = 1 + col + row * 3;
                if (slot < menu.slots.size() && !menu.slots.get(slot).hasItem()) {
                    tooltip(graphics, mouseX, mouseY,
                        Component.translatable("gui.hbm1201machine.crucible.input_hint"));
                }
            }
        }
        if (isHovering(16, 17, 36, 80, mouseX, mouseY)) {
            gaugeTooltip(graphics, mouseX, mouseY, menu.contentsWaste());
        }
        if (isHovering(61, 17, 36, 80, mouseX, mouseY)) {
            gaugeTooltip(graphics, mouseX, mouseY, menu.contentsRecipe());
        }
        if (isHovering(RECIPE_X, RECIPE_Y, 18, 18, mouseX, mouseY)) {
            graphics.renderTooltip(font, recipeTooltip(), java.util.Optional.empty(), mouseX, mouseY);
        }
    }

    /** Old drawStackInfo: one line per material, Shift shows the exact mB. */
    private void gaugeTooltip(GuiGraphics graphics, int mouseX, int mouseY,
                              List<MaterialStack> stacks) {
        List<Component> lines = new ArrayList<>();
        if (stacks.isEmpty()) {
            lines.add(Component.translatable("gui.hbm1201machine.empty").withStyle(net.minecraft.ChatFormatting.RED));
        } else {
            boolean shift = hasShiftDown();
            for (MaterialStack stack : stacks) {
                String name = MaterialItemLookup.display(stack.material()).getString();
                lines.add(Component.literal("§e" + name + ": §f"
                    + formatAmount(stack.amount(), shift)));
            }
        }
        graphics.renderTooltip(font, lines, java.util.Optional.empty(), mouseX, mouseY);
    }

    /** Selection line plus the alloy recipes the current contents can make (F9 preview). */
    private List<Component> recipeTooltip() {
        List<Component> lines = new ArrayList<>(4);
        int selected = menu.selectedRecipe();
        lines.add(Component.translatable("gui.hbm1201machine.crucible.recipe",
            selected < 0 ? "-" : String.valueOf(selected + 1), menu.recipeCount()));

        List<String> ready = new ArrayList<>();
        List<ResourceLocation> craftable = menu.craftableRecipes();
        for (ResourceLocation id : craftable) {
            String label = id.getPath();
            if (menu.catalog() != null) {
                for (RecipeChoice choice : menu.catalog().choices()) {
                    if (choice.id().equals(id)) {
                        label = choice.label();
                        break;
                    }
                }
            }
            ready.add(label);
            if (ready.size() >= 6) break;
        }
        if (ready.isEmpty()) {
            lines.add(Component.translatable("gui.hbm1201machine.crucible.no_ready_recipe"));
        } else {
            lines.add(Component.translatable("gui.hbm1201machine.crucible.ready_recipes"));
            for (String label : ready) lines.add(Component.literal("§a" + label));
            if (craftable.size() > ready.size()) lines.add(Component.literal("§8…"));
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(RECIPE_X, RECIPE_Y, 18, 18, mouseX, mouseY)) {
            playButtonClick();
            if (minecraft != null) {
                minecraft.setScreen(new CrucibleRecipeSelectorScreen(this, menu));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
