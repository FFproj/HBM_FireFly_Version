package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.menu.CrateMenu;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Storage crates, ported from {@code TileEntityCrateBase} subclasses. The old lock, spiders and
 * tooltip-only extras are not ported; these are plain sided inventories.
 */
public final class CrateBehavior implements MachineBehavior, StatusLineProvider {

    public enum Kind {
        IRON("crate_iron", 36, 9),
        STEEL("crate_steel", 54, 9),
        TUNGSTEN("crate_tungsten", 27, 9),
        DESH("crate_desh", 104, 13);

        private final String machine;
        private final int slots;
        private final int columns;

        Kind(String machine, int slots, int columns) {
            this.machine = machine;
            this.slots = slots;
            this.columns = columns;
        }

        public String machine() {
            return machine;
        }

        public int slots() {
            return slots;
        }

        public int columns() {
            return columns;
        }
    }

    private final Kind kind;
    private final ItemStackHandler inventory;
    private final SidedItemHandler sided;
    private boolean dirty;

    public CrateBehavior(Kind kind) {
        this.kind = kind;
        this.inventory = new ItemStackHandler(kind.slots) {
            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return true;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }

            @Override
            protected void onContentsChanged(int slot) {
                dirty = true;
            }
        };
        this.sided = SidedItemHandler.builder(inventory)
            .insertAllSides(0, kind.slots - 1)
            .extractAllSides(0, kind.slots - 1)
            .build();
    }

    public Kind kind() { return kind; }
    public ItemStackHandler inventory() { return inventory; }

    @Override
    public void serverTick(MachineHost be) {
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    @Override
    public IItemHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new CrateMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of("§7Slots: §f" + kind.slots);
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
    }
}
