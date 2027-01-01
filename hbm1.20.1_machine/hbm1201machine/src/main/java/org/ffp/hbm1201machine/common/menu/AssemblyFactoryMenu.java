package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.AssemblyFactoryBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the assembly factory (old {@code ContainerMachineAssemblyFactory}, 256x240). */
public class AssemblyFactoryMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = AssemblyFactoryBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final AssemblyFactoryBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle water;
    private final MenuDataBuilder.Handle lps;
    private final MenuDataBuilder.Handle[] progress = new MenuDataBuilder.Handle[4];
    private final MenuDataBuilder.Handle[] duration = new MenuDataBuilder.Handle[4];
    private final MenuDataBuilder.Handle[] inputAmount = new MenuDataBuilder.Handle[4];
    private final MenuDataBuilder.Handle[] inputFluid = new MenuDataBuilder.Handle[4];
    private final MenuDataBuilder.Handle[] outputAmount = new MenuDataBuilder.Handle[4];
    private final MenuDataBuilder.Handle[] outputFluid = new MenuDataBuilder.Handle[4];

    public AssemblyFactoryMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public AssemblyFactoryMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ASSEMBLY_FACTORY.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof AssemblyFactoryBehavior factory ? factory : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(AssemblyFactoryBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        for (int i = 0; i < 4; i++) {
            int module = i;
            progress[i] = builder.intValue(
                () -> behavior == null ? 0 : behavior.progress(module));
            duration[i] = builder.intValue(
                () -> behavior == null ? 0 : behavior.duration(module));
        }
        for (int i = 0; i < 4; i++) {
            int module = i;
            inputAmount[i] = builder.intValue(
                () -> behavior == null ? 0 : behavior.inputTank(module).getAmount());
            inputFluid[i] = builder.intValue(() -> fluidId(
                behavior == null ? null : behavior.inputTank(module).getFluid()));
            outputAmount[i] = builder.intValue(
                () -> behavior == null ? 0 : behavior.outputTank(module).getAmount());
            outputFluid[i] = builder.intValue(() -> fluidId(
                behavior == null ? null : behavior.outputTank(module).getFluid()));
        }
        this.water = builder.intValue(
            () -> behavior == null ? 0 : behavior.waterTank().getAmount());
        this.lps = builder.intValue(
            () -> behavior == null ? 0 : behavior.lpsTank().getAmount());
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerMachineAssemblyFactory coordinates.
        addSlot(new SlotItemHandler(machineInventory, AssemblyFactoryBehavior.BATTERY, 234, 112));
        addSlot(new SlotItemHandler(machineInventory, AssemblyFactoryBehavior.UPGRADE_A, 214, 149));
        addSlot(new SlotItemHandler(machineInventory, AssemblyFactoryBehavior.UPGRADE_B, 214, 167));
        addSlot(new SlotItemHandler(machineInventory, AssemblyFactoryBehavior.UPGRADE_C, 214, 185));
        for (int module = 0; module < AssemblyFactoryBehavior.MODULES; module++) {
            int col = module % 2;
            int row = module / 2;
            addSlot(new SlotItemHandler(machineInventory,
                AssemblyFactoryBehavior.schematicSlot(module), 25 + col * 109, 54 + row * 56));
            for (int r = 0; r < 2; r++) {
                for (int c = 0; c < 6; c++) {
                    addSlot(new SlotItemHandler(machineInventory,
                        AssemblyFactoryBehavior.inputStart(module) + r * 6 + c,
                        7 + col * 109 + c * 16, 20 + row * 56 + r * 16));
                }
            }
            addSlot(new OutputSlot(machineInventory,
                AssemblyFactoryBehavior.outputSlot(module), 87 + col * 109, 54 + row * 56));
        }
        addPlayerInventoryAt(inventory, 33, 158);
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
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, AssemblyFactoryBehavior.BATTERY,
                AssemblyFactoryBehavior.BATTERY + 1, false);
        } else if (stack.getItem() instanceof UpgradeItem) {
            moved = moveItemStackTo(stack, AssemblyFactoryBehavior.UPGRADE_A,
                AssemblyFactoryBehavior.UPGRADE_C + 1, false);
        } else {
            moved = false;
            for (int module = 0; module < AssemblyFactoryBehavior.MODULES && !moved; module++) {
                int start = AssemblyFactoryBehavior.inputStart(module);
                moved = moveItemStackTo(stack, start, start + AssemblyFactoryBehavior.INPUT_COUNT, false);
            }
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long power() { return longAt(data, power.index()); }
    public int progress(int module) { return data.get(progress[module].index()); }
    public int processTime(int module) { return Math.max(1, data.get(duration[module].index())); }
    public int inputAmount(int module) { return data.get(inputAmount[module].index()); }
    @Nullable public Fluid inputFluid(int module) { return FluidIds.byId(data.get(inputFluid[module].index())); }
    public int outputAmount(int module) { return data.get(outputAmount[module].index()); }
    @Nullable public Fluid outputFluid(int module) { return FluidIds.byId(data.get(outputFluid[module].index())); }
    public int water() { return data.get(water.index()); }
    public int lps() { return data.get(lps.index()); }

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
