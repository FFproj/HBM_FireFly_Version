package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.StorageDrumBehavior;
import org.ffp.hbm1201machine.common.menu.StorageDrumMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Storage drum, old {@code gui_drum.png} (176x234): waste-liquid bar at (16,23) 9x108 and
 * the waste-gas bar at (151,23) 9x108.
 */
public class StorageDrumScreen extends BaseScreen<StorageDrumMenu> {

    private static final int BAR_W = 9;
    private static final int BAR_H = 108;
    private static final int LIQUID_X = 16;
    private static final int GAS_X = 151;
    private static final int BAR_BOTTOM = 131;

    public StorageDrumScreen(StorageDrumMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 234;
        this.background = MachineGuiTextures.STORAGE_DRUM;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + LIQUID_X, topPos + BAR_BOTTOM - BAR_H, BAR_W, BAR_H,
            wasteFluid("wastefluid"), menu.liquid(), StorageDrumBehavior.TANK_CAPACITY);
        drawFluidGauge(graphics, leftPos + GAS_X, topPos + BAR_BOTTOM - BAR_H, BAR_W, BAR_H,
            wasteFluid("wastegas"), menu.gas(), StorageDrumBehavior.TANK_CAPACITY);
    }

    @Nullable
    private static Fluid wasteFluid(String name) {
        return FluidIds.byName("hbm1201resource:" + name);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(LIQUID_X, BAR_BOTTOM - BAR_H, BAR_W, BAR_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                line(Component.translatable("gui.hbm1201machine.storage_drum.waste_fluid"),
                    menu.liquid()));
        }
        if (isHovering(GAS_X, BAR_BOTTOM - BAR_H, BAR_W, BAR_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                line(Component.translatable("gui.hbm1201machine.storage_drum.waste_gas"),
                    menu.gas()));
        }
    }

    private static Component line(Component label, int amount) {
        return Component.translatable("gui.hbm1201machine.tank_line", label,
            UnitFormat.mb(amount), UnitFormat.mb(StorageDrumBehavior.TANK_CAPACITY));
    }
}
