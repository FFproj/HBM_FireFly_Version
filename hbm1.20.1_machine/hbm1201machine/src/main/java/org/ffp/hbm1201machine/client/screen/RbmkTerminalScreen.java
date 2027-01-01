package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkTerminalMenu;
import org.ffp.hbm1201machine.common.network.RbmkTerminalCommandPacket;
import org.ffp.hbm1201machine.common.rbmk.RbmkTerminalBlockEntity;
import org.lwjgl.glfw.GLFW;

/** 17-line RTTY terminal; Enter submits, Esc closes. */
public class RbmkTerminalScreen extends BaseScreen<RbmkTerminalMenu> {

    private EditBox input;

    public RbmkTerminalScreen(RbmkTerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 320;
        this.imageHeight = 220;
    }

    @Override
    protected void init() {
        super.init();
        input = new EditBox(font, leftPos + 10, topPos + 198, 300, 14,
            Component.empty());
        input.setBordered(false);
        input.setTextColor(0x40FF40);
        input.setMaxLength(128);
        input.setFocused(true);
        addRenderableWidget(input);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RbmkTerminalBlockEntity terminal = menu.terminal();
        if (terminal == null) return;
        String channel = terminal.channel().isEmpty() ? "<none>" : terminal.channel();
        String repeat = terminal.repeatCommand().isEmpty() ? "<none>"
            : terminal.repeatCommand();
        graphics.drawString(font, "Channel: " + channel + "   Repeat: " + repeat,
            leftPos + 10, topPos + 184, 0x808080, false);
        for (int i = 0; i < RbmkTerminalBlockEntity.HISTORY_LINES; i++) {
            String line = terminal.history()[i];
            if (line == null || line.isEmpty()) continue;
            graphics.drawString(font, line, leftPos + 10, topPos + 20 + i * 9,
                0x40FF40, false);
        }
        graphics.drawString(font, ">", leftPos + 2, topPos + 198, 0x40FF40, false);
        graphics.drawString(font,
            "chan/send/start/stop/clear  |  Enter = submit  |  Esc = close",
            leftPos + 10, topPos + 210, 0x606060, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, 0x40FF40, false);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            String command = input == null ? "" : input.getValue();
            if (!command.trim().isEmpty()) {
                Network.CHANNEL.sendToServer(new RbmkTerminalCommandPacket(
                    menu.position(), command));
                input.setValue("");
            }
            return true;
        }
        if (handleFieldKey(keyCode, scanCode, modifiers,
            new EditBox[]{input})) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (input != null && input.isFocused()
            && input.charTyped(codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }
}
