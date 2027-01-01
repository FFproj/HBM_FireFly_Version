package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.network.SetFilterSpecPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Fluid picker for the identifier, modelled on the old {@code GUIScreenFluid}: a search box plus a
 * scrollable list of every fluid. Clicking one writes it onto the held identifier (which then types
 * tanks and pipes). Client-only; the item opens it on right-click air.
 */
public final class FluidFilterScreen extends Screen {

    private static final int WIDTH = 190;
    private static final int HEIGHT = 170;
    private static final int ROW_H = 12;
    private static final int VISIBLE = 9;

    private final InteractionHand hand;
    private EditBox search;
    private int scroll;

    private FluidFilterScreen(InteractionHand hand) {
        super(Component.translatable("gui.hbm1201machine.fluid_filter"));
        this.hand = hand;
    }

    public static void open(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new FluidFilterScreen(hand));
    }

    private int left() {
        return (this.width - WIDTH) / 2;
    }

    private int top() {
        return (this.height - HEIGHT) / 2;
    }

    @Override
    protected void init() {
        int x = left();
        int y = top();
        search = new EditBox(font, x + 8, y + 24, WIDTH - 16, 12,
            Component.translatable("gui.hbm1201machine.fluid_filter.search"));
        search.setMaxLength(32);
        search.setResponder(text -> {
            scroll = 0;
            if (search.getValue().isEmpty()) search.setSuggestion(
                Component.translatable("gui.hbm1201machine.fluid_filter.search").getString());
            else search.setSuggestion("");
        });
        search.setSuggestion(
            Component.translatable("gui.hbm1201machine.fluid_filter.search").getString());
        addRenderableWidget(search);
        setFocused(search);
    }

    private List<Fluid> matches() {
        String query = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        List<Fluid> result = new ArrayList<>();
        for (Fluid fluid : FluidIds.sourceFluids()) {
            String name = nameOf(fluid).toLowerCase(Locale.ROOT);
            if (query.isEmpty() || name.contains(query)) result.add(fluid);
        }
        return result;
    }

    private static String nameOf(Fluid fluid) {
        return new FluidStack(fluid, 1).getDisplayName().getString();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int x = left();
        int y = top();
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xF0101010);
        graphics.renderOutline(x, y, WIDTH, HEIGHT, 0xFF000000);
        graphics.drawCenteredString(font, title, this.width / 2, y + 8, 0xFFFFFF);
        graphics.drawString(font, FluidIdentifierItem.describe(held()), x + 8, y + HEIGHT - 14,
            0xA8D8FF, false);

        List<Fluid> list = matches();
        int index = 0;
        for (int row = 0; row < VISIBLE && scroll + row < list.size(); row++) {
            Fluid fluid = list.get(scroll + row);
            int ry = y + 40 + row * ROW_H;
            boolean hovered = mouseX >= x + 6 && mouseX < x + WIDTH - 6
                && mouseY >= ry && mouseY < ry + ROW_H;
            if (hovered) graphics.fill(x + 6, ry, x + WIDTH - 6, ry + ROW_H, 0x40FFFFFF);
            boolean selected = fluid == selectedFluid();
            graphics.drawString(font, nameOf(fluid), x + 10, ry + 2,
                selected ? 0x7CFF7C : 0xE0E0E0, false);
            index++;
        }
        if (list.isEmpty()) {
            graphics.drawString(font, Component.translatable("gui.hbm1201machine.fluid_filter.none"),
                x + 10, y + 44, 0x808080, false);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = left();
        int y = top();
        List<Fluid> list = matches();
        for (int row = 0; row < VISIBLE && scroll + row < list.size(); row++) {
            int ry = y + 40 + row * ROW_H;
            if (mouseX >= x + 6 && mouseX < x + WIDTH - 6 && mouseY >= ry && mouseY < ry + ROW_H) {
                Fluid fluid = list.get(scroll + row);
                var id = ForgeRegistries.FLUIDS.getKey(fluid);
                if (id != null) {
                    Network.CHANNEL.sendToServer(new SetFilterSpecPacket(hand.ordinal(),
                        "fluid:" + id));
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        List<Fluid> list = matches();
        int max = Math.max(0, list.size() - VISIBLE);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(delta)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private ItemStack held() {
        if (minecraft == null || minecraft.player == null) return ItemStack.EMPTY;
        return minecraft.player.getItemInHand(hand);
    }

    private Fluid selectedFluid() {
        return FluidIdentifierItem.selectedFluid(held());
    }
}
