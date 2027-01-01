package org.ffp.hbm1201machine.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.api.radar.RadarTarget;
import com.fireflytech.core.client.radar.RadarClientData;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.client.radar.RadarMapClientData;
import org.ffp.hbm1201machine.client.radar.RadarMapTexture;
import org.ffp.hbm1201machine.common.menu.RadarMenu;
import org.ffp.hbm1201machine.common.network.RadarLinkPacket;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Old {@code GUIMachineRadarNT} + {@code GUIMachineRadarNTSlots}, merged into one screen with the
 * old "switch view" button (the 1.7.10 radar screen never rendered container slots, so the slot
 * view is the only place they appear):
 *
 * <ul>
 *   <li>radar view (default): 216x234 sheet, radar area (8,17) 200x200, centre (108,117),
 *       targets scaled by 192 / (2*range+1), side toggles at x=-10, power bar at (8,221);</li>
 *   <li>slot view: 176x184 {@code gui_radar_link.png}, the 10 container slots, power bar at
 *       (8,64) from v=185; the (5,5) button switches back.</li>
 * </ul>
 *
 * <p>The 176x184 slot layout is the menu's coordinate base, so the radar panel is drawn at
 * {@code (leftPos-20, topPos-25)} — that is exactly where the old 216x234 screen would centre it.
 * Keys 1..8 over a blip or the map send {@link RadarLinkPacket}; the terrain map is deferred (B2b).
 */
public class RadarScreen extends BaseScreen<RadarMenu> {

    private static final ResourceLocation RADAR_TEXTURE = MachineGuiTextures.RADAR;
    private static final ResourceLocation SLOTS_TEXTURE = MachineGuiTextures.RADAR_LINK;

    private static final int RADAR_WIDTH = 216;
    private static final int RADAR_HEIGHT = 234;
    private static final int RADAR_OFFSET_X = (RADAR_WIDTH - 176) / 2;
    private static final int RADAR_OFFSET_Y = (RADAR_HEIGHT - 184) / 2;

    private static final int VIEW_X = 8;
    private static final int VIEW_Y = 17;
    private static final int VIEW_SIZE = 200;
    private static final int VIEW_CENTER_X = 108;
    private static final int VIEW_CENTER_Y = 117;
    private static final int VIEW_SCALE = 192;
    private static final int BLIP_SOURCE_X = 216;
    private static final int BLIP_SIZE = 8;

    private static final int TOGGLE_X = -10;
    private static final int TOGGLE_Y = 88;
    private static final int TOGGLE_STEP = 10;
    private static final int TOGGLE_SIZE = 8;
    private static final int BUTTON_GUI_Y = 158;
    private static final int BUTTON_CLEAR_Y = 178;

    private static final int SLOTS_BUTTON_X = 5;
    private static final int SLOTS_BUTTON_Y = 5;
    private static final int SLOTS_BUTTON_SIZE = 8;

    /** False = radar view (old GUI 0), true = slot view (old GUI 1). */
    private boolean showSlots;
    private double lastMouseX;
    private double lastMouseY;

    public RadarScreen(RadarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        // The slot view (176x184) is the menu coordinate base; the radar panel is centred over it.
        this.imageWidth = 176;
        this.imageHeight = 184;
        this.background = null;
    }

    private int radarLeft() {
        return leftPos - RADAR_OFFSET_X;
    }

    private int radarTop() {
        return topPos - RADAR_OFFSET_Y;
    }

    // ------------------------------------------------------------------ background

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (showSlots) {
            graphics.blit(SLOTS_TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
            long stored = menu.energyStored();
            long capacity = menu.energyCapacity();
            if (capacity > 0 && stored > 0) {
                int fill = (int) Math.min(160L, stored * 160L / capacity);
                if (fill > 0) {
                    graphics.blit(SLOTS_TEXTURE, leftPos + 8, topPos + 64, 0, 185, fill, 16);
                }
            }
            return;
        }
        graphics.blit(RADAR_TEXTURE, radarLeft(), radarTop(), 0, 0, RADAR_WIDTH, RADAR_HEIGHT);
        renderRadarPanel(graphics);
    }

