package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkAutoControlMenu;
import org.ffp.hbm1201machine.common.network.RbmkAutoControlPacket;

/** Old {@code gui_rbmk_control_auto.png}: heat/level curve fields and interpolation mode. */
public class RbmkAutoControlScreen extends BaseScreen<RbmkAutoControlMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_rbmk_control_auto.png");
    private static final int FIELD_X = 30;
    private static final int FIELD_Y = 27;
    private static final int FIELD_W = 26;
    private static final int FIELD_H = 8;
    private static final int FUNC_X = 61;
    private static final int FUNC_Y = 48;
    private static final int FUNC_W = 22;
    private static final int FUNC_H = 10;
    private static final int SAVE_X = 28;
    private static final int SAVE_Y = 70;
    private static final int SAVE_W = 30;
    private static final int SAVE_H = 10;

    private final EditBox[] fields = new EditBox[4];

    public RbmkAutoControlScreen(RbmkAutoControlMenu menu, Inventory inventory,
                                 Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < fields.length; i++) {
            EditBox field = new EditBox(font, leftPos + FIELD_X,
                topPos + FIELD_Y + 11 * i, FIELD_W, FIELD_H, Component.empty());
            field.setBordered(false);
            field.setTextColor(0xFFFFFF);
            field.setMaxLength(i < 2 ? 3 : 4);
            field.setFilter(text -> text.isEmpty()
                || text.chars().allMatch(Character::isDigit));
            fields[i] = field;
            addRenderableWidget(field);
        }
        syncFields(true);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        syncFields(false);
    }

    private void syncFields(boolean force) {
        int[] values = {menu.levelUpper(), menu.levelLower(),
            menu.heatUpper(), menu.heatLower()};
        for (int i = 0; i < fields.length; i++) {
            if (fields[i] == null) continue;
            if (!force && fields[i].isFocused()) continue;
            String text = Integer.toString(values[i]);
            if (!text.equals(fields[i].getValue())) fields[i].setValue(text);
        }
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int height = Math.max(0, Math.min(56, menu.insertion() * 56 / 1000));
        if (height > 0) {
            blit(graphics, TEXTURE, leftPos + 124, topPos + 29,
                176, 56 - height, 8, height);
        }

        int function = Math.max(0, Math.min(2, menu.function()));
        blit(graphics, TEXTURE, leftPos + 59, topPos + 27,
            184, function * 19, 26, 19);

        // Old rods expose a powered state; the port's rods are passive, show the empty icon.
        blit(graphics, TEXTURE, leftPos + 136, topPos + 21, 210, 0, 16, 16);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft == null || minecraft.gameMode == null) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        for (int i = 0; i < 3; i++) {
            if (inside(mouseX, mouseY, leftPos + FUNC_X,
                topPos + FUNC_Y + 11 * i, FUNC_W, FUNC_H)) {
                send(i);
                playButtonClick();
                return true;
            }
        }
        if (inside(mouseX, mouseY, leftPos + SAVE_X, topPos + SAVE_Y,
            SAVE_W, SAVE_H)) {
            send(menu.function());
            playButtonClick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleFieldKey(keyCode, scanCode, modifiers, fields)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        for (EditBox field : fields) {
            if (field != null && field.isFocused()
                && field.charTyped(codePoint, modifiers)) {
                return true;
            }
        }
        return super.charTyped(codePoint, modifiers);
    }

    private void send(int function) {
        double[] values = new double[4];
        for (int i = 0; i < values.length; i++) {
            double clamp = i < 2 ? 100.0D : 9_999.0D;
            String text = fields[i] == null ? "" : fields[i].getValue();
            try {
                values[i] = Math.max(0.0D, Math.min(clamp, Double.parseDouble(text)));
            } catch (NumberFormatException ex) {
                values[i] = 0.0D;
            }
            if (fields[i] != null) fields[i].setValue(Integer.toString((int) values[i]));
        }
        Network.CHANNEL.sendToServer(new RbmkAutoControlPacket(menu.position(),
            values[0], values[1], values[2], values[3], function));
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + 124, topPos + 29, 16, 56)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Level: " + (100 - menu.insertion() / 10) + "%"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + 59, topPos + 27, 28, 19)) {
            Component name = switch (menu.function()) {
                case 1 -> Component.translatable("gui.hbm1201machine.rbmk_auto_control.function.quadratic");
                case 2 -> Component.translatable("gui.hbm1201machine.rbmk_auto_control.function.inverse");
                default -> Component.translatable("gui.hbm1201machine.rbmk_auto_control.function.linear");
            };
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.rbmk_auto_control.function", name));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + SAVE_X, topPos + SAVE_Y,
            SAVE_W, SAVE_H)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.rbmk.save_parameters"));
            return;
        }
        for (int i = 0; i < 4; i++) {
            if (inside(mouseX, mouseY, leftPos + FIELD_X,
                topPos + FIELD_Y + 11 * i, 34, FIELD_H + 2)) {
                String hint = switch (i) {
                    case 0 -> "Level at max heat (0-100%)";
                    case 1 -> "Level at min heat (0-100%)";
                    case 2 -> "Max heat (0-9999)";
                    default -> "Min heat (0-9999)";
                };
                tooltip(graphics, mouseX, mouseY, Component.literal(hint));
                return;
            }
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
