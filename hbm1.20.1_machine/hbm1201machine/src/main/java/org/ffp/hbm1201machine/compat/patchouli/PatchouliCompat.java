package org.ffp.hbm1201machine.compat.patchouli;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.ffp.hbm1201machine.Hbm1201machine;

import java.lang.reflect.Method;

/**
 * Soft bridge to Patchouli. Kept reflection-only on purpose: the port must build and run
 * without Patchouli installed, so no Patchouli type may appear in our class signatures.
 */
public final class PatchouliCompat {

    private static final String API_CLASS = "vazkii.patchouli.api.PatchouliAPI";
    private static final String API_IFACE = "vazkii.patchouli.api.PatchouliAPI$IPatchouliAPI";

    private static boolean initialized;
    private static Object api;
    private static Method openBookGui;

    private PatchouliCompat() {
    }

    private static synchronized boolean init() {
        if (initialized) return api != null && openBookGui != null;
        initialized = true;
        try {
            Class<?> apiClass = Class.forName(API_CLASS);
            Object instance = apiClass.getMethod("get").invoke(null);
            Class<?> apiInterface = Class.forName(API_IFACE);
            Method method = apiInterface.getMethod("openBookGUI",
                ServerPlayer.class, ResourceLocation.class);
            api = instance;
            openBookGui = method;
            return true;
        } catch (Throwable t) {
            Hbm1201machine.LOGGER.warn("[guide] Patchouli API unavailable: {}", t.toString());
            return false;
        }
    }

    /** Opens {@code bookId} for {@code player}; returns false when Patchouli could not be used. */
    public static boolean openGuide(ServerPlayer player, ResourceLocation bookId) {
        if (!init()) return false;
        try {
            openBookGui.invoke(api, player, bookId);
            return true;
        } catch (Throwable t) {
            Hbm1201machine.LOGGER.warn("[guide] Failed to open Patchouli book {}: {}",
                bookId, t.toString());
            return false;
        }
    }
}
