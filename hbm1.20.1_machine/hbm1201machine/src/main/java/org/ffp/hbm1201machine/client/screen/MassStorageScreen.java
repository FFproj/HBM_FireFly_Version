package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.MassStorageMenu;

import java.util.Locale;

/** Mass storage, old {@code gui_mass_storage.png} (176x221): stock text + provide/output buttons. */
public class MassStorageScreen extends BaseScreen<MassStorageMenu> {

    private Button outputButton;

    public MassStorageScreen(MassStorageMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 221;
        this.background = MachineGuiTextures.MASS_STORAGE;
    }

    @Override
    protected void init() {
        super.init();
        this.addRenderableWidget(Button.builder(Component.literal("1"), button -> provide(false))
            .bounds(this.leftPos + 62, this.topPos + 72, 14, 14).build());
        this.addRenderableWidget(Button.builder(Component.literal("64"), button -> provide(true))
            .bounds(this.leftPos + 80, this.topPos + 72, 14, 14).build());
        this.outputButton = Button.builder(Component.translatable("gui.hbm1201machine.mass_storage.out"), button -> toggleOutput())
            .bounds(this.leftPos + 98, this.topPos + 72, 28, 14).build();
        this.addRenderableWidget(this.outputButton);
    }

    private void provide(boolean stack) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                stack ? MassStorageMenu.BUTTON_PROVIDE_STACK : MassStorageMenu.BUTTON_PROVIDE_ONE);
        }
    }

    private void toggleOutput() {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                MassStorageMenu.BUTTON_TOGGLE_OUTPUT);
        }
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (this.outputButton != null) {
            this.outputButton.setMessage(Component.literal(this.menu.outputOn() ? "ON" : "OFF"));
        }
        String text = String.format(Locale.ROOT, "%,d / %,d",
            this.menu.stockpile(), this.menu.capacity());
        graphics.drawString(this.font, text, this.leftPos + 96, this.topPos + 20,
            0xFFFFFF, false);
    }
}
