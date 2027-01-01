package org.ffp.hbm1201machine.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import com.fireflytech.core.api.satellite.SatelliteAction;
import com.fireflytech.core.api.satellite.SatelliteInterface;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.client.network.SatClientData;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.network.SatLaserPacket;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Old {@code GUIScreenSatInterface} (216x216, decompiled from the 1.0.27 jar).
 *
 * <ul>
 *   <li>{@code HAS_MAP}: one 200-wide row per 25 ms, coloured by the block's map colour;</li>
 *   <li>{@code HAS_ORES}: same row, but each column is scanned top-down to the first ore block
 *       and tinted by material;</li>
 *   <li>{@code HAS_RADAR}: entity blips at (216, 8*t), t = 5 neutral / 6 mob / 7 player;</li>
 *   <li>{@code CAN_CLICK}: clicking the map fires the laser at the map coordinate under the
 *       cursor; {@code SHOW_COORDS} shows that coordinate as a tooltip;</li>
 *   <li>WASD pans the map by 50 blocks and restarts the scan.</li>
 * </ul>
 *
 * <p>The old GUI blitted 40,000 one-pixel quads per frame. The port keeps one 200x200 dynamic
 * texture instead: rows are written as they are scanned and uploaded once per frame when dirty.
 */
public class SatInterfaceScreen extends Screen implements SatRefreshable {

    private static final ResourceLocation BACKGROUND = new ResourceLocation("hbm1201machine",
        "textures/gui/satellites/gui_sat_interface.png");
    private static final int SIZE = 216;
    private static final int MAP = 200;
    private static final int MAP_X = 8;
    private static final int MAP_Y = 8;
    /** One scan row every 25 ms (old {@code lastMilli + 25}). */
    private static final long SCAN_INTERVAL_MS = 25L;
    private static final int PAN_STEP = 50;
    private static final AtomicInteger TEXTURE_IDS = new AtomicInteger();

    private static final int EMPTY = 0;
    private static final int BLIP_NEUTRAL = 5;
    private static final int BLIP_MOB = 6;
    private static final int BLIP_PLAYER = 7;

    private final int freq;
    private int centerX;
    private int centerZ;

    private int scanPos;
    private long lastScan;

    private final NativeImage image;
    private final DynamicTexture texture;
    private final ResourceLocation textureId;
    private boolean dirty;
    private boolean released;
    /** GL id that currently owns 200x200 storage (changes after a resource reload releases it). */
    private int preparedTextureId;
    /** Satellite signature of the last panel packet; only a real change restarts the scan. */
    private ResourceLocation lastType;
    private SatelliteInterface lastIface = SatelliteInterface.NONE;
    private java.util.Set<SatelliteAction> lastActions = java.util.Set.of();
    private int lastFreq = -1;

    public SatInterfaceScreen(int freq) {
        super(Component.translatable("gui.hbm1201machine.sat_interface"));
        this.freq = freq;
        this.image = new NativeImage(MAP, MAP, false);
        this.image.fillRect(0, 0, MAP, MAP, 0);
        this.texture = new DynamicTexture(this.image);
        this.textureId = new ResourceLocation(Hbm1201machine.MODID,
            "dynamic/sat_map_" + TEXTURE_IDS.incrementAndGet());
        this.preparedTextureId = this.texture.getId();
        Minecraft.getInstance().getTextureManager().register(this.textureId, this.texture);
    }

    @Override
    protected void init() {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            this.centerX = Mth.floor(player.getX());
            this.centerZ = Mth.floor(player.getZ());
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (!released) {
            released = true;
            Minecraft.getInstance().getTextureManager().release(this.textureId);
        }
    }

    /**
     * Panel packets arrive every two ticks while the item is held (old {@code onUpdate}), so this
     * must NOT restart the scan on every packet: the 200-row sweep takes ~5 s and a reset every
     * 100 ms left the map/ore map permanently blank. Only a different satellite restarts it.
     */
    @Override
    public void refreshSatellite() {
        ResourceLocation type = SatClientData.typeId();
        SatelliteInterface iface = SatClientData.iface();
        java.util.Set<SatelliteAction> actions = SatClientData.actions();
        int freq = SatClientData.freq();
        if (java.util.Objects.equals(type, lastType) && iface == lastIface
            && freq == lastFreq && actions.equals(lastActions)) {
            return;
        }
        this.lastType = type;
        this.lastIface = iface;
        this.lastFreq = freq;
        this.lastActions = java.util.Set.copyOf(actions);
        resetScan();
    }

