package com.fireflytech.core.api.machine;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Escape hatch for a fully custom menu (分析/241 P3 收尾): a spec may replace the declarative
 * {@code CoreMachineMenu} with its own {@link AbstractContainerMenu}.
 *
 * <p>The kit registers one menu type per custom-menu spec; the addon's menu class must use
 * {@link MachineHandle#customMenuType()} as its menu type. Screen registration stays on the addon's
 * client setup ({@code MenuScreens.register(handle.customMenuType().get(), MyScreen::new)}), so
 * this API never references client-only classes.
 *
 * <p>{@code host} is {@code null} when the client cannot resolve the block entity (for example
 * during a detached probe); factories should tolerate that.
 */
@FunctionalInterface
public interface MachineMenuFactory {

    AbstractContainerMenu create(int windowId, Inventory inventory, @Nullable MachineHost host);
}
