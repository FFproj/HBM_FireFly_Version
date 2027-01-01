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
import org.ffp.hbm1201machine.common.item.DriveItem;
import org.ffp.hbm1201machine.common.menu.TapeDriveMenu;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Drive enclosure, ported from {@code TileEntityMachineTapeDrive}.
 *
 * <p>Twelve single-drive slots. Every ten ticks the enclosure looks at the ground station behind
 * it; when that station is connected to a satellite with queued drive data, empty disks are
 * replaced by the satellite's output disk (old {@code hasData/getOutputData/consumeData}).
 */
public final class TapeDriveBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_tape_drive";
    public static final int SLOT_COUNT = 12;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getItem() instanceof DriveItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(0, SLOT_COUNT - 1)
        .extractAllSides(0, SLOT_COUNT - 1)
        .build();

    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }

    @Override
    public void serverTick(MachineHost be) {
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        if (!(be.getLevel() instanceof net.minecraft.server.level.ServerLevel level)) return;
        if (level.getGameTime() % 10L != 0L) return;

        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(be.getBlockPos());
        if (!state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties
                .HORIZONTAL_FACING)) {
            return;
        }
        Direction facing = state.getValue(net.minecraft.world.level.block.state.properties
            .BlockStateProperties.HORIZONTAL_FACING);
        net.minecraft.world.level.block.entity.BlockEntity neighbor =
            level.getBlockEntity(be.getBlockPos().relative(facing.getOpposite()));
        if (!(neighbor instanceof MachineBlockEntity machine)
                || !(machine.behavior() instanceof SatLinkBehavior link)
                || !link.connected()) {
            return;
        }
        com.fireflytech.core.api.satellite.Satellite satellite =
            com.fireflytech.core.common.satellite.SatelliteManager.get(level, link.freq());
        if (satellite == null || !satellite.hasData(level)) return;

        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!(stack.getItem() instanceof DriveItem drive)) continue;
            String output = satellite.getOutputData(drive.type().id());
            if (output == null) continue;
            org.ffp.hbm1201machine.common.item.DriveType outputType =
                org.ffp.hbm1201machine.common.item.DriveType.byId(output);
            if (outputType == null) continue;
            inventory.setStackInSlot(slot,
                new ItemStack(org.ffp.hbm1201machine.common.init.ModItems.drive(outputType)));
            satellite.consumeData();
            dirty = true;
            be.setChanged();
            break;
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
        return new TapeDriveMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of("§7Drives: §f" + countDrives() + " / " + SLOT_COUNT);
    }

    private int countDrives() {
        int count = 0;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!inventory.getStackInSlot(i).isEmpty()) count++;
        }
        return count;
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
