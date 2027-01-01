package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import org.ffp.hbm1201machine.common.menu.PaMenu;
import org.ffp.hbm1201machine.common.reactor.albion.PaCoilItem;
import org.ffp.hbm1201machine.common.reactor.albion.PaState;

/**
 * Old {@code GUIPASource/RFC/Quadrupole/Dipole/Detector} (176x204). One screen class switches the
 * sheet and the gauge/indicator positions by component; the dipole also gets the threshold edit box
 * and three direction buttons.
 */
public class PaScreen extends BaseScreen<PaMenu> {

    private static final ResourceLocation TEXTURE_SOURCE = new ResourceLocation(
        "hbm1201machine", "textures/gui/particleaccelerator/gui_source.png");
    private static final ResourceLocation TEXTURE_RFC = new ResourceLocation(
        "hbm1201machine", "textures/gui/particleaccelerator/gui_rfc.png");
    private static final ResourceLocation TEXTURE_QUAD = new ResourceLocation(
        "hbm1201machine", "textures/gui/particleaccelerator/gui_quadrupole.png");
    private static final ResourceLocation TEXTURE_DIPOLE = new ResourceLocation(
        "hbm1201machine", "textures/gui/particleaccelerator/gui_dipole.png");
    private static final ResourceLocation TEXTURE_DETECTOR = new ResourceLocation(
        "hbm1201machine", "textures/gui/particleaccelerator/gui_detector.png");

    private static final int ENERGY_H = 52;
    private static final Fluid COLD = FluidIds.byNameOrWaterWithNamespace(
        "perfluoromethyl_cold", "hbm1201resource");
    private static final Fluid HOT = FluidIds.byNameOrWaterWithNamespace(
        "perfluoromethyl", "hbm1201resource");

    private final PaMenu.Kind kind;
    private EditBox thresholdBox;

    public PaScreen(PaMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.kind = menu.kind();
        this.imageWidth = 176;
        this.imageHeight = 204;
        if (kind == PaMenu.Kind.SOURCE) {
            this.background = TEXTURE_SOURCE;
        } else if (kind == PaMenu.Kind.RFC) {
            this.background = TEXTURE_RFC;
        } else if (kind == PaMenu.Kind.QUADRUPOLE) {
            this.background = TEXTURE_QUAD;
        } else if (kind == PaMenu.Kind.DIPOLE) {
            this.background = TEXTURE_DIPOLE;
        } else {
            this.background = TEXTURE_DETECTOR;
        }
    }

    @Override
    protected void init() {
        super.init();
        if (kind == PaMenu.Kind.DIPOLE) {
            this.thresholdBox = new EditBox(font, leftPos + 47, topPos + 77, 66, 8,
                Component.empty());
            this.thresholdBox.setBordered(false);
            this.thresholdBox.setTextColor(0x00FF00);
            this.thresholdBox.setMaxLength(9);
            this.thresholdBox.setValue(Integer.toString(menu.threshold()));
            this.thresholdBox.setResponder(this::onThresholdChanged);
            addRenderableWidget(this.thresholdBox);
        }
    }

