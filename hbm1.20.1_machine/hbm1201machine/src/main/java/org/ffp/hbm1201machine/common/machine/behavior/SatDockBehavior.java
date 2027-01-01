package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.satellite.ISatChip;
import com.fireflytech.core.api.satellite.Satellite;
import com.fireflytech.core.common.satellite.SatelliteManager;
import com.fireflytech.core.common.satellite.SatelliteSavedData;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.config.FeatureConfig;
import org.ffp.hbm1201machine.common.entity.EntityMinerRocket;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.menu.SatDockMenu;
import org.ffp.hbm1201machine.common.satellite.MinerCargo;
import org.ffp.hbm1201machine.common.satellite.MinerSatellite;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityMachineSatDock}:
 * <ul>
 *   <li>slot 15 holds the miner chip; slots 0..14 are take-only cargo outputs;</li>
 *   <li>when the linked {@link MinerSatellite}'s {@code lastOp} is older than 600,000 ms, spawn an
 *       {@link EntityMinerRocket} at y=300 and refresh {@code lastOp};</li>
 *   <li>a landed rocket (mode 1, timer 50) unloads 10..15 cargo rolls into the output slots;</li>
 *   <li>a rocket whose frequency no longer matches the chip is destroyed with a small explosion;</li>
 *   <li>every tick one cargo item is pushed into each horizontal neighbour at x±2 / z±2.</li>
 * </ul>
 */
public final class SatDockBehavior implements MachineBehavior {

    public static final String MACHINE = "sat_dock";
    public static final int SLOT_COUNT = 16;
    public static final int OUTPUT_SLOTS = 15;
    public static final int CHIP_SLOT = 15;
    public static final long COOLDOWN_MS = 600_000L;
    private static final int CARGO_MIN = 10;
    private static final int CARGO_EXTRA = 6;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided;

    private boolean dirty;

    public SatDockBehavior() {
        SidedItemHandler.Builder builder = SidedItemHandler.builder(inventory);
        for (Direction side : Direction.values()) {
            builder.extractRange(side, 0, OUTPUT_SLOTS);
        }
        this.sided = builder.build();
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    @Override
    public void serverTick(MachineHost be) {
        if (!(be.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = be.getBlockPos();
        AABB area = new AABB(
            pos.getX() + 0.25D, pos.getY() + 0.75D, pos.getZ() + 0.25D,
            pos.getX() + 0.75D, pos.getY() + 2.0D, pos.getZ() + 0.75D);
        // Feature gate (分析/1030): the dock is inert when asteroid mining is disabled, and a
        // miner rocket already in flight is removed so it cannot deliver cargo later.
        if (!FeatureConfig.miningEnabled()) {
            for (EntityMinerRocket rocket : level.getEntitiesOfClass(EntityMinerRocket.class, area)) {
                rocket.discard();
            }
            return;
        }
        SatelliteSavedData data = SatelliteManager.data(level);
        ItemStack chip = inventory.getStackInSlot(CHIP_SLOT);
        boolean hasChip = !chip.isEmpty() && chip.getItem() instanceof ISatChip;
        int chipFreq = ISatChip.getFreqS(chip);

        if (hasChip) {
            Satellite satellite = data.getSatFromFreq(chipFreq);
            if (satellite instanceof MinerSatellite miner
                && miner.lastOp + COOLDOWN_MS < System.currentTimeMillis()) {
                spawnRocket(level, pos, chipFreq);
                miner.lastOp = System.currentTimeMillis();
                data.setDirty();
            }
        }

        for (EntityMinerRocket rocket : level.getEntitiesOfClass(EntityMinerRocket.class, area)) {
            if (hasChip && chipFreq != rocket.getFreq()) {
                rocket.discard();
                level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    10.0F, true, Level.ExplosionInteraction.TNT);
                break;
            }
            if (rocket.getMode() == EntityMinerRocket.MODE_LANDED && rocket.timer == 50
                && hasChip) {
                Satellite satellite = data.getSatFromFreq(chipFreq);
                if (satellite instanceof MinerSatellite miner) {
                    unloadCargo(level, miner);
                }
            }
        }

        ejectInto(level, pos.offset(2, 0, 0));
        ejectInto(level, pos.offset(-2, 0, 0));
        ejectInto(level, pos.offset(0, 0, 2));
        ejectInto(level, pos.offset(0, 0, -2));

        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void spawnRocket(ServerLevel level, BlockPos pos, int freq) {
        EntityMinerRocket rocket = ModEntities.MINER_ROCKET.get().create(level);
        if (rocket == null) {
            return;
        }
        rocket.moveTo(pos.getX() + 0.5D, 300.0D, pos.getZ() + 0.5D, 0.0F, 0.0F);
        rocket.setFreq(freq);
        level.addFreshEntity(rocket);
    }

    private void unloadCargo(ServerLevel level, MinerSatellite miner) {
        int count = CARGO_MIN + level.getRandom().nextInt(CARGO_EXTRA);
        for (int i = 0; i < count; i++) {
            addToInv(MinerCargo.roll(miner.cargoPool(), level.getRandom()));
        }
    }

    private void addToInv(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            ItemStack existing = inventory.getStackInSlot(slot);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, stack)) {
                continue;
            }
            int space = existing.getMaxStackSize() - existing.getCount();
            if (space <= 0) {
                continue;
            }
            int moved = Math.min(space, stack.getCount());
            existing.grow(moved);
            stack.shrink(moved);
            inventory.setStackInSlot(slot, existing);
            if (stack.isEmpty()) {
                return;
            }
        }
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            if (inventory.getStackInSlot(slot).isEmpty()) {
                inventory.setStackInSlot(slot, stack.copy());
                return;
            }
        }
        // All 15 output slots are full: the remainder is dropped (old dock had nowhere to put it).
    }

    private void ejectInto(ServerLevel level, BlockPos targetPos) {
        BlockEntity target = level.getBlockEntity(targetPos);
        if (target == null) {
            return;
        }
        var capability = target.getCapability(ForgeCapabilities.ITEM_HANDLER, null);
        if (!capability.isPresent()) {
            return;
        }
        IItemHandler handler = capability.orElseThrow(IllegalStateException::new);
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack one = stack.copy();
            one.setCount(1);
            for (int targetSlot = 0; targetSlot < handler.getSlots(); targetSlot++) {
                ItemStack remainder = handler.insertItem(targetSlot, one, false);
                if (remainder.isEmpty()) {
                    inventory.extractItem(slot, 1, false);
                    return;
                }
            }
        }
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new SatDockMenu(windowId, inventory, (MachineBlockEntity) be);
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
