package com.fireflytech.core.client.machine;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.MenuType;
import com.fireflytech.core.client.screen.CoreMachineScreen;
import com.fireflytech.core.common.menu.CoreMachineMenu;

/** Client-only screen registration for a kit's shared declarative GUI menu (分析/241 P3). */
public final class CoreKitMenus {

    private CoreKitMenus() {
    }

    public static void register(MenuType<CoreMachineMenu> type) {
        MenuScreens.register(type, CoreMachineScreen::new);
    }
}
