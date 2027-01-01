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
import org.ffp.hbm1201machine.common.menu.RadioTorchReaderMenu;
import org.ffp.hbm1201machine.common.network.RadioTorchReaderConfigPacket;
import org.ffp.hbm1201machine.common.ror.IRORInfo;
import org.ffp.hbm1201machine.common.ror.IRORValueProvider;
import org.ffp.hbm1201machine.common.ror.RadioTorchReaderBlock;
import org.ffp.hbm1201machine.common.ror.RadioTorchReaderBlockEntity;

/**
 * Old {@code gui_rtty_reader.png}: eight rows of {@code channel -> value name} plus polling and
 * save buttons. The info icon lists the values exposed by the attached ROR provider.
 */
public class RadioTorchReaderScreen extends BaseScreen<RadioTorchReaderMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_rtty_reader.png");
    private static final int COUNT = RadioTorchReaderBlockEntity.CHANNEL_COUNT;
    private static final int FIELD_H = 14;

    private final EditBox[] channels = new EditBox[COUNT];
    private final EditBox[] names = new EditBox[COUNT];
    private boolean polling;

    public RadioTorchReaderScreen(RadioTorchReaderMenu menu, Inventory inventory,
                                  Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 204;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        RadioTorchReaderBlockEntity reader = reader();
        polling = reader != null && reader.polling();
        for (int i = 0; i < COUNT; i++) {
            channels[i] = field(leftPos + 29, topPos + 57 + i * 18, 64,
                RadioTorchReaderBlockEntity.CHANNEL_LENGTH,
                reader == null ? "" : reader.channel(i));
            names[i] = field(leftPos + 123, topPos + 57 + i * 18, 118,
                RadioTorchReaderBlockEntity.NAME_LENGTH,
                reader == null ? "" : reader.name(i));
        }
    }

    private EditBox field(int x, int y, int width, int maxLength, String value) {
        EditBox box = new EditBox(font, x, y, width, FIELD_H, Component.empty());
        box.setBordered(false);
        box.setTextColor(0x00FF00);
        box.setMaxLength(maxLength);
        box.setValue(value == null ? "" : value);
        addRenderableWidget(box);
        return box;
    }

    private RadioTorchReaderBlockEntity reader() {
        return menu.reader();
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (polling) {
            blit(graphics, TEXTURE, leftPos + 173, topPos + 17, 0, 204, 18, 18);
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
            send();
            playButtonClick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void send() {
        String[] channelValues = new String[COUNT];
        String[] nameValues = new String[COUNT];
        for (int i = 0; i < COUNT; i++) {
            channelValues[i] = channels[i].getValue();
            nameValues[i] = names[i].getValue();
        }
        Network.CHANNEL.sendToServer(new RadioTorchReaderConfigPacket(menu.position(),
            polling, channelValues, nameValues));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleFieldKey(keyCode, scanCode, modifiers, allFields())) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        for (EditBox box : allFields()) {
            if (box != null && box.isFocused()
                && box.charTyped(codePoint, modifiers)) return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    private EditBox[] allFields() {
        EditBox[] all = new EditBox[COUNT * 2];
        for (int i = 0; i < COUNT; i++) {
            all[i * 2] = channels[i];
            all[i * 2 + 1] = names[i];
        }
        return all;
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!inside(mouseX, mouseY, leftPos + 29, topPos + 17, 18, 18)) return;
        RadioTorchReaderBlockEntity reader = reader();
        if (reader == null || reader.getLevel() == null) return;
        Direction facing = reader.getBlockState().getValue(RadioTorchReaderBlock.FACING);
        BlockEntity support = reader.getLevel().getBlockEntity(
            reader.getBlockPos().relative(facing.getOpposite()));
        if (!(support instanceof IRORValueProvider provider)) return;
        java.util.List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable("tooltip.hbm1201machine.radio_torch_reader.values"));
        for (String value : provider.getFunctionInfo()) {
            if (value.startsWith(IRORInfo.PREFIX_VALUE)) {
                lines.add(Component.literal(value.substring(
                    IRORInfo.PREFIX_VALUE.length())).withStyle(
                        style -> style.withColor(0xAA55FF)));
            }
        }
        tooltip(graphics, mouseX, mouseY, lines.toArray(Component[]::new));
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
