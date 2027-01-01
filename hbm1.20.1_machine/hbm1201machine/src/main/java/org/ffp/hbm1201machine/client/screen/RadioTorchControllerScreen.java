package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ffp.hbm1201machine.common.menu.RadioTorchControllerMenu;
import org.ffp.hbm1201machine.common.network.RadioTorchControllerConfigPacket;
import org.ffp.hbm1201machine.common.ror.IRORInfo;
import org.ffp.hbm1201machine.common.ror.RadioTorchControllerBlock;
import org.ffp.hbm1201machine.common.ror.RadioTorchControllerBlockEntity;

/**
 * Old {@code gui_rtty_controller.png}: one channel, polling/state-change toggle and save. The
 * info icon lists the attached component's {@code FUN:} functions.
 */
public class RadioTorchControllerScreen extends BaseScreen<RadioTorchControllerMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rtty_controller.png");

    private EditBox channel;
    private boolean polling;

    public RadioTorchControllerScreen(RadioTorchControllerMenu menu, Inventory inventory,
                                      Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 42;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        RadioTorchControllerBlockEntity controller = controller();
        polling = controller == null || controller.polling();
        channel = new EditBox(font, leftPos + 29, topPos + 21, 82, 14, Component.empty());
        channel.setBordered(false);
        channel.setTextColor(0x00FF00);
        channel.setMaxLength(RadioTorchControllerBlockEntity.CHANNEL_LENGTH);
        channel.setValue(controller == null ? "" : controller.channel());
        addRenderableWidget(channel);
    }

    private RadioTorchControllerBlockEntity controller() {
        return menu.controller();
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (polling) {
            blit(graphics, TEXTURE, leftPos + 173, topPos + 17, 0, 42, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6,
            0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (inside(mouseX, mouseY, leftPos + 173, topPos + 17, 18, 18)) {
            polling = !polling;
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + 209, topPos + 17, 18, 18)) {
            Network.CHANNEL.sendToServer(new RadioTorchControllerConfigPacket(
                menu.position(), polling, channel.getValue()));
            playButtonClick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleFieldKey(keyCode, scanCode, modifiers, new EditBox[] {channel})) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (channel != null && channel.isFocused()
            && channel.charTyped(codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!inside(mouseX, mouseY, leftPos + 137, topPos + 17, 18, 18)) return;
        RadioTorchControllerBlockEntity controller = controller();
        if (controller == null || controller.getLevel() == null) return;
        Direction facing = controller.getBlockState()
            .getValue(RadioTorchControllerBlock.FACING);
        BlockEntity support = controller.getLevel().getBlockEntity(
            controller.getBlockPos().relative(facing.getOpposite()));
        if (!(support instanceof IRORInfo info)) return;
        java.util.List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable(
            "tooltip.hbm1201machine.radio_torch_controller.functions"));
        for (String value : info.getFunctionInfo()) {
            if (value.startsWith(IRORInfo.PREFIX_FUNCTION)) {
                lines.add(Component.literal(value.substring(
                    IRORInfo.PREFIX_FUNCTION.length())).withStyle(
                        style -> style.withColor(0x55FFFF)));
            }
        }
        tooltip(graphics, mouseX, mouseY, lines.toArray(Component[]::new));
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