    private void resetScan() {
        scanPos = 0;
        lastScan = 0L;
        image.fillRect(0, 0, MAP, MAP, 0);
        dirty = true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        int left = (this.width - SIZE) / 2;
        int top = (this.height - SIZE) / 2;
        graphics.blit(BACKGROUND, left, top, 0, 0, SIZE, SIZE);

        if (SatClientData.typeId() == null) {
            // Old drawNotConnected: sheet (0, 216, 121x12), centred.
            graphics.blit(BACKGROUND, (this.width - 121) / 2, (this.height - 12) / 2,
                0, 216, 121, 12);
        } else if (SatClientData.iface() != SatelliteInterface.PANEL) {
            // Old drawNoService: sheet (0, 228, 77x12), centred.
            graphics.blit(BACKGROUND, (this.width - 77) / 2, (this.height - 12) / 2,
                0, 228, 77, 12);
        } else {
            Level level = Minecraft.getInstance().level;
            Player player = Minecraft.getInstance().player;
            if (level != null && player != null) {
                if (SatClientData.has(SatelliteAction.HAS_MAP)) {
                    scanRow(level, false);
                }
                if (SatClientData.has(SatelliteAction.HAS_ORES)) {
                    scanRow(level, true);
                }
                if (dirty) {
                    dirty = false;
                    uploadTexture();
                }
                if (SatClientData.has(SatelliteAction.HAS_MAP)
                    || SatClientData.has(SatelliteAction.HAS_ORES)) {
                    graphics.blit(textureId, left + MAP_X, top + MAP_Y, 0, 0, MAP, MAP, MAP, MAP);
                }
                if (SatClientData.has(SatelliteAction.HAS_RADAR)) {
                    drawRadar(graphics, level, player, left, top);
                }
                if (SatClientData.has(SatelliteAction.SHOW_COORDS)) {
                    drawCoordTooltip(graphics, left, top, mouseX, mouseY);
                }
            }
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /**
     * Uploads the 200x200 image. A resource reload (F3+T) or {@code TextureManager.release} can
     * drop the GL name while this screen is open; the {@link DynamicTexture} then hands out a fresh
     * id without storage, so re-allocate it before uploading.
     */
    private void uploadTexture() {
        int id = this.texture.getId();
        if (id != this.preparedTextureId) {
            TextureUtil.prepareImage(id, MAP, MAP);
            this.preparedTextureId = id;
        }
        this.texture.upload();
    }

    // ------------------------------------------------------------------ scanning

    /** Old {@code drawMap} / {@code drawScan}: one 200-block row per 25 ms. */
    private void scanRow(Level level, boolean ores) {
        long now = System.currentTimeMillis();
        if (lastScan + SCAN_INTERVAL_MS >= now) {
            return;
        }
        lastScan = now;
        int pos = scanPos;
        int z = centerZ + pos - MAP / 2;
        for (int i = 0; i < MAP; i++) {
            int x = centerX + i - MAP / 2;
            int color = ores ? scanColumnForOre(level, x, z) : surfaceColor(level, x, z);
            setPixel(i, pos, color);
        }
        dirty = true;
        if (++scanPos >= MAP) {
            scanPos = 0;
        }
    }

    /** Old {@code drawMap}: {@code top solid - 1} → the block's map colour. */
    private static int surfaceColor(Level level, int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
            return EMPTY;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = level.getBlockState(pos);
        return state.getMapColor(level, pos).col;
    }

    /**
     * Old {@code drawScan}: top-down until an ore block, tinted by material. The old world topped
     * out at y=255; starting at the terrain surface is equivalent for ores and saves the empty sky
     * of the 1.20.1 build height.
     */
    private static int scanColumnForOre(Level level, int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
            return EMPTY;
        }
        int start = Math.min(level.getMaxBuildHeight() - 1,
            level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z));
        for (int y = start; y >= level.getMinBuildHeight(); y--) {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (state.isAir()) {
                continue;
            }
            int color = oreColor(state.getBlock().asItem().getDefaultInstance());
            if (color != EMPTY) {
                return color;
            }
        }
        return EMPTY;
    }

    /** Old {@code getColorFromBlock} / {@code isOre}, keyed by the {@code ores/<material>} tags. */
    private static int oreColor(ItemStack stack) {
        if (stack.isEmpty()) {
            return EMPTY;
        }
        for (TagKey<Item> tagKey : stack.getTags().toList()) {
            ResourceLocation tag = tagKey.location();
            String path = tag.getPath();
            if (!path.startsWith("ores/")) {
                continue;
            }
            int color = colorForMaterial(path.substring("ores/".length()));
            if (color != EMPTY) {
                return color;
            }
        }
        return EMPTY;
    }

