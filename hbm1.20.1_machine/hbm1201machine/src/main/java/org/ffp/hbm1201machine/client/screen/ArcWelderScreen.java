package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.ArcWelderBehavior;
import org.ffp.hbm1201machine.common.menu.ArcWelderMenu;

/** Arc welder, old {@code gui_arc_welder.png} panel (176x204). */
public class ArcWelderScreen extends BaseScreen<ArcWelderMenu> {

    public ArcWelderScreen(ArcWelderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.ARC_WELDER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long power = menu.power();
        if (power > 0) {
            int p = (int) Math.min(52L, power * 52L / ArcWelderBehavior.CAPACITY);
            blit(graphics, background, leftPos + 152, topPos + 70 - p, 176, 52 - p, 16, p);
        }
        int progress = menu.progress() * 33 / menu.processTime();
        if (progress > 0) {
            blit(graphics, background, leftPos + 72, topPos + 37, 192, 0, Math.min(33, progress), 14);
        }
        drawFluidGauge(graphics, leftPos + 35, topPos + 63, 34, 16,
            menu.fluid(), menu.amount(), ArcWelderBehavior.TANK_CAPACITY);

        // Diagnostic status line (CMD-193): tells the player why the machine is not running.
        Component text = switch (menu.status()) {
            case ArcWelderBehavior.STATUS_RUNNING -> Component.empty();
            case ArcWelderBehavior.STATUS_NO_RECIPE -> Component.translatable("gui.hbm1201machine.arc_welder.no_matching_recipe");
            case ArcWelderBehavior.STATUS_NO_FLUID -> Component.translatable("gui.hbm1201machine.arc_welder.missing_fluid");
            case ArcWelderBehavior.STATUS_OUTPUT_BLOCKED -> Component.translatable("gui.hbm1201machine.arc_welder.output_blocked");
            case ArcWelderBehavior.STATUS_NO_ENERGY -> Component.translatable("gui.hbm1201machine.arc_welder.not_enough_fe");
            default -> Component.translatable("gui.hbm1201machine.arc_welder.insert_items");
        };
        if (!text.getString().isEmpty()) {
            int color = menu.status() >= ArcWelderBehavior.STATUS_NO_RECIPE ? 0xB00000 : 0x404040;
            graphics.drawString(font, text, leftPos + 8, topPos + 96, color, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2 - 18, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8, imageHeight - 94,
            0x404040, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(152, 18, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.power() + " / " + ArcWelderBehavior.CAPACITY + " FE"));
        }
        if (isHovering(35, 63, 34, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                (menu.fluid() == null ? "Empty" : menu.fluid().getFluidType().getDescription().getString())
                    + ": " + menu.amount() + " / " + ArcWelderBehavior.TANK_CAPACITY + " mB"));
        }
        if (isHovering(72, 37, 33, 14, mouseX, mouseY)) {
            java.util.List<Component> lines = new java.util.ArrayList<>();
            lines.add(Component.literal(
                "Progress: " + menu.progress() + " / " + menu.processTime()
                    + "  |  " + menu.consumption() + " FE/t"));
            lines.add(Component.translatable("gui.hbm1201machine.arc_welder.loaded", menu.recipeCount()));
            appendNearestRecipe(lines);
            tooltip(graphics, mouseX, mouseY, lines.toArray(new Component[0]));
        }
    }

    /**
     * IE-style recipe helper (CMD-195): show the requirements of the recipe that is closest to
     * the current inputs, marking each ingredient OK / missing. Uses the client recipe manager
     * (recipes are synced) and the menu's input slots, so no custom packet is needed.
     */
    private void appendNearestRecipe(java.util.List<Component> lines) {
        if (minecraft == null || minecraft.level == null) return;
        java.util.List<org.ffp.hbm1201machine.common.recipe.ArcWelderRecipe> recipes =
            new java.util.ArrayList<>(minecraft.level.getRecipeManager()
                .getAllRecipesFor(org.ffp.hbm1201machine.common.init.ModRecipeTypes.ARC_WELDER.get()));
        if (recipes.isEmpty()) return;

        org.ffp.hbm1201machine.common.recipe.ArcWelderRecipe best = null;
        int bestScore = -1;
        for (org.ffp.hbm1201machine.common.recipe.ArcWelderRecipe recipe : recipes) {
            int score = 0;
            for (org.ffp.hbm1201machine.common.recipe.ArcWelderRecipe.IngredientSpec spec
                    : recipe.inputs()) {
                if (available(spec.ingredient()) >= spec.count()) score++;
            }
            if (score > bestScore) {
                best = recipe;
                bestScore = score;
            }
        }
        if (best == null) return;

        lines.add(Component.translatable("gui.hbm1201machine.arc_welder.nearest", best.getId()));
        for (org.ffp.hbm1201machine.common.recipe.ArcWelderRecipe.IngredientSpec spec
                : best.inputs()) {
            int have = available(spec.ingredient());
            String id = spec.ingredient().getItems().length == 0 ? "?"
                : net.minecraft.core.registries.BuiltInRegistries.ITEM
                    .getKey(spec.ingredient().getItems()[0].getItem()).toString();
            lines.add(Component.translatable(have >= spec.count() ? "gui.hbm1201machine.arc_welder.ok" : "gui.hbm1201machine.arc_welder.missing", id, spec.count(), have));
        }
        lines.add(Component.translatable("gui.hbm1201machine.arc_welder.result", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(best.output().getItem())));
    }

    private int available(net.minecraft.world.item.crafting.Ingredient ingredient) {
        int total = 0;
        for (int slot = 0; slot < 3; slot++) {
            net.minecraft.world.item.ItemStack stack = menu.inputStack(slot);
            if (!stack.isEmpty() && ingredient.test(stack)) total += stack.getCount();
        }
        return total;
    }
}
