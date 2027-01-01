package org.ffp.hbm1201nuclear.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201nuclear.common.blockentity.NukeFstbmbBlockEntity;
import org.ffp.hbm1201nuclear.common.menu.NukeFstbmbMenu;
import org.ffp.hbm1201nuclear.common.network.FstbmbControlPacket;

/**
 * Old {@code GUINukeFstbmb} (176x222): egg and battery slots, a 1-999 s timer text field at
 * (94,40), the start button at (142,35), the timer readout at (69,95) and the old indicator
 * sprites at x=176 of the schematic sheet.
 */
public class NukeFstbmbScreen extends AbstractContainerScreen<NukeFstbmbMenu> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201machine:textures/gui/weapon/fstbmb_schematic.png");

    private EditBox timerField;
    private int lastSentSeconds = -1;

    public NukeFstbmbScreen(NukeFstbmbMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
    }

    @Override
    protected void init() {
        super.init();
        NukeFstbmbBlockEntity bomb = bomb();
        int seconds = bomb == null ? 900 : bomb.timerSeconds();

        // Old GuiTextField: 29x12 at (94,40), no border, red text, max three digits.
        this.timerField = new EditBox(font, leftPos + 94, topPos + 40, 29, 12, Component.empty());
        this.timerField.setMaxLength(3);
        this.timerField.setBordered(false);
        this.timerField.setTextColor(0xFF0000);
        this.timerField.setValue(String.valueOf(seconds));
        this.lastSentSeconds = seconds;
        this.timerField.setResponder(this::onTimerChanged);
        addRenderableWidget(this.timerField);

        addRenderableWidget(Button.builder(Component.empty(),
                button -> send(FstbmbControlPacket.START, 0))
            .bounds(leftPos + 142, topPos + 35, 18, 18)
            .build());
    }

    /** Old {@code keyTyped}: any valid 1-999 value is pushed to the server immediately. */
    private void onTimerChanged(String text) {
        if (text == null || text.isEmpty()) return;
        int seconds;
        try {
            seconds = Integer.parseInt(text);
        } catch (NumberFormatException ignored) {
            return;
        }
        if (seconds < 1 || seconds > 999 || seconds == lastSentSeconds) return;
        lastSentSeconds = seconds;
        send(FstbmbControlPacket.SET_TIMER, seconds);
    }

    private void send(int action, int value) {
        Network.CHANNEL.sendToServer(new FstbmbControlPacket(menu.pos(), action, value));
    }

    private NukeFstbmbBlockEntity bomb() {
        if (minecraft == null || minecraft.level == null) return null;
        return minecraft.level.getBlockEntity(menu.pos()) instanceof NukeFstbmbBlockEntity bomb
            ? bomb : null;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        NukeFstbmbBlockEntity bomb = bomb();
        if (bomb == null) return;
        if (bomb.hasEgg()) {
            graphics.blit(TEXTURE, leftPos + 19, topPos + 90, 176, 0, 30, 16);
        }
        int battery = bomb.batteryType();
        if (battery == 1) {
            graphics.blit(TEXTURE, leftPos + 88, topPos + 93, 176, 16, 18, 10);
        } else if (battery == 2) {
            graphics.blit(TEXTURE, leftPos + 88, topPos + 93, 194, 16, 18, 10);
        }
        if (bomb.started()) {
            graphics.blit(TEXTURE, leftPos + 142, topPos + 35, 176, 26, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int titleWidth = font.width(title);
        graphics.drawString(font, title, imageWidth / 2 - titleWidth / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle, 8, imageHeight - 96 + 2, 4210752, false);

        NukeFstbmbBlockEntity bomb = bomb();
        if (bomb == null || bomb.batteryType() == 0) return;
        String timer = String.format("%02d:%02d", bomb.timerSeconds() / 60, bomb.timerSeconds() % 60);
        graphics.pose().pushPose();
        graphics.pose().scale(0.75F, 0.75F, 1.0F);
        graphics.drawString(font, timer,
            (int) ((69 - font.width(timer) / 2) / 0.75F), (int) (95.5F / 0.75F),
            0xFF0000, false);
        graphics.pose().popPose();
    }
}
