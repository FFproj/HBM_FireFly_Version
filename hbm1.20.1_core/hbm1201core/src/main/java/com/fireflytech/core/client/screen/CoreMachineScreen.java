package com.fireflytech.core.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.api.machine.BarDirection;
import com.fireflytech.core.api.machine.BarSpec;
import com.fireflytech.core.api.machine.ButtonSpec;
import com.fireflytech.core.api.machine.ButtonStyle;
import com.fireflytech.core.api.machine.MachineGuiSpec;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.SlotSpec;
import com.fireflytech.core.api.machine.TankRole;
import com.fireflytech.core.api.machine.TankSpec;
import com.fireflytech.core.common.util.UnitFormat;
import com.fireflytech.core.common.menu.CoreMachineMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Default declarative GUI screen for kit machines (分析/241 §3.4). It renders the spec's slots,
 * energy/progress bars, fluid gauges and the shared status line; all values come from the menu's
 * mirrored data slots.
 */
public class CoreMachineScreen extends BaseScreen<CoreMachineMenu> {

    private static final int SLOT_SIZE = 18;

    public CoreMachineScreen(CoreMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        MachineGuiSpec spec = menu.spec();
        this.imageWidth = spec.width();
        this.imageHeight = spec.height();
        this.background = spec.texture();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        MachineGuiSpec spec = menu.spec();
        Component title = spec.title() != null ? spec.title() : this.title;
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0xE0E0E0, false);

        MachineStatus status = menu.status();
        if (status != null) {
            Component text = Component.translatable(status.translationKey());
            int y = Math.max(8, spec.playerInventoryY() - 12);
            graphics.drawString(font, text, 8, y, colorOf(status), false);
        }
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        MachineGuiSpec spec = menu.spec();

        for (SlotSpec slot : spec.slots()) {
            int x = leftPos + slot.x();
            int y = topPos + slot.y();
            graphics.fill(x - 1, y - 1, x + SLOT_SIZE - 1, y + SLOT_SIZE - 1, 0xFF373737);
            graphics.renderOutline(x - 1, y - 1, SLOT_SIZE, SLOT_SIZE, 0xFF000000);
        }

        int tankIndex = 0;
        for (TankSpec tank : spec.tanks()) {
            int x = leftPos + tank.x();
            int y = topPos + tank.y();
            Fluid fluid = menu.tankFluid(tankIndex);
            drawFluidGauge(graphics, x, y, tank.width(), tank.height(), fluid,
                menu.tankAmount(tankIndex), menu.tankCapacity(tankIndex));
            graphics.renderOutline(x - 1, y - 1, tank.width() + 2, tank.height() + 2,
                0xFF000000 | roleColor(tank.role()));
            tankIndex++;
        }

        BarSpec energy = spec.energyBar();
        if (energy != null) {
            bar(graphics, energy, menu.energyStored(), menu.energyCapacity(), 0xFF3A6FD8);
        }
        BarSpec progress = spec.progressBar();
        if (progress != null && menu.duration() > 0) {
            bar(graphics, progress, menu.progress(), menu.duration(), 0xFF3FA34D);
            int pct = Math.round(100.0F * Math.min(menu.progress(), menu.duration())
                / Math.max(1, menu.duration()));
            String label = pct + "%";
            graphics.drawString(font, label,
                leftPos + progress.x() + (progress.width() - font.width(label)) / 2,
                topPos + progress.y() + Math.max(0, (progress.height() - 8) / 2),
                0xFFFFFF, false);
        }

