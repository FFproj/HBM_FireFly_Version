package org.ffp.hbm1201machine.client.network;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.List;

/** Client-only particle highlight for the network analyzer (never loaded on a dedicated server). */
public final class NetworkAnalyzerClientHandler {

    private NetworkAnalyzerClientHandler() {
    }

    public static void highlight(List<BlockPos> positions, int color) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;

        float red = ((color >> 16) & 0xFF) / 255.0F;
        float green = ((color >> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(red, green, blue), 1.2F);

        for (BlockPos pos : positions) {
            for (int i = 0; i < 2; i++) {
                double x = pos.getX() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.6D;
                double y = pos.getY() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.6D;
                double z = pos.getZ() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.6D;
                level.addParticle(dust, x, y, z, 0.0D, 0.0D, 0.0D);
            }
        }
    }
}
