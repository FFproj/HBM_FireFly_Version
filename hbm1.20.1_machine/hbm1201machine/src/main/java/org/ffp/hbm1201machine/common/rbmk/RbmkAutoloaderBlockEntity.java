package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkTickContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod;
import org.ffp.hbm1201machine.common.menu.RbmkAutoloaderMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * R4c autoloader: every 20 reactor ticks it looks at the fuel channel below. A cold channel
 * (hull <= 1000) swaps only when the channel is empty or its rod has fallen below {@code cycle}%
 * enrichment: the spent rod moves to the output half (slots 9..17), then a fresh input rod
 * (slots 0..8) with at least {@code cycle}% enrichment is inserted.
 */
public class RbmkAutoloaderBlockEntity extends RbmkColumnBlockEntity
    implements MenuProvider {

    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_SLOTS = 9;
    public static final int TOTAL_SLOTS = INPUT_SLOTS + OUTPUT_SLOTS;
    public static final double MAX_LOAD_HULL_HEAT = 1_000.0D;

    private final ItemStackHandler inventory = new ItemStackHandler(TOTAL_SLOTS) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot < INPUT_SLOTS && stack.getItem() instanceof ItemRbmkFuelRod;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    /** Old {@code TileEntityRBMKAutoloader.speed}: 0.005 per tick, 200 ticks per stroke. */
    public static final double PISTON_SPEED = 0.005D;
    /** Old post-retraction pause before the next attempt. */
    private static final int RETRACT_DELAY = 40;

    private enum Phase { IDLE, EXTENDING, RETRACTING }

    private Phase phase = Phase.IDLE;
    private double piston;
    private int delay;
    private int checkTimer;
    private int cycle = 50;

    public RbmkAutoloaderBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    /** Old {@code piston}: 0 at rest, 1 with the head fully lowered (4 blocks). */
    public double piston() {
        return piston;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int cycle() {
        return cycle;
    }

    public void setCycle(int value) {
        cycle = Math.max(0, Math.min(100, value));
        setChanged();
    }

    public void dropContents() {
        if (level == null) return;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.extractItem(slot, inventory.getSlotLimit(slot), false);
            if (!stack.isEmpty()) Block.popResource(level, worldPosition, stack);
        }
    }

    @Override
    public void onReactorTick(RbmkReactorView view, RbmkTickContext context) {
        super.onReactorTick(view, context);
        if (level == null || level.isClientSide) return;
        if (delay > 0) delay--;
        switch (phase) {
            case EXTENDING -> {
                piston = Math.min(1.0D, piston + PISTON_SPEED);
                // The base column only syncs when hot or dirty; an autoloader stays cold, so its
                // piston would never reach the client without an explicit push every ten ticks.
                if (level.getGameTime() % 20L == 0L) syncNow();
                if (piston >= 1.0D) {
                    piston = 1.0D;
                    transfer();
                    phase = Phase.RETRACTING;
                    syncNow();
                }
            }
            case RETRACTING -> {
                piston = Math.max(0.0D, piston - PISTON_SPEED);
                if (level.getGameTime() % 20L == 0L) syncNow();
                if (piston <= 0.0D) {
                    piston = 0.0D;
                    phase = Phase.IDLE;
                    delay = RETRACT_DELAY;
                    // Old audioLift.stopSound() + playSoundClient("hbm:door.wgh_stop").
                    level.playSound(null, worldPosition,
                        org.ffp.hbm1201machine.common.init.ModSounds.WGH_STOP.get(),
                        net.minecraft.sounds.SoundSource.BLOCKS, 2.0F, 1.0F);
                    syncNow();
                }
            }
            case IDLE -> {
                if (delay > 0) break;
                if (++checkTimer < 20) break;
                checkTimer = 0;
                if (canTransfer()) {
                    phase = Phase.EXTENDING;
                    // Old audioLift looping "hbm:door.wgh_start" while the piston moves.
                    level.playSound(null, worldPosition,
                        org.ffp.hbm1201machine.common.init.ModSounds.WGH_START.get(),
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.75F, 1.0F);
                    syncNow();
                }
            }
        }
    }

    /** Old retracted-state check: input rod (or a spent rod to pull), output space, cold channel. */
    private boolean canTransfer() {
        BlockEntity below = level.getBlockEntity(worldPosition.below());
        if (!(below instanceof RbmkFuelRodBlockEntity rod)) return false;
        if (rod.hullHeat() > MAX_LOAD_HULL_HEAT) return false;
        boolean needsSwap = !rod.hasFuel()
            || ItemRbmkFuelRod.getEnrichment(rod.rodStack()) * 100.0D < cycle;
        if (!needsSwap) return false;
        if (rod.hasFuel()) return hasOutputSpace();
        return hasInputRod();
    }

    private boolean hasInputRod() {
        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof ItemRbmkFuelRod
                && ItemRbmkFuelRod.getEnrichment(stack) * 100.0D >= cycle) {
                return true;
            }
        }
        return false;
    }

    private void transfer() {
        BlockEntity below = level.getBlockEntity(worldPosition.below());
        if (!(below instanceof RbmkFuelRodBlockEntity rod)) return;
        if (rod.hullHeat() > MAX_LOAD_HULL_HEAT) return;

        // Old TileEntityRBMKAutoloader only moves a rod when the channel is empty or the
        // current rod has fallen below the enrichment threshold. Without this check a loaded
        // input half keeps swapping fresh rods out every cycle.
        boolean needsSwap = !rod.hasFuel()
            || ItemRbmkFuelRod.getEnrichment(rod.rodStack()) * 100.0D < cycle;
        if (!needsSwap) return;

        // Pull the spent rod out first if the output half has room.
        if (rod.hasFuel() && hasOutputSpace()) {
            ItemStack spent = rod.rodStack().copy();
            rod.inventory().setStackInSlot(0, ItemStack.EMPTY);
            for (int slot = INPUT_SLOTS; slot < TOTAL_SLOTS; slot++) {
                if (inventory.getStackInSlot(slot).isEmpty()) {
                    inventory.setStackInSlot(slot, spent);
                    break;
                }
            }
        }

        // Then insert a fresh rod when the channel is empty.
        if (!rod.hasFuel()) {
            for (int slot = 0; slot < INPUT_SLOTS; slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (stack.isEmpty() || !(stack.getItem() instanceof ItemRbmkFuelRod)) continue;
                if (ItemRbmkFuelRod.getEnrichment(stack) * 100.0D < cycle) continue;
                rod.inventory().setStackInSlot(0, stack.copy());
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
                break;
            }
        }
        // A cold channel does not sync on its own either; push the new rod to the client.
        rod.syncNow();
        setChanged();
    }

    private boolean hasOutputSpace() {
        for (int slot = INPUT_SLOTS; slot < TOTAL_SLOTS; slot++) {
            if (inventory.getStackInSlot(slot).isEmpty()) return true;
        }
        return false;
    }

    @Nullable
    private AABB renderBounds;

    /** Nine-cell rack: cull by the whole column so the top does not pop out with the base. */
    @Override
    public AABB getRenderBoundingBox() {
        if (renderBounds == null) {
            renderBounds = RbmkConsoleStructure.bounds(worldPosition, Direction.EAST,
                RbmkConsoleStructure.AUTOLOADER_CELLS);
        }
        return renderBounds;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("rbmkAutoloaderItems", inventory.serializeNBT());
        tag.putDouble("rbmkAutoloaderPiston", piston);
        tag.putInt("rbmkAutoloaderPhase", phase.ordinal());
        tag.putInt("rbmkAutoloaderDelay", delay);
        tag.putInt("rbmkAutoloaderCheck", checkTimer);
        tag.putInt("rbmkAutoloaderCycle", cycle);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("rbmkAutoloaderItems")) {
            inventory.deserializeNBT(tag.getCompound("rbmkAutoloaderItems"));
        }
        piston = tag.getDouble("rbmkAutoloaderPiston");
        int phaseOrdinal = tag.getInt("rbmkAutoloaderPhase");
        phase = phaseOrdinal >= 0 && phaseOrdinal < Phase.values().length
            ? Phase.values()[phaseOrdinal] : Phase.IDLE;
        delay = tag.getInt("rbmkAutoloaderDelay");
        checkTimer = tag.getInt("rbmkAutoloaderCheck");
        cycle = tag.contains("rbmkAutoloaderCycle") ? tag.getInt("rbmkAutoloaderCycle") : 50;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_autoloader");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new RbmkAutoloaderMenu(id, playerInventory, this);
    }
}
