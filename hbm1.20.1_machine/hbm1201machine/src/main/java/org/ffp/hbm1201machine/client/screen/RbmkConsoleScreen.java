package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.client.network.RbmkConsoleClientHandler;
import org.ffp.hbm1201machine.common.menu.RbmkConsoleMenu;
import org.ffp.hbm1201machine.common.network.RbmkConsoleControlPacket;
import org.ffp.hbm1201machine.common.network.RbmkConsolePacket;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleBlockEntity;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleCell;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleColumnType;
import org.ffp.hbm1201machine.common.rbmk.RbmkConsoleScreenType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Faithful port of the old 1.7.10 {@code GUIRBMKConsole}: 244x172 panel, 15x15 column grid,
 * six status screens, five colour groups, AZ-5 cover, control-level field and a green flux graph.
 * The layout and texture coordinates come straight from the old GUI sheet.
 */
public class RbmkConsoleScreen extends BaseScreen<RbmkConsoleMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_rbmk_console.png");

    private static final int GRID_X = 86;
    private static final int GRID_Y = 11;
    private static final int CELL = 10;
    private static final int SCREEN_X = 6;
    private static final int SCREEN_Y = 8;
    private static final int SCREEN_W = 18;
    private static final int SCREEN_H = 18;
    private static final int COLOR_X = 6;
    private static final int COLOR_Y = 70;
    private static final int COLOR_W = 10;
    private static final int SELECT_ALL_X = 61;
    private static final int DESELECT_X = 72;
    private static final int FIELD_X = 9;
    private static final int FIELD_Y = 84;
    private static final int FIELD_W = 35;
    private static final int FIELD_H = 9;
    private static final int SAVE_X = 48;
    private static final int SAVE_Y = 82;
    private static final int COMPRESSOR_X = 70;
    private static final int COMPRESSOR_Y = 82;
    private static final int BUTTON_W = 12;
    private static final int BUTTON_H = 12;
    private static final int AZ5_X = 30;
    private static final int AZ5_Y = 138;
    private static final int AZ5_SIZE = 28;

    private final boolean[] selection = new boolean[RbmkConsoleBlockEntity.GRID_SIZE];
    private boolean az5CoverClosed = true;
    private long lastAz5;
    private EditBox levelField;

    public RbmkConsoleScreen(RbmkConsoleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 244;
        this.imageHeight = 172;
        this.background = TEXTURE;
    }

    @Override
    protected void init() {
        super.init();
        this.levelField = new EditBox(font, leftPos + FIELD_X, topPos + FIELD_Y,
            FIELD_W, FIELD_H, Component.empty());
        this.levelField.setBordered(false);
        this.levelField.setTextColor(0x00FF00);
        this.levelField.setMaxLength(3);
        this.levelField.setFilter(text -> text.isEmpty()
            || text.chars().allMatch(Character::isDigit));
        this.levelField.setValue("");
        addRenderableWidget(this.levelField);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Old console has no title or player-inventory labels.
    }

    @Override
    public boolean isPauseScreen() {
        // Old GUIRBMKConsole#doesGuiPauseGame returned false; the reactor keeps running.
        return false;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RbmkConsolePacket data = RbmkConsoleClientHandler.get(menu.containerId);
        RbmkConsoleCell[] cells = cells(data);

        // Six status-screen icons (old ScreenType.offset at v=238).
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                int id = row * 2 + col;
                int x = leftPos + SCREEN_X + 40 * col;
                int y = topPos + SCREEN_Y + 21 * row;
                RbmkConsoleScreenType type = screenType(data, id);
                blit(graphics, TEXTURE, x, y, type.offset(), 238, SCREEN_W, SCREEN_H);
            }
        }

        // 15x15 column grid, heat overlay and type-specific bars.
        for (int index = 0; index < cells.length; index++) {
            RbmkConsoleCell cell = cells[index];
            if (cell == null) continue;
            int x = leftPos + GRID_X + (index % 15) * CELL;
            int y = topPos + GRID_Y + (index / 15) * CELL;
            RbmkConsoleColumnType type = cell.columnType();
            blit(graphics, TEXTURE, x, y, type.offset(), 172, CELL, CELL);

            int heatHeight = (int) Math.ceil((cell.heat() - 20.0D) * 10.0D
                / Math.max(1.0D, cell.maxHeat()));
            heatHeight = Math.max(0, Math.min(10, heatHeight));
            if (heatHeight > 0) {
                blit(graphics, TEXTURE, x, y + CELL - heatHeight, 0,
                    192 - heatHeight, CELL, heatHeight);
            }

            switch (type) {
                case CONTROL -> {
                    if (cell.color() >= 0 && cell.color() <= 4) {
                        blit(graphics, TEXTURE, x, y, cell.color() * CELL, 202,
                            CELL, CELL);
                    }
                    drawControlBar(graphics, x, y, cell.level());
                }
                case CONTROL_AUTO -> drawControlBar(graphics, x, y, cell.level());
                case FUEL, FUEL_SIM -> drawFuelBars(graphics, x, y, cell);
                case BOILER -> drawBoilerBars(graphics, x, y, cell);
                case HEATEX -> drawHeatExBars(graphics, x, y, cell);
                default -> {
                    // Blank/moderator/reflector/absorber/outgasser/storage/cooler: icon only.
                }
            }

            if (selection[index]) {
                blit(graphics, TEXTURE, x, y, 0, 192, CELL, CELL);
            }
        }

        if (az5CoverClosed) {
            blit(graphics, TEXTURE, leftPos + AZ5_X, topPos + AZ5_Y, 228, 172,
                AZ5_SIZE, AZ5_SIZE);
        }

        if (data != null) drawFluxGraph(graphics, data.history());
    }

    private void drawControlBar(GuiGraphics graphics, int x, int y, float level) {
        int height = 8 - (int) Math.ceil(level * 8.0D);
        if (height > 0) blit(graphics, TEXTURE, x + 4, y + 1, 24, 183, 2, height);
    }

    private void drawFuelBars(GuiGraphics graphics, int x, int y, RbmkConsoleCell cell) {
        int hull = (int) Math.ceil((cell.hullHeat() - 20.0D) * 8.0D
            / Math.max(1.0D, cell.maxHullHeat()));
        hull = Math.max(0, Math.min(8, hull));
        if (hull > 0) blit(graphics, TEXTURE, x + 1, y + CELL - hull - 1,
            11, 191 - hull, 2, hull);

        int enrichment = (int) Math.ceil(cell.enrichment() * 8.0D);
        enrichment = Math.max(0, Math.min(8, enrichment));
        if (enrichment > 0) blit(graphics, TEXTURE, x + 4, y + CELL - enrichment - 1,
            14, 191 - enrichment, 2, enrichment);

        int xenon = (int) Math.ceil(cell.xenon() * 8.0D / 100.0D);
        xenon = Math.max(0, Math.min(8, xenon));
        if (xenon > 0) blit(graphics, TEXTURE, x + 7, y + CELL - xenon - 1,
            17, 191 - xenon, 2, xenon);
    }

    private void drawBoilerBars(GuiGraphics graphics, int x, int y, RbmkConsoleCell cell) {
        int water = (int) Math.ceil(cell.water() * 8.0D / Math.max(1, cell.maxWater()));
        water = Math.max(0, Math.min(8, water));
        if (water > 0) blit(graphics, TEXTURE, x + 1, y + CELL - water - 1,
            41, 191 - water, 3, water);

        int steam = (int) Math.ceil(cell.steam() * 8.0D / Math.max(1, cell.maxSteam()));
        steam = Math.max(0, Math.min(8, steam));
        if (steam > 0) blit(graphics, TEXTURE, x + 6, y + CELL - steam - 1,
            46, 191 - steam, 3, steam);

        if (cell.steamType() >= 0 && cell.steamType() <= 3) {
            blit(graphics, TEXTURE, x + 4, y + 1 + cell.steamType() * 2,
                44, 183 + cell.steamType() * 2, 2, 2);
        }
    }

    private void drawHeatExBars(GuiGraphics graphics, int x, int y, RbmkConsoleCell cell) {
        int cold = (int) Math.ceil(cell.water() * 8.0D / Math.max(1, cell.maxWater()));
        cold = Math.max(0, Math.min(8, cold));
        if (cold > 0) blit(graphics, TEXTURE, x + 1, y + CELL - cold - 1,
            131, 191 - cold, 3, cold);

        int hot = (int) Math.ceil(cell.steam() * 8.0D / Math.max(1, cell.maxSteam()));
        hot = Math.max(0, Math.min(8, hot));
        if (hot > 0) blit(graphics, TEXTURE, x + 6, y + CELL - hot - 1,
            136, 191 - hot, 3, hot);
    }

    private void drawFluxGraph(GuiGraphics graphics, int[] history) {
        if (history == null || history.length == 0) return;
        int highest = Integer.MIN_VALUE;
        int lowest = Integer.MAX_VALUE;
        for (int value : history) {
            highest = Math.max(highest, value);
            lowest = Math.min(lowest, value);
        }
        int range = Math.max(1, highest - lowest);

        float x0 = leftPos + 7.0F;
        float y0 = topPos + 127.0F;
        float width = 74.0F;
        var matrix = graphics.pose().last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < history.length; i++) {
            float x = x0 + i * width / Math.max(1, history.length - 1);
            float y = (float) (y0 - (history[i] - lowest) * 24.0D / range);
            buffer.vertex(matrix, x, y, 0.0F).color(0, 255, 0, 255).endVertex();
        }
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();

        graphics.pose().pushPose();
        graphics.pose().scale(0.5F, 0.5F, 1.0F);
        graphics.drawString(font, Integer.toString(highest),
            (int) ((leftPos + 8) / 0.5F), (int) ((topPos + 98) / 0.5F),
            0x00FF00, false);
        graphics.drawString(font, Integer.toString(highest),
            (int) ((leftPos + 80 - font.width(Integer.toString(highest)) * 0.5D) / 0.5D),
            (int) ((topPos + 98) / 0.5F), 0x00FF00, false);
        graphics.drawString(font, Integer.toString(lowest),
            (int) ((leftPos + 8) / 0.5F),
            (int) ((topPos + 133 - font.lineHeight * 0.5D) / 0.5D), 0x00FF00, false);
        graphics.drawString(font, Integer.toString(lowest),
            (int) ((leftPos + 80 - font.width(Integer.toString(lowest)) * 0.5D) / 0.5D),
            (int) ((topPos + 133 - font.lineHeight * 0.5D) / 0.5D), 0x00FF00, false);
        graphics.pose().popPose();
    }

    // --- input --------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft == null || minecraft.gameMode == null) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        // Grid selection.
        int gridX = (int) (mouseX - leftPos - GRID_X);
        int gridY = (int) (mouseY - topPos - GRID_Y);
        if (gridX >= 0 && gridX < 150 && gridY >= 0 && gridY < 150) {
            int index = gridX / CELL + (gridY / CELL) * 15;
            RbmkConsoleCell[] cells = cells(currentData());
            if (index >= 0 && index < cells.length && cells[index] != null) {
                selection[index] = !selection[index];
                playButtonClick();
                return true;
            }
        }

        if (inside(mouseX, mouseY, DESELECT_X, COLOR_Y, 10, 10)) {
            java.util.Arrays.fill(selection, false);
            playButtonClick();
            return true;
        }
        if (inside(mouseX, mouseY, SELECT_ALL_X, COLOR_Y, 10, 10)) {
            java.util.Arrays.fill(selection, false);
            RbmkConsoleCell[] cells = cells(currentData());
            for (RbmkConsoleCell cell : cells) {
                if (cell != null && cell.columnType() == RbmkConsoleColumnType.CONTROL) {
                    selection[cell.index()] = true;
                }
            }
            playButtonClick();
            return true;
        }

        // Colour groups: left selects, right assigns to the selected control rods.
        for (int color = 0; color < 5; color++) {
            if (!inside(mouseX, mouseY, COLOR_X + color * 11, COLOR_Y, 10, 10)) continue;
            if (button == 0) {
                java.util.Arrays.fill(selection, false);
                RbmkConsoleCell[] cells = cells(currentData());
                for (RbmkConsoleCell cell : cells) {
                    if (cell != null
                        && cell.columnType() == RbmkConsoleColumnType.CONTROL
                        && cell.color() == color) {
                        selection[cell.index()] = true;
                    }
                }
            } else if (button == 1) {
                send(RbmkConsoleBlockEntity.ACTION_ASSIGN_COLOR, 0.0D, color, 0);
            }
            playButtonClick();
            return true;
        }

        if (inside(mouseX, mouseY, SAVE_X, SAVE_Y, BUTTON_W, BUTTON_H)) {
            String text = levelField == null ? "" : levelField.getValue();
            if (!text.isEmpty()) {
                int value;
                try {
                    value = Integer.parseInt(text);
                } catch (NumberFormatException ex) {
                    return true;
                }
                value = Math.max(0, Math.min(100, value));
                if (levelField != null) levelField.setValue(Integer.toString(value));
                send(RbmkConsoleBlockEntity.ACTION_SET_LEVEL, value / 100.0D, 0, 0);
                playButtonClick();
            }
            return true;
        }

        if (inside(mouseX, mouseY, COMPRESSOR_X, COMPRESSOR_Y, BUTTON_W, BUTTON_H)) {
            send(RbmkConsoleBlockEntity.ACTION_COMPRESSOR, 0.0D, 0, 0);
            playButtonClick();
            return true;
        }

        if (inside(mouseX, mouseY, AZ5_X, AZ5_Y, AZ5_SIZE, AZ5_SIZE)) {
            long now = System.currentTimeMillis();
            if (az5CoverClosed) {
                az5CoverClosed = false;
                playButtonClick();
            } else if (lastAz5 + 3000L < now) {
                lastAz5 = now;
                send(RbmkConsoleBlockEntity.ACTION_SCRAM, 0.0D, 0, 0);
                playButtonClick();
            }
            return true;
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                int id = row * 2 + col;
                int x = SCREEN_X + 40 * col;
                int y = SCREEN_Y + 21 * row;
                if (inside(mouseX, mouseY, x, y, SCREEN_W, SCREEN_H)) {
                    send(RbmkConsoleBlockEntity.ACTION_TOGGLE_SCREEN, 0.0D, 0, id);
                    playButtonClick();
                    return true;
                }
                if (inside(mouseX, mouseY, x + 18, y, SCREEN_W, SCREEN_H)) {
                    send(RbmkConsoleBlockEntity.ACTION_ASSIGN_SCREEN, 0.0D, 0, id);
                    playButtonClick();
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleFieldKey(keyCode, scanCode, modifiers,
            new EditBox[]{levelField})) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (levelField != null && levelField.isFocused()
            && levelField.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void removed() {
        RbmkConsoleClientHandler.clear(menu.containerId);
        super.removed();
    }

    // --- tooltips -----------------------------------------------------------------------------

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        RbmkConsolePacket data = currentData();
        RbmkConsoleCell[] cells = cells(data);

        int gridX = (int) (mouseX - leftPos - GRID_X);
        int gridY = (int) (mouseY - topPos - GRID_Y);
        if (gridX >= 0 && gridX < 150 && gridY >= 0 && gridY < 150) {
            int index = gridX / CELL + (gridY / CELL) * 15;
            if (index >= 0 && index < cells.length && cells[index] != null) {
                graphics.renderTooltip(font, cellTooltip(cells[index]), Optional.empty(),
                    mouseX, mouseY);
                return;
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                int id = row * 2 + col;
                int x = SCREEN_X + 40 * col;
                int y = SCREEN_Y + 21 * row;
                if (inside(mouseX, mouseY, x, y, SCREEN_W, SCREEN_H)) {
                    List<Component> lines = new ArrayList<>();
                    RbmkConsoleScreenType type = screenType(data, id);
                    lines.add(Component.translatable(type.translationKey())
                        .withStyle(style -> style.withColor(0xFFFF55)));
                    if (data != null && id < data.screenCounts().length
                        && data.screenCounts()[id] > 0) {
                        String value = formatScreenValue(type, data.screenValues()[id]);
                        lines.add(Component.translatable(type.valueTranslationKey(), value));
                    }
                    graphics.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
                    return;
                }
                if (inside(mouseX, mouseY, x + 18, y, SCREEN_W, SCREEN_H)) {
                    tooltip(graphics, mouseX, mouseY,
                        Component.translatable("rbmk.console.assign", id + 1));
                    return;
                }
            }
        }

        if (inside(mouseX, mouseY, SELECT_ALL_X, COLOR_Y, 10, 10)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("rbmk.console.select_all"));
            return;
        }
        if (inside(mouseX, mouseY, DESELECT_X, COLOR_Y, 10, 10)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("rbmk.console.deselect"));
            return;
        }
        for (int color = 0; color < 5; color++) {
            if (inside(mouseX, mouseY, COLOR_X + color * 11, COLOR_Y, 10, 10)) {
                List<Component> lines = new ArrayList<>();
                lines.add(Component.translatable(
                        RbmkConsoleScreenType.colorNameKey(color))
                    .withStyle(style -> style.withColor(0xFFFF55)));
                lines.add(Component.translatable("rbmk.console.color.select"));
                lines.add(Component.translatable("rbmk.console.color.assign"));
                graphics.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
                return;
            }
        }
        if (inside(mouseX, mouseY, SAVE_X, SAVE_Y, BUTTON_W, BUTTON_H)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("rbmk.console.save"));
            return;
        }
        if (inside(mouseX, mouseY, COMPRESSOR_X, COMPRESSOR_Y, BUTTON_W, BUTTON_H)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("rbmk.console.compressor"));
            return;
        }
        if (inside(mouseX, mouseY, AZ5_X, AZ5_Y, AZ5_SIZE, AZ5_SIZE)) {
            String key = "rbmk.console.az5.fire";
            if (az5CoverClosed) key = "rbmk.console.az5.open";
            tooltip(graphics, mouseX, mouseY, Component.translatable(key));
        }
    }

    private List<Component> cellTooltip(RbmkConsoleCell cell) {
        List<Component> lines = new ArrayList<>();
        RbmkConsoleColumnType type = cell.columnType();
        lines.add(Component.translatable(type.translationKey())
            .withStyle(style -> style.withColor(0xFFFF55)));
        lines.add(Component.translatable("rbmk.heat",
            format(heat(cell)).concat("°C")));
        switch (type) {
            case FUEL, FUEL_SIM -> {
                lines.add(Component.translatable("rbmk.rod.depletion",
                    format((1.0D - cell.enrichment()) * 100.0D) + "%"));
                lines.add(Component.translatable("rbmk.rod.xenon",
                    format(cell.xenon()) + "%"));
                lines.add(Component.translatable("rbmk.rod.coreTemp",
                    format(cell.coreHeat()) + "°C"));
                lines.add(Component.translatable("rbmk.rod.skinTemp",
                    format(cell.hullHeat()) + "°C",
                    format(cell.maxHullHeat()) + "°C"));
            }
            case BOILER -> {
                lines.add(Component.translatable("rbmk.boiler.water",
                    Integer.toString(cell.water()), Integer.toString(cell.maxWater())));
                lines.add(Component.translatable("rbmk.boiler.steam",
                    Integer.toString(cell.steam()), Integer.toString(cell.maxSteam())));
                lines.add(Component.translatable("rbmk.boiler.type",
                    Component.translatable(steamTypeKey(cell.steamType()))));
            }
            case CONTROL -> {
                if (cell.color() >= 0 && cell.color() <= 4) {
                    lines.add(Component.translatable(
                        RbmkConsoleScreenType.colorNameKey(cell.color())));
                }
                lines.add(Component.translatable("rbmk.control.level",
                    format(cell.level() * 100.0D) + "%"));
            }
            case CONTROL_AUTO -> lines.add(Component.translatable("rbmk.control.level",
                format(cell.level() * 100.0D) + "%"));
            case HEATEX -> {
                lines.add(Component.translatable("rbmk.boiler.water",
                    Integer.toString(cell.water()), Integer.toString(cell.maxWater())));
                lines.add(Component.translatable("rbmk.boiler.steam",
                    Integer.toString(cell.steam()), Integer.toString(cell.maxSteam())));
            }
            default -> {
            }
        }
        if (cell.moderated()) {
            lines.add(Component.translatable("rbmk.moderated"));
        }
        return lines;
    }

    private static String steamTypeKey(int steamType) {
        return switch (steamType) {
            case 0 -> "rbmk.steam.normal";
            case 1 -> "rbmk.steam.hot";
            case 2 -> "rbmk.steam.superhot";
            case 3 -> "rbmk.steam.ultra";
            default -> "rbmk.steam.unknown";
        };
    }

    // --- helpers ------------------------------------------------------------------------------

    private RbmkConsolePacket currentData() {
        return RbmkConsoleClientHandler.get(menu.containerId);
    }

    private static RbmkConsoleCell[] cells(RbmkConsolePacket data) {
        RbmkConsoleCell[] cells = new RbmkConsoleCell[RbmkConsoleBlockEntity.GRID_SIZE];
        if (data == null) return cells;
        for (RbmkConsoleCell cell : data.cells()) {
            if (cell.index() >= 0 && cell.index() < cells.length) {
                cells[cell.index()] = cell;
            }
        }
        return cells;
    }

    private static RbmkConsoleScreenType screenType(RbmkConsolePacket data, int id) {
        if (data == null || id < 0 || id >= data.screenTypes().length) {
            return RbmkConsoleScreenType.NONE;
        }
        return RbmkConsoleScreenType.byOrdinal(data.screenTypes()[id]);
    }

    private static float heat(RbmkConsoleCell cell) {
        return cell.heat();
    }

    private void send(int action, double level, int color, int screen) {
        if (minecraft == null || minecraft.player == null) return;
        long[] bits = new long[RbmkConsoleBlockEntity.WORDS];
        for (int i = 0; i < selection.length; i++) {
            if (selection[i]) bits[i >> 6] |= 1L << (i & 63);
        }
        Network.CHANNEL.sendToServer(new RbmkConsoleControlPacket(
            menu.position(), action, level, color, screen, bits));
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + w
            && mouseY >= topPos + y && mouseY < topPos + y + h;
    }

    private static String format(float value) {
        return format((double) value);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String formatScreenValue(RbmkConsoleScreenType type, float value) {
        return switch (type) {
            case COL_TEMP, FUEL_TEMP -> format(value) + "°C";
            default -> format(value) + "%";
        };
    }
}