    private void renderRadarPanel(GuiGraphics graphics) {
        // Side strips and buttons live outside the 216-wide panel.
        graphics.blit(RADAR_TEXTURE, radarLeft() - 14, radarTop() + 84, 224, 0, 14, 66);
        graphics.blit(RADAR_TEXTURE, radarLeft() - 14, radarTop() + 154, 224, 66, 14, 36);

        long stored = menu.energyStored();
        long capacity = menu.energyCapacity();
        if (capacity > 0 && stored > 0) {
            int fill = (int) Math.min(200L, stored * 200L / capacity);
            if (fill > 0) {
                graphics.blit(RADAR_TEXTURE, radarLeft() + 8, radarTop() + 221, 0, 234, fill, 16);
            }
        }

        boolean jammed = menu.jammed();
        boolean[] flags = {
            menu.scanMissiles(), menu.scanShells(), menu.scanPlayers(),
            menu.smartMode(), menu.redMode(), menu.showMap()
        };
        for (int i = 0; i < flags.length; i++) {
            // Old GUI: jammed radars flicker every toggle state randomly.
            boolean on = flags[i];
            if (jammed) {
                on = on ^ ThreadLocalRandom.current().nextBoolean();
            }
            if (on) {
                graphics.blit(RADAR_TEXTURE, radarLeft() + TOGGLE_X,
                    radarTop() + TOGGLE_Y + i * TOGGLE_STEP,
                    238, 4 + i * TOGGLE_STEP, TOGGLE_SIZE, TOGGLE_SIZE);
            }
        }

        if (jammed) {
            drawJamNoise(graphics);
            return;
        }
        if (menu.showMap()) {
            drawMap(graphics);
        }
        drawTargets(graphics);
    }