    private void onThresholdChanged(String text) {
        int value;
        try {
            value = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return;
        }
        if (value < 0 || value > 999_999_999) return;
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                PaMenu.THRESHOLD_BASE + value);
        }
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawEnergy(graphics, energyX());
        drawTanks(graphics);
        drawIndicators(graphics);
        if (kind == PaMenu.Kind.SOURCE) drawStateBar(graphics);
        if (kind == PaMenu.Kind.QUADRUPOLE || kind == PaMenu.Kind.DIPOLE) drawCoil(graphics);
    }

    private int energyX() {
        return switch (kind) {
            case RFC -> 53;
            case QUADRUPOLE -> 26;
            default -> 8;
        };
    }

    private void drawEnergy(GuiGraphics graphics, int x) {
        long max = Math.max(1L, menu.capacity());
        int fill = (int) Math.min(ENERGY_H, menu.power() * ENERGY_H / max);
        if (fill > 0) {
            blit(graphics, background, leftPos + x, topPos + 18 + ENERGY_H - fill,
                184, ENERGY_H - fill, 16, fill);
        }
    }

    private void drawTanks(GuiGraphics graphics) {
        int x1;
        int x2;
        switch (kind) {
            case RFC -> {
                x1 = 89;
                x2 = 107;
            }
            case QUADRUPOLE -> {
                x1 = 116;
                x2 = 134;
            }
            default -> {
                x1 = 134;
                x2 = 152;
            }
        }
        drawFluidGauge(graphics, leftPos + x1, topPos + 36, 16, 52, COLD,
            menu.cold(), menu.coolantCapacity());
        drawFluidGauge(graphics, leftPos + x2, topPos + 36, 16, 52, HOT,
            menu.hot(), menu.coolantCapacity());
    }

    private void drawIndicators(GuiGraphics graphics) {
        boolean cool = menu.temperature()
            <= (int) org.ffp.hbm1201machine.common.reactor.albion.PaBlockEntity.TEMPERATURE_TARGET;
        boolean powered = menu.power() >= powerUsage();
        switch (kind) {
            case SOURCE -> {
                square(graphics, 44, 16, cool);
                square(graphics, 44, 41, powered);
            }
            case QUADRUPOLE -> {
                square(graphics, 65, 64, powered);
                square(graphics, 75, 64, cool);
                square(graphics, 85, 64, hasCoil());
            }
            case DIPOLE -> {
                square(graphics, 83, 54, powered);
                square(graphics, 93, 54, cool);
                square(graphics, 103, 54, hasCoil());
            }
            case DETECTOR -> {
                square(graphics, 43, 18, cool);
                square(graphics, 43, 43, powered);
            }
            default -> {
            }
        }
    }

    private void square(GuiGraphics graphics, int x, int y, boolean on) {
        if (on) blit(graphics, background, leftPos + x, topPos + y, 176, 8, 8, 8);
    }

    private long powerUsage() {
        return switch (kind) {
            case SOURCE -> 100_000L;
            case RFC -> 250_000L;
            default -> 100_000L;
        };
    }

    private boolean hasCoil() {
        var stack = menu.blockEntity().inventory().getStackInSlot(1);
        return !stack.isEmpty() && stack.getItem() instanceof PaCoilItem;
    }

    private void drawCoil(GuiGraphics graphics) {
        var stack = menu.blockEntity().inventory().getStackInSlot(1);
        if (stack.isEmpty() || !(stack.getItem() instanceof PaCoilItem coil)) return;
        int u;
        int v;
        if (kind == PaMenu.Kind.QUADRUPOLE) {
            v = 0;
            u = switch (coil.type()) {
                case GOLD -> 200;
                case NIOBIUM -> 228;
                case BSCCO -> 200;
                case CHLOROPHYTE -> 228;
            };
            if (coil.type() == PaCoilItem.Type.BSCCO
                || coil.type() == PaCoilItem.Type.CHLOROPHYTE) {
                v = 28;
            }
            blit(graphics, background, leftPos + 65, topPos + 30, u, v, 28, 28);
        } else {
            v = switch (coil.type()) {
                case GOLD, NIOBIUM -> 96;
                default -> 124;
            };
            u = switch (coil.type()) {
                case GOLD, BSCCO -> 200;
                default -> 228;
            };
            blit(graphics, background, leftPos + 83, topPos + 20, u, v, 28, 28);
        }
    }

    private void drawStateBar(GuiGraphics graphics) {
        PaState[] states = PaState.values();
        int ordinal = menu.stateOrdinal();
        if (ordinal < 0 || ordinal >= states.length) return;
        int color = states[ordinal].color;
        graphics.setColor(((color >> 16) & 0xFF) / 255.0F,
            ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
        blit(graphics, background, leftPos + 45, topPos + 73, 176, 52, 68, 14);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2 - 9, 4, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);

        int[] tempPos = temperatureLabelPos();
        graphics.drawString(font, Component.literal("/123K"), tempPos[0], tempPos[1],
            0x008080, false);
        int heat = menu.temperature();
        String heatText = heat + "K";
        int color = heat > 123 ? 0xFF0000 : 0x00FFFF;
        graphics.drawString(font, Component.literal(heatText),
            tempPos[2] - font.width(heatText), tempPos[3], color, false);

        if (kind == PaMenu.Kind.SOURCE) {
            String name = stateName();
            graphics.drawString(font, Component.literal(name),
                79 - font.width(name) / 2, 76, stateColor(), false);
        }
    }

    private int[] temperatureLabelPos() {
        if (kind == PaMenu.Kind.RFC) return new int[]{91, 22, 121, 12};
        if (kind == PaMenu.Kind.QUADRUPOLE) return new int[]{118, 22, 148, 12};
        return new int[]{136, 22, 166, 12};
    }

    private String stateKey() {
        PaState[] states = PaState.values();
        int ordinal = menu.stateOrdinal();
        if (ordinal < 0 || ordinal >= states.length) return "";
        return states[ordinal].name().toLowerCase(java.util.Locale.US);
    }

    private String stateName() {
        String key = stateKey();
        if (key.isEmpty()) return "";
        return Component.translatable("pa.hbm1201machine." + key).getString();
    }

    private int stateColor() {
        PaState[] states = PaState.values();
        int ordinal = menu.stateOrdinal();
        if (ordinal < 0 || ordinal >= states.length) return 0xFFFFFF;
        return states[ordinal].color;
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = energyX();
        if (isHovering(x, 18, 16, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.fe(menu.power()) + " / " + UnitFormat.fe(menu.capacity())));
        }
        if (kind == PaMenu.Kind.SOURCE && isHovering(105, 28, 10, 10, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.pa.cancel"));
        }
        if (kind == PaMenu.Kind.SOURCE && isHovering(45, 73, 68, 14, mouseX, mouseY)) {
            String key = stateKey();
            if (!key.isEmpty()) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("pa.hbm1201machine." + key),
                    Component.translatable("pa.hbm1201machine." + key + ".desc"));
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (thresholdBox != null && thresholdBox.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (kind == PaMenu.Kind.SOURCE && inside(mouseX, mouseY, 105, 28, 10, 10)) {
            click(PaMenu.BUTTON_CANCEL);
            return true;
        }
        if (kind == PaMenu.Kind.DIPOLE) {
            if (inside(mouseX, mouseY, 62, 29, 12, 12)) {
                click(PaMenu.BUTTON_DIR_LOWER);
                return true;
            }
            if (inside(mouseX, mouseY, 62, 43, 12, 12)) {
                click(PaMenu.BUTTON_DIR_UPPER);
                return true;
            }
            if (inside(mouseX, mouseY, 62, 57, 12, 12)) {
                click(PaMenu.BUTTON_DIR_REDSTONE);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + w
            && mouseY >= topPos + y && mouseY < topPos + y + h;
    }

    private void click(int id) {
        if (minecraft == null || minecraft.gameMode == null) return;
        minecraft.getSoundManager().play(
            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (thresholdBox != null && thresholdBox.isFocused()
            && thresholdBox.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