        for (int i = 0; i < spec.buttons().size(); i++) {
            drawButton(graphics, spec.buttons().get(i), i, mouseX, mouseY);
        }
    }

    private void drawButton(GuiGraphics graphics, ButtonSpec button, int index,
                            int mouseX, int mouseY) {
        int x = leftPos + button.x();
        int y = topPos + button.y();
        boolean toggle = button.style() == ButtonStyle.TOGGLE;
        boolean on = toggle && menu.buttonState(index) != 0;
        boolean hovered = isHovering(button.x(), button.y(), button.width(), button.height(),
            mouseX, mouseY);

        int fill;
        if (toggle) {
            fill = on ? 0xFF2F6F3F : 0xFF3A3A3A;
        } else {
            fill = 0xFF4A4A4A;
        }
        if (hovered) fill = lighten(fill);

        graphics.fill(x, y, x + button.width(), y + button.height(), fill);
        graphics.renderOutline(x, y, button.width(), button.height(), 0xFF101010);
        Component label = button.labelFor(on ? 1 : 0);
        graphics.drawString(font, label,
            x + (button.width() - font.width(label)) / 2,
            y + Math.max(0, (button.height() - 8) / 2),
            toggle && on ? 0xE8FFE8 : 0xE0E0E0, false);
    }

    private static int lighten(int color) {
        int r = Math.min(255, ((color >> 16) & 0xFF) + 24);
        int g = Math.min(255, ((color >> 8) & 0xFF) + 24);
        int b = Math.min(255, (color & 0xFF) + 24);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void bar(GuiGraphics graphics, BarSpec bar, long value, long max, int color) {
        int x = leftPos + bar.x();
        int y = topPos + bar.y();
        int w = bar.width();
        int h = bar.height();
        graphics.fill(x, y, x + w, y + h, 0xFF202020);
        if (max > 0 && value > 0) {
            double ratio = Math.min(1.0D, (double) value / max);
            int filled = (int) Math.round((bar.direction() == BarDirection.UP
                || bar.direction() == BarDirection.DOWN ? h : w) * ratio);
            switch (bar.direction()) {
                case UP -> graphics.fill(x + 1, y + h - filled, x + w - 1, y + h - 1, color);
                case DOWN -> graphics.fill(x + 1, y + 1, x + w - 1, y + 1 + filled, color);
                case LEFT -> graphics.fill(x + 1, y + 1, x + 1 + filled, y + h - 1, color);
                case RIGHT -> graphics.fill(x + w - 1 - filled, y + 1, x + w - 1, y + h - 1,
                    color);
            }
        }
        graphics.renderOutline(x, y, w, h, 0xFF000000);
    }

    /** Click on a declarative button; the press travels as a vanilla menu-button packet. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            for (ButtonSpec spec : menu.spec().buttons()) {
                if (isHovering(spec.x(), spec.y(), spec.width(), spec.height(), mouseX, mouseY)) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, spec.id());
                    playButtonClick();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        MachineGuiSpec spec = menu.spec();

        for (ButtonSpec button : spec.buttons()) {
            if (button.tooltip() != null
                && isHovering(button.x(), button.y(), button.width(), button.height(),
                    mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY, button.tooltip());
                return;
            }
        }

        BarSpec energy = spec.energyBar();
        if (energy != null && isHovering(energy.x(), energy.y(), energy.width(), energy.height(),
            mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal("Energy: " + UnitFormat.fe(menu.energyStored()) + " / "
                    + UnitFormat.fe(menu.energyCapacity())));
        }
        BarSpec progress = spec.progressBar();
        if (progress != null && isHovering(progress.x(), progress.y(), progress.width(),
            progress.height(), mouseX, mouseY) && menu.duration() > 0) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal("Progress: " + menu.progress() + " / " + menu.duration()
                    + " ticks"));
        }

        int tankIndex = 0;
        for (TankSpec tank : spec.tanks()) {
            if (isHovering(tank.x(), tank.y(), tank.width(), tank.height(), mouseX, mouseY)) {
                Fluid fluid = menu.tankFluid(tankIndex);
                String name = fluid == null ? "Empty"
                    : new FluidStack(fluid, 1).getDisplayName().getString();
                tooltip(graphics, mouseX, mouseY,
                    Component.literal(roleName(tank.role()) + ": " + name),
                    Component.literal(UnitFormat.mb(menu.tankAmount(tankIndex)) + " / "
                        + UnitFormat.mb(menu.tankCapacity(tankIndex))));
                return;
            }
            tankIndex++;
        }
    }

    private static String roleName(TankRole role) {
        return switch (role) {
            case INPUT -> "Input tank";
            case OUTPUT -> "Output tank";
            case BOTH -> "Tank";
        };
    }

    private static int roleColor(TankRole role) {
        return switch (role) {
            case INPUT -> 0x2F6F3F;
            case OUTPUT -> 0x9A6A10;
            case BOTH -> 0x3A6FD8;
        };
    }

    private static int colorOf(@Nullable MachineStatus status) {
        if (status == null) return 0xA8A8A8;
        return switch (status) {
            case WORKING -> 0x7AC77A;
            case PAUSED -> 0xD8C060;
            case NO_ENERGY, NO_INPUT, NO_OUTPUT_SPACE, NO_FLUID -> 0xD07A3A;
            case ERROR -> 0xD05050;
            case IDLE -> 0xA8A8A8;
        };
    }
}
