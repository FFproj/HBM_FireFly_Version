package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.common.machine.behavior.AnnihilatorBehavior;
import org.ffp.hbm1201machine.common.menu.AnnihilatorMenu;
import org.ffp.hbm1201machine.common.network.AnnihilatorPoolPacket;

/** Old {@code GUIMachineAnnihilator} (176x208): pool text field at (31,85). */
public class AnnihilatorScreen extends BaseScreen<AnnihilatorMenu> {

    private static final int POOL_X = 31;
    private static final int POOL_Y = 85;
    private static final int POOL_W = 80;
    private static final int POOL_H = 8;

    private EditBox poolField;

    public AnnihilatorScreen(AnnihilatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 208;
        this.background = MachineGuiTextures.ANNIHILATOR;
    }

    @Override
    protected void init() {
        super.init();
        AnnihilatorBehavior behavior = menu.behavior();
        String current = behavior == null ? AnnihilatorBehavior.DEFAULT_POOL : behavior.pool();
        poolField = new EditBox(font, leftPos + POOL_X, topPos + POOL_Y, POOL_W, POOL_H,
            Component.empty());
        poolField.setBordered(false);
        poolField.setTextColor(0x00FF00);
        poolField.setMaxLength(20);
        poolField.setValue(current);
        poolField.setResponder(this::sendPool);
        addRenderableWidget(poolField);
    }

    private void sendPool(String text) {
        if (text == null || text.isEmpty() || text.length() > 20) return;
        Network.CHANNEL.sendToServer(new AnnihilatorPoolPacket(menu.position(), text));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (poolField != null && poolField.keyPressed(keyCode, scanCode, modifiers)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (poolField != null && poolField.charTyped(codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);

    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(152, 18, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.annihilator.count", menu.monitor()));
        }
        if (isHovering(35, 45, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Tank: " + menu.tankAmount() + " / " + AnnihilatorBehavior.TANK_CAPACITY + " mB"));
        }
    }
}
