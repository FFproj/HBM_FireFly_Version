package com.fireflytech.core.client.network;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Client-side state and renderer for {@link com.fireflytech.core.common.network.MachineStatusPacket}.
 * The server sends a snapshot every few ticks while the player looks at a machine; the panel
 * disappears shortly after the packets stop.
 */
public final class MachineStatusClientHandler {

    private static final long VISIBLE_MS = 750L;
    private static final int X = 8;
    private static final int Y = 8;

    private static BlockPos pos;
    private static String title = "";
    private static List<String> lines = List.of();
    private static long expiresAt;

    private MachineStatusClientHandler() {
    }

    public static void show(BlockPos target, String titleText, List<String> bodyLines) {
        pos = target;
        title = titleText == null ? "" : titleText;
        lines = bodyLines == null ? List.of() : bodyLines;
        expiresAt = Util.getMillis() + VISIBLE_MS;
    }

    public static void render(GuiGraphics graphics) {
        if (pos == null || title.isEmpty() || Util.getMillis() > expiresAt) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;

        int width = mc.font.width(title);
        for (String line : lines) width = Math.max(width, mc.font.width(line));
        width += 12;
        int height = 12 + lines.size() * 10 + 4;

        int right = Math.min(X + width, mc.getWindow().getGuiScaledWidth() - 4);
        int bottom = Math.min(Y + height, mc.getWindow().getGuiScaledHeight() - 4);

        graphics.fill(X - 1, Y - 1, right + 1, bottom + 1, 0xFF3A3A3A);
        graphics.fill(X, Y, right, bottom, 0xC0101010);
        graphics.fill(X, Y, right, Y + 1, 0xFFFFD24A);
        graphics.drawString(mc.font, Component.literal(title), X + 6, Y + 5, 0xFFFFD24A, true);

        int lineY = Y + 17;
        for (String line : lines) {
            if (lineY + 9 > bottom) break;
            graphics.drawString(mc.font, line, X + 6, lineY, 0xFFFFFF, true);
            lineY += 10;
        }
    }
}
