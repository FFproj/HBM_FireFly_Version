package org.ffp.hbmaddontemplate;

import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.common.menu.BaseMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Reference custom menu for the Machine Kit template (分析/241 P3 escape hatch). Unlike
 * {@code demo_processing_machine}'s declarative GUI, this machine declares {@code customMenu}, so
 * the addon owns the slots and the screen. The menu type comes from
 * {@link com.fireflytech.core.api.machine.MachineHandle#customMenuType(Class)}.
 */
public final class DemoMachineMenu extends BaseMenu {

    public static final int SLOT_X = 80;
    public static final int SLOT_Y = 35;
    public static final int PLAYER_INV_Y = 84;

    public DemoMachineMenu(int windowId, Inventory inventory, @Nullable MachineHost host) {
        super(AddonTemplate.DEMO_MACHINE.customMenuType(DemoMachineMenu.class), windowId);
        MachineBehavior behavior = host == null ? null : host.behavior();
        IItemHandler handler = behavior == null ? null : behavior.menuInventory();
        if (handler == null) {
            // Client menu built before the block entity is visible: keep the same slot count.
            handler = new ItemStackHandler(1);
        }
        if (handler.getSlots() > 0) {
            addSlot(new SlotItemHandler(handler, 0, SLOT_X, SLOT_Y));
        }
        addPlayerInventory(inventory, PLAYER_INV_Y);
    }
}
