package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.Minecraft;

/** Client-only entry point used through {@code DistExecutor} from the item. */
public final class SatScreens {

    private SatScreens() {
    }

    public static void open(boolean coord, int freq) {
        Minecraft minecraft = Minecraft.getInstance();
        // Separate statements: a reference-typed ternary is rewritten by the devmonitor
        // instrumentation into a java.lang.Object merge and fails verification (界面打开崩溃).
        if (coord) {
            minecraft.setScreen(new SatCoordScreen(freq));
        } else {
            minecraft.setScreen(new SatInterfaceScreen(freq));
        }
    }
}