    /** Old jam overlay: 5x5 random 40x40 tiles from the (216,118..198) static area. */
    private void drawJamNoise(GuiGraphics graphics) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int left = radarLeft() + 8;
        int top = radarTop() + 17;
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                graphics.blit(RADAR_TEXTURE, left + i * 40, top + j * 40, 216,
                    118 + random.nextInt(81), 40, 40);
            }
        }
    }

    private void drawMap(GuiGraphics graphics) {
        byte[] map = RadarMapClientData.get(menu.position());
        if (map == null) {
            return;
        }
        RadarMapTexture texture = RadarMapTexture.of(menu.position());
        texture.update(map);
        graphics.blit(texture.id(), radarLeft() + 8, radarTop() + 18, 0, 0, 200, 200, 200, 200);
    }

    private void drawTargets(GuiGraphics graphics) {
        RadarClientData.Snapshot snapshot = RadarClientData.get(menu.position());
        List<RadarTarget> targets = snapshot.targets();
        if (targets.isEmpty()) {
            return;
        }
        int range = snapshot.range() > 0 ? snapshot.range() : menu.range();
        double scale = (double) VIEW_SCALE / (range * 2.0D + 1.0D);
        RenderSystem.enableBlend();
        for (RadarTarget target : targets) {
            int x = VIEW_CENTER_X + (int) Math.round((target.x() - menu.position().getX()) * scale);
            int z = VIEW_CENTER_Y + (int) Math.round((target.z() - menu.position().getZ()) * scale);
            if (x < VIEW_X || x > VIEW_X + VIEW_SIZE - BLIP_SIZE
                || z < VIEW_Y || z > VIEW_Y + VIEW_SIZE - BLIP_SIZE) {
                continue;
            }
            int level = Math.max(0, Math.min(15, target.blipLevel()));
            graphics.blit(RADAR_TEXTURE, radarLeft() + x, radarTop() + z, BLIP_SOURCE_X,
                level * BLIP_SIZE, BLIP_SIZE, BLIP_SIZE);
        }
        RenderSystem.disableBlend();
    }

    // ---------------------------------------------------------------------- labels

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!showSlots) {
            return; // the old radar sheet has no title or "Inventory" label
        }
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 96 + 2, 0x404040, false);
    }

    /**
     * 1.20.1 has no overridable slot-render hook, so the radar view bypasses
     * {@code AbstractContainerScreen#render} entirely (the old screen was a plain GuiScreen and
     * never drew the container slots); the slot view keeps the vanilla path.
     */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // keyPressed reads these for the old manual keys 1..8; the fields were never assigned.
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        if (showSlots) {
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }
        renderBackground(graphics);
        renderBg(graphics, partialTick, mouseX, mouseY);
        renderTooltips(graphics, mouseX, mouseY);
    }

    // -------------------------------------------------------------------- tooltips

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (showSlots) {
            if (insideBox(mouseX, mouseY, leftPos, topPos, SLOTS_BUTTON_X, SLOTS_BUTTON_Y,
                SLOTS_BUTTON_SIZE)) {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.radar.switch_view"));
            }
            return;
        }
        if (insideToggle(mouseX, mouseY, RadarMenu.BUTTON_MISSILES)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.radar.detect_missiles"));
            return;
        }
        if (insideToggle(mouseX, mouseY, RadarMenu.BUTTON_SHELLS)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.radar.detect_shells"));
            return;
        }
        if (insideToggle(mouseX, mouseY, RadarMenu.BUTTON_PLAYERS)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.radar.detect_players"));
            return;
        }
        if (insideToggle(mouseX, mouseY, RadarMenu.BUTTON_SMART)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.radar.smart_mode"));
            return;
        }
        if (insideToggle(mouseX, mouseY, RadarMenu.BUTTON_RED)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.radar.red_mode"));
            return;
        }
        if (insideToggle(mouseX, mouseY, RadarMenu.BUTTON_MAP)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.radar.show_map"));
            return;
        }
        if (insideBox(mouseX, mouseY, radarLeft(), radarTop(), TOGGLE_X, BUTTON_GUI_Y,
            TOGGLE_SIZE)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.radar.switch_view"));
            return;
        }
        if (insideBox(mouseX, mouseY, radarLeft(), radarTop(), TOGGLE_X, BUTTON_CLEAR_Y,
            TOGGLE_SIZE)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.radar.clear_map"));
            return;
        }
        if (insideBox(mouseX, mouseY, radarLeft(), radarTop(), 8, 221, 200, 14)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.energyStored() + " / " + menu.energyCapacity() + " FE"));
            return;
        }
        RadarTarget hovered = hoveredTarget(mouseX, mouseY);
        if (hovered != null) {
            // Resolve the translation key on the client; the server fallback is always en_us.
            Component blipName = hovered.nameKey() == null || hovered.nameKey().isEmpty()
                ? Component.literal(hovered.name())
                : Component.translatable(hovered.nameKey());
            tooltip(graphics, mouseX, mouseY,
                blipName,
                Component.literal(hovered.x() + " / " + hovered.z()),
                Component.translatable("gui.hbm1201machine.radar.altitude", hovered.y()));
            return;
        }
        if (insideView(mouseX, mouseY)) {
            int[] column = columnAt(mouseX, mouseY);
            tooltip(graphics, mouseX, mouseY, Component.literal(column[0] + " / " + column[1]));
        }
    }

    // ----------------------------------------------------------------- interaction

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (showSlots) {
            boolean handled = super.mouseClicked(mouseX, mouseY, button);
            if (button == 0 && insideBox((int) mouseX, (int) mouseY, leftPos, topPos,
                SLOTS_BUTTON_X, SLOTS_BUTTON_Y, SLOTS_BUTTON_SIZE)) {
                playButtonClick();
                showSlots = false;
                return true;
            }
            return handled;
        }
        if (button != 0) {
            return false; // no slot interaction in the radar view
        }
        for (int id = 0; id <= RadarMenu.BUTTON_MAP; id++) {
            if (insideToggle((int) mouseX, (int) mouseY, id)) {
                pressButton(id);
                return true;
            }
        }
        if (insideBox((int) mouseX, (int) mouseY, radarLeft(), radarTop(), TOGGLE_X,
            BUTTON_GUI_Y, TOGGLE_SIZE)) {
            playButtonClick();
            showSlots = true;
            return true;
        }
        if (insideBox((int) mouseX, (int) mouseY, radarLeft(), radarTop(), TOGGLE_X,
            BUTTON_CLEAR_Y, TOGGLE_SIZE)) {
            pressButton(RadarMenu.BUTTON_CLEAR);
            return true;
        }
        return false;
    }

    private void pressButton(int id) {
        if (minecraft == null || minecraft.gameMode == null) {
            return;
        }
        playButtonClick();
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        int slot = keyCode - GLFW.GLFW_KEY_1;
        if (!showSlots && slot >= 0 && slot < 8
            && insideView((int) lastMouseX, (int) lastMouseY)) {
            RadarTarget hovered = hoveredTarget((int) lastMouseX, (int) lastMouseY);
            int x;
            int y;
            int z;
            int entityId;
            if (hovered != null) {
                x = hovered.x();
                y = hovered.y();
                z = hovered.z();
                entityId = hovered.entityId();
            } else {
                int[] column = columnAt((int) lastMouseX, (int) lastMouseY);
                x = column[0];
                y = menu.position().getY();
                z = column[1];
                entityId = -1;
            }
            Network.CHANNEL.sendToServer(new RadarLinkPacket(menu.position(), slot, x, y, z,
                entityId, menu.remote()));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean insideView(int mouseX, int mouseY) {
        return mouseX >= radarLeft() + VIEW_X && mouseX < radarLeft() + VIEW_X + VIEW_SIZE
            && mouseY >= radarTop() + VIEW_Y && mouseY < radarTop() + VIEW_Y + VIEW_SIZE;
    }

    private boolean insideToggle(int mouseX, int mouseY, int id) {
        if (id > RadarMenu.BUTTON_MAP) {
            return false;
        }
        return insideBox(mouseX, mouseY, radarLeft(), radarTop(), TOGGLE_X,
            TOGGLE_Y + id * TOGGLE_STEP, TOGGLE_SIZE);
    }

    private boolean insideBox(int mouseX, int mouseY, int originX, int originY,
                              int x, int y, int size) {
        return mouseX >= originX + x && mouseX < originX + x + size
            && mouseY >= originY + y && mouseY < originY + y + size;
    }

    private boolean insideBox(int mouseX, int mouseY, int originX, int originY,
                              int x, int y, int width, int height) {
        return mouseX >= originX + x && mouseX < originX + x + width
            && mouseY >= originY + y && mouseY < originY + y + height;
    }

    private RadarTarget hoveredTarget(int mouseX, int mouseY) {
        RadarClientData.Snapshot snapshot = RadarClientData.get(menu.position());
        List<RadarTarget> targets = snapshot.targets();
        if (targets.isEmpty()) {
            return null;
        }
        int range = snapshot.range() > 0 ? snapshot.range() : menu.range();
        double scale = (double) VIEW_SCALE / (range * 2.0D + 1.0D);
        for (RadarTarget target : targets) {
            int x = radarLeft() + VIEW_CENTER_X
                + (int) Math.round((target.x() - menu.position().getX()) * scale);
            int z = radarTop() + VIEW_CENTER_Y
                + (int) Math.round((target.z() - menu.position().getZ()) * scale);
            if (mouseX + 4 > x && mouseX - 4 <= x && mouseY + 4 > z && mouseY - 4 <= z) {
                return target;
            }
        }
        return null;
    }

    /** Map column under the cursor, old {@code ((mouse - centre) * (2r+1) / 192) + radar}. */
    private int[] columnAt(int mouseX, int mouseY) {
        double factor = (menu.range() * 2.0D + 1.0D) / VIEW_SCALE;
        int x = (int) ((mouseX - radarLeft() - VIEW_CENTER_X) * factor)
            + menu.position().getX();
        int z = (int) ((mouseY - radarTop() - VIEW_CENTER_Y) * factor)
            + menu.position().getZ();
        return new int[]{x, z};
    }
}
