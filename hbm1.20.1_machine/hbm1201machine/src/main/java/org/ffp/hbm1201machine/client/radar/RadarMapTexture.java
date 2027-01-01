package org.ffp.hbm1201machine.client.radar;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.Hbm1201machine;

import java.util.HashMap;
import java.util.Map;

/**
 * One 200x200 terrain-map texture per radar, rebuilt from {@link RadarMapClientData} when its
 * version changes. The old GUI drew 40,000 coloured quads every frame; a single dynamic texture
 * keeps the per-frame cost at one blit.
 */
public final class RadarMapTexture {

    private static final int SIZE = RadarMapClientData.SIZE;
    private static final Map<BlockPos, RadarMapTexture> CACHE = new HashMap<>();

    private final BlockPos pos;
    private final NativeImage image;
    private final DynamicTexture texture;
    private final ResourceLocation id;
    private int version = -1;

    private RadarMapTexture(BlockPos pos) {
        this.pos = pos.immutable();
        this.image = new NativeImage(SIZE, SIZE, false);
        this.image.fillRect(0, 0, SIZE, SIZE, 0);
        this.texture = new DynamicTexture(this.image);
        this.id = new ResourceLocation(Hbm1201machine.MODID, "dynamic/radar_map_"
            + this.pos.getX() + "_" + this.pos.getY() + "_" + this.pos.getZ());
        Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
    }

    public static RadarMapTexture of(BlockPos pos) {
        return CACHE.computeIfAbsent(pos.immutable(), RadarMapTexture::new);
    }

    public ResourceLocation id() {
        return id;
    }

    /** Rebuilds the image from the client mirror when new slices arrived. */
    public void update(byte[] map) {
        int current = RadarMapClientData.version(pos);
        if (map == null || current == version) {
            return;
        }
        version = current;
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                int height = map[z * SIZE + x] & 0xFF;
                int green = height <= 0 ? 0 : Math.min(255, (height - 50) * 255 / 78);
                image.setPixelRGBA(x, z, 0xFF000000 | (green << 8));
            }
        }
        // Re-register in case a resource reload released the dynamic texture.
        Minecraft.getInstance().getTextureManager().register(id, texture);
        texture.upload();
    }
}
