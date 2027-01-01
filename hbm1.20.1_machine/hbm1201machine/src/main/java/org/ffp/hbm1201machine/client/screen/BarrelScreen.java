package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.BarrelBehavior;
import org.ffp.hbm1201machine.common.menu.BarrelMenu;
import org.jetbrains.annotations.Nullable;

/** Old {@code GUIBarrel}: 176x166, 34x52 tank, six slots and the mode cycle button. */
public class BarrelScreen extends BaseScreen<BarrelMenu> {

    private static final int TANK_X = 71;
    private static final int TANK_Y = 17;
    private static final int TANK_W = 34;
    private static final int TANK_H = 52;

    private static final int MODE_X = 151;
    private static final int MODE_Y = 34;
    private static final int MODE_SIZE = 18;

    /** Opens the unified 6-face × ITEM/FLUID/ENERGY panel (分析/243 N2). */
    private static final int SIDES_X = 151;
    private static final int SIDES_Y = 54;
    private static final int SIDES_SIZE = 18;

    // Slot positions from BarrelMenu (screen-relative).
    private static final int LOAD_IN_X = 35;
    private static final int LOAD_OUT_X = 35;
    private static final int UNLOAD_IN_X = 125;
    private static final int SLOT_TOP_Y = 17;
    private static final int SLOT_BOTTOM_Y = 53;
    private static final int SLOT_SIZE = 16;

    public BarrelScreen(BarrelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.BARREL;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            if (isHovering(MODE_X, MODE_Y, MODE_SIZE, MODE_SIZE, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    BarrelMenu.BUTTON_MODE);
                return true;
            }
            if (isHovering(SIDES_X, SIDES_Y, SIDES_SIZE, SIDES_SIZE, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    BarrelMenu.BUTTON_SIDES);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.fluid(), menu.amount(), menu.capacity());
        graphics.blit(background, leftPos + MODE_X, topPos + MODE_Y, 176,
            menu.mode() * MODE_SIZE, MODE_SIZE, MODE_SIZE);

        // "Sides" button: the mode button stays the bulk setter, this opens the per-face panel.
        int sx = leftPos + SIDES_X;
        int sy = topPos + SIDES_Y;
        graphics.fill(sx, sy, sx + SIDES_SIZE, sy + SIDES_SIZE, 0xFF3A3A3A);
        graphics.renderOutline(sx, sy, SIDES_SIZE, SIDES_SIZE,
            menu.mixed() ? 0xFFD07A3A : 0xFF000000);
        graphics.drawString(font, "S", sx + 6, sy + 5, 0xE0E0E0, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.fluid(), menu.amount(),
                menu.capacity()));
        }
        if (isHovering(MODE_X, MODE_Y, MODE_SIZE, MODE_SIZE, mouseX, mouseY)) {
            if (menu.mixed()) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.barrel.mixed_overrides"),
                    Component.translatable("gui.hbm1201machine.barrel.set_all", ioMode(menu.mode())));
            } else {
                tooltip(graphics, mouseX, mouseY,
                    Component.literal(ioMode(menu.mode())),
                    Component.translatable("gui.hbm1201machine.click_cycle"));
            }
        }
        if (isHovering(SIDES_X, SIDES_Y, SIDES_SIZE, SIDES_SIZE, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.face_io"),
                Component.translatable("gui.hbm1201machine.six_faces"),
                Component.translatable(menu.mixed() ? "gui.hbm1201machine.barrel.mixed_some" : "gui.hbm1201machine.barrel.all_match"));
        }
        // Slot guide: the left pair empties containers into the tank, the right pair fills
        // containers from it. Both pairs need the matching IO mode (the old mod behaved the same).
        if (isHovering(LOAD_IN_X, SLOT_TOP_Y, SLOT_SIZE, SLOT_SIZE, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.barrel.container_to_tank"),
                Component.translatable("gui.hbm1201machine.barrel.needs_input"));
        } else if (isHovering(LOAD_OUT_X, SLOT_BOTTOM_Y, SLOT_SIZE, SLOT_SIZE, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.barrel.emptied_out"));
        } else if (isHovering(UNLOAD_IN_X, SLOT_TOP_Y, SLOT_SIZE, SLOT_SIZE, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.barrel.empty_fill"),
                Component.translatable("gui.hbm1201machine.barrel.needs_output"));
        } else if (isHovering(UNLOAD_IN_X, SLOT_BOTTOM_Y, SLOT_SIZE, SLOT_SIZE, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.barrel.filled_out"));
        }
    }

    private static String ioMode(int mode) {
        return switch (mode) {
            case 0 -> Component.translatable("gui.hbm1201machine.io.input_only").getString();
            case 1 -> Component.translatable("gui.hbm1201machine.io.input_output").getString();
            case 2 -> Component.translatable("gui.hbm1201machine.io.output_only").getString();
            default -> Component.translatable("gui.hbm1201machine.io.disabled").getString();
        };
    }

    private Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null) return Component.translatable("gui.hbm1201machine.empty");
        return Component.literal(new net.minecraftforge.fluids.FluidStack(fluid, 1)
            .getDisplayName().getString() + " " + UnitFormat.mb(amount) + " / "
            + UnitFormat.mb(capacity));
    }
}