    /** The old ore dictionary colour table (values copied from {@code getColorFromBlock}). */
    private static int colorForMaterial(String material) {
        return switch (material) {
            case "coal" -> 0x333333;
            case "iron" -> 11709074;
            case "gold" -> 16770144;
            case "silver" -> 15066597;
            case "diamond" -> 7263727;
            case "emerald" -> 7141206;
            case "lapis", "lapis_lazuli" -> 601978;
            case "redstone" -> 15007744;
            case "tin" -> 10524567;
            case "copper" -> 13722120;
            case "lead" -> 3689320;
            case "aluminium", "aluminum" -> 14408667;
            case "tungsten" -> 0x333333;
            case "titanium" -> 14540253;
            case "uranium" -> 4083516;
            case "beryllium" -> 9342333;
            case "sulfur" -> 10195721;
            case "salpeter", "niter" -> 10854557;
            case "fluorite" -> 0xFFFFFF;
            case "schrabidium" -> 1900543;
            case "rare_earth", "rare" -> 16764057;
            // Any other ore keeps the old neutral "unknown ore" colour.
            default -> 12189871;
        };
    }

    private void setPixel(int x, int z, int rgb) {
        int abgr = rgb == EMPTY
            ? 0
            : 0xFF000000 | ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF);
        image.setPixelRGBA(x, z, abgr);
    }

    // -------------------------------------------------------------------- radar

    /** Old {@code drawRadar}: 8x8 sprites from (216, 8*t) inside a 200-block window. */
    private void drawRadar(GuiGraphics graphics, Level level, Player player, int left, int top) {
        AABB box = new AABB(centerX - 100.0D, level.getMinBuildHeight(), centerZ - 100.0D,
            centerX + 100.0D, level.getMaxBuildHeight(), centerZ + 100.0D);
        List<Entity> entities = level.getEntities(player, box);
        for (Entity entity : entities) {
            if (entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight() < 0.5D) {
                continue;
            }
            int x = (int) ((entity.getX() - centerX) / 201.0D * 192.0D) - 4;
            int z = (int) ((entity.getZ() - centerZ) / 201.0D * 192.0D) - 4 - 9;
            int type = BLIP_NEUTRAL;
            if (entity instanceof Mob) {
                type = BLIP_MOB;
            }
            if (entity instanceof Player) {
                type = BLIP_PLAYER;
            }
            graphics.blit(BACKGROUND, left + 108 + x, top + 117 + z, 216, 8 * type, 8, 8);
        }
    }

    // -------------------------------------------------------------- interaction

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !SatClientData.has(SatelliteAction.CAN_CLICK)
            || !insideMap(mouseX, mouseY)) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        Minecraft.getInstance().getSoundManager().play(
            SimpleSoundInstance.forUI(ModSounds.TECH_BLEEP.get(), 1.0F));
        Network.CHANNEL.sendToServer(new SatLaserPacket(
            toWorldX(mouseX), toWorldZ(mouseY), this.freq));
        return true;
    }

    private void drawCoordTooltip(GuiGraphics graphics, int left, int top, int mouseX,
                                  int mouseY) {
        if (!insideMap(mouseX, mouseY)) {
            return;
        }
        graphics.renderTooltip(this.font,
            Component.literal(toWorldX(mouseX) + " / " + toWorldZ(mouseY)), mouseX, mouseY);
    }

    private boolean insideMap(double mouseX, double mouseY) {
        int left = (this.width - SIZE) / 2;
        int top = (this.height - SIZE) / 2;
        return mouseX >= left + MAP_X && mouseX < left + MAP_X + MAP
            && mouseY >= top + MAP_Y && mouseY < top + MAP_Y + MAP;
    }

    /** Old: {@code x + mouseX - guiLeft - 8 - 100}. */
    private int toWorldX(double mouseX) {
        return centerX + (int) (mouseX - (this.width - SIZE) / 2) - MAP_X - MAP / 2;
    }

    private int toWorldZ(double mouseY) {
        return centerZ + (int) (mouseY - (this.height - SIZE) / 2) - MAP_Y - MAP / 2;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        switch (keyCode) {
            case GLFW.GLFW_KEY_W -> centerZ -= PAN_STEP;
            case GLFW.GLFW_KEY_S -> centerZ += PAN_STEP;
            case GLFW.GLFW_KEY_A -> centerX -= PAN_STEP;
            case GLFW.GLFW_KEY_D -> centerX += PAN_STEP;
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        resetScan();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
