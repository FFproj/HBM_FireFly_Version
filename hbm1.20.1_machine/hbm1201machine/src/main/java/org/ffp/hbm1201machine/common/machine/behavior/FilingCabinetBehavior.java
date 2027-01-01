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
import org.ffp.hbm1201machine.common.menu.FilingCabinetMenu;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Old filing cabinet: eight storage slots, no drawer animation. */
public final class FilingCabinetBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "filing_cabinet";
    public static final int SLOTS = 8;

    private final ItemStackHandler inventory;
    private final SidedItemHandler sided;
    private boolean dirty;

    public FilingCabinetBehavior() {
        this.inventory = new ItemStackHandler(SLOTS) {
            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return true;
            }

            @Override
            protected void onContentsChanged(int slot) {
                dirty = true;
            }
        };
        this.sided = SidedItemHandler.builder(inventory)
            .insertAllSides(0, SLOTS - 1)
            .extractAllSides(0, SLOTS - 1)
            .build();
    }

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
        return new FilingCabinetMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of("§7Slots: §f" + SLOTS);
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
