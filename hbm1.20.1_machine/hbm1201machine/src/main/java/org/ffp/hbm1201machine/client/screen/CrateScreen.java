package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.CrateBehavior;
import org.ffp.hbm1201machine.common.menu.CrateMenu;

/** Shared screen for the iron/steel/tungsten/desh storage crates. */
public class CrateScreen extends BaseScreen<CrateMenu> {

    public CrateScreen(CrateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        CrateBehavior.Kind kind = menu.kind();
        this.imageWidth = kind == CrateBehavior.Kind.DESH ? 248 : 176;
        this.imageHeight = switch (kind) {
            case IRON -> 186;
            case STEEL -> 222;
            case TUNGSTEN -> 168;
            case DESH -> 256;
        };
        this.background = switch (kind) {
            case IRON -> MachineGuiTextures.CRATE_IRON;
            case STEEL -> MachineGuiTextures.CRATE_STEEL;
            case TUNGSTEN -> MachineGuiTextures.CRATE_TUNGSTEN;
            case DESH -> MachineGuiTextures.CRATE_DESH;
        };
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        CrateBehavior.Kind kind = menu.kind();
        int titleColor = kind == CrateBehavior.Kind.TUNGSTEN ? 0xFFFFFF : 0x404040;
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, titleColor, false);
        int invX = kind == CrateBehavior.Kind.DESH ? 44 : 8;
        int invY = kind == CrateBehavior.Kind.DESH ? imageHeight - 93 : imageHeight - 94;
        graphics.drawString(font, Component.translatable("container.inventory"), invX, invY,
            titleColor, false);
    }
}
