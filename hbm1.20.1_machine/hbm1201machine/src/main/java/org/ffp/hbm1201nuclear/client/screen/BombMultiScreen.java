package org.ffp.hbm1201nuclear.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201nuclear.common.bomb.MultiBombBlast;
import org.ffp.hbm1201nuclear.common.menu.BombMultiMenu;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code GUIBombMulti} (176x166).
 *
 * <p>The indicator at (124, 34) shows the shared effect when both modifier slots match, or the
 * "mixed" icon when they differ. The port adds a hover tooltip naming the effect; the old GUI had
 * no tooltip and the effect only appeared in the old item descriptions.</p>
 */
public class BombMultiScreen extends AbstractContainerScreen<BombMultiMenu> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201nuclear:textures/gui/weapon/bomb_multi.png");

    private static final int ICON_X = 124;
    private static final int ICON_Y = 34;
    private static final int ICON_SIZE = 18;
    /** Old {@code 7 * 18}: the "slots disagree" icon. */
    private static final int MIXED_ICON_Y = 126;

    public BombMultiScreen(BombMultiMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        int primary = menu.primaryType();
        int secondary = menu.secondaryType();
        if (primary == secondary && primary != MultiBombBlast.NONE) {
            graphics.blit(TEXTURE, leftPos + ICON_X, topPos + ICON_Y, 176,
                (primary - 1) * ICON_SIZE, ICON_SIZE, ICON_SIZE);
        } else if (primary != secondary) {
            graphics.blit(TEXTURE, leftPos + ICON_X, topPos + ICON_Y, 176, MIXED_ICON_Y,
                ICON_SIZE, ICON_SIZE);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 4210752,
            false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        int localX = mouseX - leftPos;
        int localY = mouseY - topPos;
        if (localX >= ICON_X && localX < ICON_X + ICON_SIZE
            && localY >= ICON_Y && localY < ICON_Y + ICON_SIZE) {
            List<Component> lines = new ArrayList<>();
            int primary = menu.primaryType();
            int secondary = menu.secondaryType();
            if (primary != MultiBombBlast.NONE) {
                lines.add(Component.translatable(nameKey(primary)));
            }
            if (secondary != MultiBombBlast.NONE && secondary != primary) {
                lines.add(Component.translatable(nameKey(secondary)));
            }
            if (!lines.isEmpty()) {
                graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
                return;
            }
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    private static String nameKey(int type) {
        return switch (type) {
            case MultiBombBlast.GUNPOWDER -> "gui.hbm1201nuclear.bomb_multi.gunpowder";
            case MultiBombBlast.TNT -> "gui.hbm1201nuclear.bomb_multi.tnt";
            case MultiBombBlast.CLUSTER -> "gui.hbm1201nuclear.bomb_multi.cluster";
            case MultiBombBlast.FIRE -> "gui.hbm1201nuclear.bomb_multi.fire";
            case MultiBombBlast.POISON -> "gui.hbm1201nuclear.bomb_multi.poison";
            case MultiBombBlast.GAS -> "gui.hbm1201nuclear.bomb_multi.gas";
            default -> "gui.hbm1201nuclear.bomb_multi.none";
        };
    }
}
