package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.SoyuzCapsuleMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntitySoyuzCapsule}: a 19-slot capsule inventory (18 cargo + 1 module slot).
 * Re-entry/landing ({@code EntitySoyuzCapsule}) is not ported; the block is a container shell.
 */
public final class SoyuzCapsuleBehavior implements MachineBehavior {

    public static final String MACHINE = "soyuz_capsule";
    public static final int SLOT_COUNT = 19;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT);

    public ItemStackHandler inventory() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return inventory;
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new SoyuzCapsuleMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
    }
}
