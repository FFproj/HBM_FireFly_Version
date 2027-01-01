package org.ffp.hbm1201machine.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.api.material.MoltenMaterials;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.ElectrolyserBehavior;
import org.ffp.hbm1201machine.common.menu.ElectrolyserMetalMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Electrolyser metal mode, old {@code gui_electrolyser_metal.png} 210x204.
 *
 * <p>Layout from {@code GUIElectrolyserMetal}: acid tank at (36,18) 16x52, two molten buffers at
 * (58,18) and (96,18) 34x42 (bottom-up, tinted with the material colour), energy at (186,18)
 * 16x89, progress bar bottom at y=71 (22x26 at x=7), power lamp at (190,4) and the mode tab at
 * (8,82) 54x12.</p>
 */
public class ElectrolyserMetalScreen extends BaseScreen<ElectrolyserMetalMenu> {

    private static final int ACID_X = 36;
    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    private static final int LEFT_X = 58;
    private static final int RIGHT_X = 96;
    private static final int BUFFER_H = 42;

    private static final int ENERGY_X = 186;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 89;

    private static final int PROGRESS_X = 7;
    private static final int PROGRESS_TOP = 45;
    private static final int PROGRESS_W = 22;
    private static final int PROGRESS_H = 26;

    /** Old tab rect: (8,82) 54x12. */
    private static final int TAB_X = 8;
    private static final int TAB_Y = 82;
    private static final int TAB_W = 54;
    private static final int TAB_H = 12;

    public ElectrolyserMetalScreen(ElectrolyserMetalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 210;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.ELECTROLYSER_METAL;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + ACID_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.acidFluid(), menu.acidAmount(), ElectrolyserBehavior.TANK_CAPACITY);

        drawMolten(graphics, LEFT_X, menu.leftMaterial(), menu.leftAmount());
        drawMolten(graphics, RIGHT_X, menu.rightMaterial(), menu.rightAmount());

        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 210, 0, 16, 89, menu.energy(), ElectrolyserBehavior.MAX_POWER);
        drawSheetGauge(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_TOP,
            PROGRESS_W, PROGRESS_H, 226, 0, 22, 26,
            menu.progress(), Math.max(1, menu.duration()));

        if (menu.energy() >= menu.usage()) {
            blit(graphics, background, leftPos + 190, topPos + 4, 226, 25, 9, 12);
        }
    }

    /** Old molten buffer: bottom-up crop of the gauge column at (210, 131 - fill), tinted. */
    private void drawMolten(GuiGraphics graphics, int x, @Nullable ResourceLocation material, int amount) {
        if (material == null || amount <= 0) return;
        int fill = Math.min(BUFFER_H, amount * BUFFER_H / ElectrolyserBehavior.MAX_MATERIAL);
        if (fill <= 0) return;
        int color = MoltenMaterials.colorOf(material);
        RenderSystem.setShaderColor(((color >> 16) & 0xFF) / 255.0F,
            ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
        blit(graphics, background, leftPos + x, topPos + TANK_Y + BUFFER_H - fill,
            210, 131 - fill, 34, fill);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0
            && mouseX >= leftPos + TAB_X && mouseX < leftPos + TAB_X + TAB_W
            && mouseY >= topPos + TAB_Y && mouseY < topPos + TAB_Y + TAB_H
            && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ACID_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.acidFluid(), menu.acidAmount(), ElectrolyserBehavior.TANK_CAPACITY));
        }
        if (isHovering(LEFT_X, TANK_Y, 34, BUFFER_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, bufferLine(menu.leftMaterial(), menu.leftAmount()));
        }
        if (isHovering(RIGHT_X, TANK_Y, 34, BUFFER_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, bufferLine(menu.rightMaterial(), menu.rightAmount()));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(ElectrolyserBehavior.MAX_POWER) + " FE"),
                Component.translatable("gui.hbm1201machine.usage_fe_op", UnitFormat.fe(menu.usage())));
        }
        if (isHovering(PROGRESS_X, PROGRESS_TOP, PROGRESS_W, PROGRESS_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.progress() + " / " + menu.duration() + " t"));
        }
        if (isHovering(TAB_X, TAB_Y, TAB_W, TAB_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.electrolyser_metal.switch_fluid"));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity));
    }

    private static Component bufferLine(@Nullable ResourceLocation material, int amount) {
        if (material == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        return Component.literal(displayName(material) + ": " + formatAmount(amount));
    }

    private static String displayName(ResourceLocation id) {
        String path = id.getPath().replace('_', ' ');
        return Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }

    /** Old {@code Mats.formatAmount}: blocks / ingots / nuggets / quanta. */
    private static String formatAmount(int quanta) {
        int blocks = quanta / 648;
        quanta %= 648;
        int ingots = quanta / 72;
        quanta %= 72;
        int nuggets = quanta / 8;
        quanta %= 8;
        StringBuilder out = new StringBuilder();
        appendUnit(out, blocks, "block", "blocks");
        appendUnit(out, ingots, "ingot", "ingots");
        appendUnit(out, nuggets, "nugget", "nuggets");
        appendUnit(out, quanta, "quanta", "quanta");
        return out.length() == 0 ? "0" : out.toString();
    }

    private static void appendUnit(StringBuilder out, int count, String singular, String plural) {
        if (count <= 0) return;
        if (out.length() > 0) out.append(' ');
        out.append(count).append(' ').append(count == 1 ? singular : plural);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2 - 16, 7, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
