package com.fireflytech.core.api.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Per-machine-instance behaviour (D24 stage 2). A fresh instance is created per block entity, so a
 * behaviour may keep its own state (heat, progress, ...) without touching the shared definition.
 * The generic machine base forwards tick/save/load/menu calls here; machines without a behaviour
 * stay passive skeletons.
 *
 * <p>The host is a {@link MachineHost}, not a content module's concrete block entity, so addons can
 * implement behaviours without depending on {@code hbm1201machine}.
 */
public interface MachineBehavior {

    default void serverTick(MachineHost be) {}

    default void clientTick(MachineHost be) {}

    /** Called once when the block entity is loaded (chunk load / placement). */
    default void onLoad(MachineHost be) {}

    /** Called when the block entity is removed or its chunk unloads. */
    default void onUnload(MachineHost be) {}

    /**
     * Weak/strong redstone output reported by the machine block, 0..15 (old radars drove redstone
     * from their target list). The block forwards this to {@code getSignal}/{@code getDirectSignal}.
     */
    default int analogOutputSignal(MachineHost be) {
        return 0;
    }

    default boolean hasMenu() {
        return false;
    }

    @Nullable
    default AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return null;
    }

    default void save(CompoundTag tag, MachineHost be) {}

    default void load(CompoundTag tag, MachineHost be) {}

    /** Fluid storage exposed as the Forge {@code FLUID_HANDLER} capability and fluid-net terminal. */
    @Nullable
    default IFluidHandler fluidHandler() {
        return null;
    }

    /**
     * Side-aware fluid handler handed to the capability provider. Default falls back to the
     * unsided handler; machines use {@link com.fireflytech.core.api.fluid.SidedFluidHandler} or
     * {@link com.fireflytech.core.api.fluid.FluidSideView} to restrict fill/drain per face.
     */
    @Nullable
    default IFluidHandler fluidHandler(@Nullable Direction side) {
        return fluidHandler();
    }

    /** Per-face fluid access mode, or {@code null} when this behavior is not configurable. */
    @Nullable
    default com.fireflytech.core.api.fluid.FluidSideMode fluidSideMode(Direction side) {
        return null;
    }

    /** Set the per-face mode; returns false when unsupported. */
    default boolean setFluidSideMode(Direction side,
                                    com.fireflytech.core.api.fluid.FluidSideMode mode) {
        return false;
    }

    /**
     * Fluid handler exposed by one old-HBM port cell, after applying that port's configured
     * input/output faces. Defaults to the master's side handler. Port cells pass their master and
     * master-local offset; returning {@code null} makes the port expose nothing.
     */
    @Nullable
    default IFluidHandler fluidHandlerForPort(MachineHost be, net.minecraft.core.BlockPos offset,
                                              @Nullable Direction side) {
        return fluidHandler(side);
    }

    /**
     * Direction this port declares to the fluid network (分析/212). The default derives it from
     * the port handler; behaviours that know their tank roles should override it so an input port
     * is never probed as a provider.
     */
    default com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
        MachineHost be, BlockPos offset, @Nullable Direction side) {
        return com.fireflytech.core.api.fluid.FluidHandlers.roleOf(
            fluidHandlerForPort(be, offset, side));
    }

    /**
     * Right-click with a fluid identifier. Return true when the behavior handled it (the caller
     * consumes the click). Used by GUI-less machines whose input type is changed in-world, e.g.
     * the fraction tower's bottom segment.
     */
    default boolean onFluidIdentifier(MachineHost be, ItemStack identifier, Player player) {
        return false;
    }

    /**
     * Plain right-click on the machine before the menu opens. GUI-less machines use it for item
     * interactions (e.g. the sawmill inserts a sawblade / hands outputs back). Return true when the
     * click was handled; the caller then consumes it.
     */
    default boolean onUse(MachineHost be, Player player,
                          net.minecraft.world.InteractionHand hand, Direction side) {
        return false;
    }

    /**
     * Legacy tool action (old {@code IToolable.onScrew}). The machine block calls this before the
     * menu opens when the held item implements {@link MachineTool}. Behaviours keep their existing
     * sneak + empty-hand path and add the tool entry point beside it; returning true consumes the
     * click and (for damageable tools) costs one durability.
     */
    default boolean onToolUse(MachineHost be, Player player,
                              net.minecraft.world.InteractionHand hand, MachineToolType tool,
                              Direction side) {
        return false;
    }

    /**
     * True when a right-click with this stack (often a {@code BlockItem}) belongs to
     * {@link #onUse} and must not fall through to normal block placement — e.g. the sawmill's
     * logs/planks/saplings are block items but are its inputs. Side-safe: inspect the stack/level
     * only, never mutate.
     */
    default boolean interceptsPlacement(MachineHost be, ItemStack stack) {
        return false;
    }

    /** Primary fluid network this machine belongs to (legacy single-fluid callers). */
    @Nullable
    default Fluid fluidType() {
        return null;
    }

    /** All fluid networks this machine should register terminals on (generic tanks return many). */
    default List<Fluid> fluidTypes() {
        Fluid fluid = fluidType();
        return fluid == null ? List.of() : List.of(fluid);
    }

    /**
     * Fluids this exact port cell serves (分析/213). A multi-fluid machine can split its ports:
     * the condenser/tower registers spent steam only on input ports and water only on output
     * ports, so the two fluid graphs never share a terminal.
     */
    default List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return fluidTypes();
    }

    /** Fluids the master cell registers; multiblocks whose ports are separate return empty. */
    default List<Fluid> fluidTypesForMaster(MachineHost be) {
        return fluidTypes();
    }

    /** Machine inventory exposed as the Forge {@code ITEM_HANDLER} capability. */
    @Nullable
    default IItemHandler itemHandler() {
        return null;
    }

    /**
     * Side-aware item handler handed to the capability provider. Default falls back to the
     * unsided handler; machines use {@link SidedItemHandler} to restrict insert/extract per face.
     */
    @Nullable
    default IItemHandler itemHandler(@Nullable Direction side) {
        return itemHandler();
    }

    /**
     * Inventory bound by a declarative GUI (分析/241 P3). Defaults to the unsided handler; the
     * menu uses the raw slots so upgrade/filter slots remain visible to the player.
     */
    @Nullable
    default IItemHandler menuInventory() {
        return itemHandler();
    }

    /**
     * Per-face connection rules for this machine instance (分析/243). Default: every face exposes
     * every capability. A face that does not connect returns no Forge capability, so pipes and
     * cables do not attach there. Runtime player configuration narrows this further (P2b).
     */
    default MachineFaceSpec faceSpec() {
        return MachineFaceSpec.ALL;
    }

    /** Hand-insert hook (right-click with an item); default rejects everything. */
    default ItemStack insertItem(MachineHost be, ItemStack stack) {
        return stack;
    }

    /**
     * Called just before the machine block is removed by a player (after the master's loot
     * table). Behaviours use it to drop state the item inventory cannot represent, e.g. the
     * foundry blocks turn their molten buffer into a scrap item (old {@code breakBlock}).
     */
    default void onBroken(MachineHost be, net.minecraft.world.level.Level level, BlockPos pos) {}
}
