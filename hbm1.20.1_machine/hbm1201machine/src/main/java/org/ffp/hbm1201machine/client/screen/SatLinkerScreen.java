package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.SatLinkerMenu;

import java.util.ArrayList;
import java.util.List;

/**
 * Satellite ID manager, old {@code gui_linker.png} (176x166): three chip slots at 44/80/116.
 *
 * <p>Slot 0 copies its frequency into slot 1 every tick, slot 2 rolls a random unused frequency.
 * The old GUI explained that with two info icons on the left (kept at the later 1.0.2x position,
 * inside the panel) and the {@code desc.gui.satlinker.*} hover text.
 */
public class SatLinkerScreen extends BaseScreen<SatLinkerMenu> {

    private static final int INFO_X = 12;
    private static final int INFO_Y = 28;
    private static final int ICON = 16;

    public SatLinkerScreen(SatLinkerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.LINKER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawInfoIcon(graphics, INFO_BLUE_LARGE, leftPos + INFO_X, topPos + INFO_Y);
        drawInfoIcon(graphics, INFO_GREEN_LARGE, leftPos + INFO_X, topPos + INFO_Y + ICON);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(INFO_X, INFO_Y, ICON, ICON, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, lines("desc.gui.satlinker.chip"));
        } else if (isHovering(INFO_X, INFO_Y + ICON, ICON, ICON, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, lines("desc.gui.satlinker.random"));
        }
    }

    /** Old {@code I18nUtil.resolveKeyArray}: the {@code $} in the lang value separates lines. */
    private static Component[] lines(String key) {
        String text = Component.translatable(key).getString();
        List<Component> lines = new ArrayList<>();
        for (String line : text.split("\\$")) {
            lines.add(Component.literal(line));
        }
        return lines.toArray(new Component[0]);
    }
}
