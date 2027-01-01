package com.fireflytech.core.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.FireFlyTechCore;
import com.fireflytech.core.common.menu.BaseMenu;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Base screen for all HBM GUIs. Client-only, lives in the {@code client} package.
 *
 * <p>It reproduces the old 1.7.10 {@code GuiInfoContainer} conventions: the panel is a plain
 * 256x256 texture blitted at {@code (leftPos, topPos)}, the title is centred at {@code y=6} in the
 * vanilla label colour, and {@code container.inventory} sits at {@code (8, imageHeight - 94)}.
 * The utility sheet, gauges and fluid icons are the original HBM assets (GPL-3.0), imported
 * unchanged into {@code fireflytechcore}; machine-specific backgrounds stay in the machine module.
 *
 * <p>Content modules set {@link #background} in their constructor and override
 * {@link #renderPanel(GuiGraphics, float, int, int)} for gauges/indicators and
 * {@link #renderTooltips(GuiGraphics, int, int)} for hover text.
 */
public abstract class BaseScreen<T extends BaseMenu> extends AbstractContainerScreen<T> {

    /** Old {@code gui_utility.png} icon sheet (info / warning / star icons). */
    public static final ResourceLocation GUI_UTILITY =
        new ResourceLocation(FireFlyTechCore.MODID, "textures/gui/gui_utility.png");

    // Icon types from GuiInfoContainer#drawInfoPanel.
    public static final int INFO_BLUE_SMALL = 0;
    public static final int INFO_GREEN_SMALL = 1;
    public static final int INFO_BLUE_LARGE = 2;
    public static final int INFO_GREEN_LARGE = 3;
    public static final int WARN_RED_SMALL = 4;
    public static final int WARN_YELLOW_SMALL = 5;
    public static final int WARN_RED_LARGE = 6;
    public static final int WARN_YELLOW_LARGE = 7;
    public static final int STAR_BLUE_SMALL = 8;
    public static final int STAR_GREY_SMALL = 9;
    public static final int STAR_BLUE_LARGE = 10;
    public static final int STAR_GREY_LARGE = 11;

    /** 256x256 old-sheet background; {@code null} falls back to a flat panel. */
    @Nullable
    protected ResourceLocation background;

    public BaseScreen(T menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (background != null) {
            graphics.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        } else {
            graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF101010);
            graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFF303030);
        }
        renderPanel(graphics, partialTick, mouseX, mouseY);
    }

    /** Machine-specific gauges/indicators, drawn over the background. */
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
    }

    /** Old label layout: centred title at y=6, "Inventory" above the player slots. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8, imageHeight - 94, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltips(graphics, mouseX, mouseY);
    }

    /** Hover text; called after the whole panel has rendered. */
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    // --- old GUI primitives --------------------------------------------------------------------

    /** Blit from a 256x256 sheet (all old HBM GUI textures are 256x256). */
    protected void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, int u, int v, int width, int height) {
        graphics.blit(texture, x, y, u, v, width, height);
    }

    /** Cache of fluid -> old GUI icon; unknown/modded fluids fall back to the water icon. */
    private static final java.util.Map<Fluid, ResourceLocation> FLUID_ICONS = new java.util.HashMap<>();

    /** Fluid icon resource used by the old {@code FluidTank#renderTank} tiling. */
    @Nullable
    protected static ResourceLocation fluidIcon(@Nullable Fluid fluid) {
        if (fluid == null) return null;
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

    /**
     * Vertical fluid gauge, bottom-up, tiling the old 16x16 fluid icon like
     * {@code FluidTank#renderTank} did. {@code x,y} is the TOP-left corner.
     */
    protected void drawFluidGauge(GuiGraphics graphics, int x, int y, int width, int height,
                                  Fluid fluid, long amount, long capacity) {
        if (capacity <= 0 || amount <= 0 || width <= 0 || height <= 0) return;
        int fill = (int) Math.min(height, Math.round((double) amount * height / capacity));
        if (fill <= 0) return;

        ResourceLocation icon = fluidIcon(fluid);
        if (icon == null) return;
        int top = y + height - fill;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int tileY = y + height; tileY > top; ) {
            int tileHeight = Math.min(16, tileY - top);
            tileY -= tileHeight;
            int vOffset = 16 - tileHeight; // show the bottom slice of the icon
            for (int tileX = x; tileX < x + width; ) {
                int tileWidth = Math.min(16, x + width - tileX);
                graphics.blit(icon, tileX, tileY, tileWidth, tileHeight,
                    0, vOffset, tileWidth, tileHeight, 16, 16);
                tileX += tileWidth;
            }
        }
        // Flush while blending is still enabled: GuiGraphics batches by render type, so disabling
        // before the batch is drawn would make the water icon opaque.
        graphics.flush();
        RenderSystem.disableBlend();
    }

    /**
     * Vertical gauge cut from an old GUI sheet, bottom-anchored (the old 1.7.10 fill convention).
     * The source rectangle is {@code sourceWidth x sourceHeight} at {@code (u,v)}; a short strip
     * (heat bars are ~5 px tall) is tiled, a tall fill (battery, 52x52) is cropped once.
     * {@code x,yTop} is the TOP-left corner of the destination.
     */
    protected void drawSheetGauge(GuiGraphics graphics, ResourceLocation texture,
                                  int x, int yTop, int width, int height,
                                  int u, int v, int sourceWidth, int sourceHeight,
                                  long stored, long capacity) {
        if (capacity <= 0 || stored <= 0 || width <= 0 || height <= 0) return;
        int fill = (int) Math.min(height, Math.round((double) stored * height / capacity));
        if (fill <= 0) return;

        if (sourceHeight >= height) {
            // One crop: show the bottom `fill` rows of the source fill.
            graphics.blit(texture, x, yTop + height - fill, width, fill,
                u, v + sourceHeight - fill, Math.min(sourceWidth, width), fill, 256, 256);
            return;
        }
        // Short strip (e.g. the old 5 px heat bar): tile bottom-up, cropping the strip width.
        int stripWidth = Math.min(sourceWidth, width);
        for (int offset = 0; offset < fill; offset += sourceHeight) {
            int strip = Math.min(sourceHeight, fill - offset);
            int stripY = yTop + height - offset - strip;
            graphics.blit(texture, x, stripY, stripWidth, strip,
                u, v + sourceHeight - strip, stripWidth, strip, 256, 256);
        }
    }

    /**
     * Routes a key press to the focused text field. While a field is focused the key is consumed
     * even when {@link EditBox#keyPressed} returns false (printable characters are inserted in
     * {@code charTyped}), so the vanilla inventory key (E) does not close the screen mid-typing.
     * Escape is intentionally left to {@link #keyPressed} so it still closes the GUI.
     *
     * @return true when the caller should stop processing the key
     */
    protected boolean handleFieldKey(int keyCode, int scanCode, int modifiers,
                                     EditBox[] fields) {
        if (keyCode == 256) return false;
        // Esc is the only close key on config screens: the vanilla inventory key would end the
        // screen as soon as the player types the letter "e".
        if (minecraft != null && minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            return true;
        }
        boolean editing = false;
        for (EditBox box : fields) {
            if (box == null || !box.isFocused()) continue;
            editing = true;
            if (box.keyPressed(keyCode, scanCode, modifiers)) return true;
        }
        return editing;
    }

    /** Old GUI click sound used by the manual hit-box buttons. */
    protected void playButtonClick() {
        Minecraft.getInstance().getSoundManager().play(
            SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Old {@code GuiInfoContainer#drawInfoPanel} icon; size depends on the icon type. */
    protected void drawInfoIcon(GuiGraphics graphics, int type, int x, int y) {
        int size = infoIconSize(type);
        int u;
        int v;
        switch (type) {
            case INFO_BLUE_SMALL -> { u = 0; v = 0; }
            case INFO_GREEN_SMALL -> { u = 0; v = 8; }
            case INFO_BLUE_LARGE -> { u = 8; v = 0; }
            case INFO_GREEN_LARGE -> { u = 24; v = 0; }
            case WARN_RED_SMALL -> { u = 0; v = 16; }
            case WARN_YELLOW_SMALL -> { u = 0; v = 24; }
            case WARN_RED_LARGE -> { u = 8; v = 16; }
            case WARN_YELLOW_LARGE -> { u = 24; v = 16; }
            case STAR_BLUE_SMALL -> { u = 0; v = 32; }
            case STAR_GREY_SMALL -> { u = 0; v = 40; }
            case STAR_BLUE_LARGE -> { u = 8; v = 32; }
            case STAR_GREY_LARGE -> { u = 24; v = 32; }
            default -> { return; }
        }
        graphics.blit(GUI_UTILITY, x, y, u, v, size, size);
    }

    protected static int infoIconSize(int type) {
        return switch (type) {
            case INFO_BLUE_LARGE, INFO_GREEN_LARGE, WARN_RED_LARGE, WARN_YELLOW_LARGE,
                 STAR_BLUE_LARGE, STAR_GREY_LARGE -> 16;
            default -> 8;
        };
    }

    /** Standard dark tooltip (vanilla style; the old custom tooltip is a later refinement). */
    protected void tooltip(GuiGraphics graphics, int mouseX, int mouseY, Component... lines) {
        graphics.renderTooltip(font, List.of(lines), Optional.empty(), mouseX, mouseY);
    }
}
