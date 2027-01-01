package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.GasCentrifugeBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineGasCent}: four outputs, identifier, upgrade, stage/UF6 readouts. */
public class GasCentrifugeMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = GasCentrifugeBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final GasCentrifugeBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle stage;
    private final MenuDataBuilder.Handle inputAmount;
    private final MenuDataBuilder.Handle outputAmount;
    private final MenuDataBuilder.Handle tankAmount;
    private final MenuDataBuilder.Handle tankFluid;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle maxEnergy;

    public GasCentrifugeMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public GasCentrifugeMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.GASCENT.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof GasCentrifugeBehavior gas ? gas : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.running = builder.intValue(() -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.stage = builder.intValue(
            () -> behavior == null ? 0 : behavior.stageId().hashCode());
        this.inputAmount = builder.longValue(() -> behavior == null ? 0L : behavior.inputAmount());
        this.outputAmount = builder.longValue(() -> behavior == null ? 0L : behavior.outputAmount());
        this.tankAmount = builder.longValue(() -> behavior == null ? 0L : behavior.tank().getAmount());
        this.tankFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.tank().getFluid()));
        this.energy = builder.longValue(() -> be.getEnergyStored());
        this.maxEnergy = builder.longValue(() -> Math.max(1, be.getMaxEnergyStored()));
        this.data = builder.build();
        addDataSlots(data);

        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                addSlot(new OutputSlot(machineInventory, j + i * 2, 71 + j * 18, 53 + i * 18));
            }
        }
        addSlot(new SlotItemHandler(machineInventory, GasCentrifugeBehavior.BATTERY, 182, 71));
        addSlot(new SlotItemHandler(machineInventory, GasCentrifugeBehavior.IDENTIFIER_SLOT, 91, 15));
        addSlot(new SlotItemHandler(machineInventory, GasCentrifugeBehavior.UPGRADE, 69, 15));
        addPlayerInventory(inventory, 122, 180);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getCapability(
                net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, GasCentrifugeBehavior.BATTERY,
                GasCentrifugeBehavior.BATTERY + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, GasCentrifugeBehavior.IDENTIFIER_SLOT,
                GasCentrifugeBehavior.IDENTIFIER_SLOT + 1, false);
        } else if (com.fireflytech.core.api.machine.UpgradeItem.class.isInstance(stack.getItem())) {
            moved = moveItemStackTo(stack, GasCentrifugeBehavior.UPGRADE,
                GasCentrifugeBehavior.UPGRADE + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() { return data.get(progress.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }
    /** Stage ids are data-driven; sync a stable hash and resolve it against the synced recipes. */
    public int stageHash() { return data.get(stage.index()); }

    public String stageName() {
        int hash = stageHash();
        if (hash == 0) return "NONE";
        if (be.getLevel() != null) {
            for (org.ffp.hbm1201machine.common.recipe.GasCentrifugeRecipe recipe
                    : be.getLevel().getRecipeManager().getAllRecipesFor(
                        org.ffp.hbm1201machine.common.init.ModRecipeTypes.GAS_CENTRIFUGE.get())) {
                if (recipe.stage().hashCode() == hash) return recipe.stage();
            }
        }
        return "?";
    }
    public int inputAmount() { return (int) longAt(data, inputAmount.index()); }
    public int outputAmount() { return (int) longAt(data, outputAmount.index()); }
    public int tankAmount() { return (int) longAt(data, tankAmount.index()); }
    @Nullable public Fluid tankFluid() { return FluidIds.byId(data.get(tankFluid.index())); }
    public int energy() { return (int) longAt(data, energy.index()); }

    /** World direction the stage output is pushed to (old cascade target: the block behind). */
    public net.minecraft.core.Direction cascadeDirection() {
        net.minecraft.world.level.block.state.BlockState state = be.getBlockState();
        net.minecraft.core.Direction facing = state.hasProperty(
            net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(
                net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
            : net.minecraft.core.Direction.NORTH;
        return facing.getOpposite();
    }

    /** True when the cascade target cell already holds another gas centrifuge. */
    public boolean cascadePartnerPresent() {
        if (be.getLevel() == null) return false;
        net.minecraft.core.BlockPos behind = be.getBlockPos().relative(cascadeDirection());
        return be.getLevel().getBlockEntity(behind)
            instanceof MachineBlockEntity other
            && other.behavior() instanceof GasCentrifugeBehavior;
    }
    public int maxEnergy() { return (int) longAt(data, maxEnergy.index()); }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }

    private static final class OutputSlot extends SlotItemHandler {
        private OutputSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
