package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.material.MoltenMaterials;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.StrandCasterBehavior;
import org.jetbrains.annotations.Nullable;

/** Strand caster menu (old {@code ContainerMachineStrandCaster}: mold + 6 outputs, 176x214). */
public class StrandCasterMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = StrandCasterBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final StrandCasterBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle amount;
    private final MenuDataBuilder.Handle capacity;
    private final MenuDataBuilder.Handle color;
    private final MenuDataBuilder.Handle water;
    private final MenuDataBuilder.Handle steam;

    public StrandCasterMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public StrandCasterMenu(int windowId, Inventory inventory, MachineHost host) {
        this(windowId, inventory, (MachineBlockEntity) host);
    }

    public StrandCasterMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.STRAND_CASTER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof StrandCasterBehavior caster ? caster : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(StrandCasterBehavior.SLOT_COUNT);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.amount = builder.intValue(() -> behavior == null ? 0 : behavior.moltenAmount());
        this.capacity = builder.intValue(() -> behavior == null ? 0 : behavior.capacity());
        this.color = builder.intValue(() -> behavior == null || behavior.moltenType() == null
            ? 0xFFFFFF : MoltenMaterials.colorOf(behavior.moltenType()));
        this.water = builder.intValue(() -> behavior == null ? 0 : behavior.water().getAmount());
        this.steam = builder.intValue(() -> behavior == null ? 0 : behavior.steam().getAmount());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, StrandCasterBehavior.MOLD_SLOT, 57, 62));
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 2; j++) {
                // Old ContainerMachineStrandCaster: 2 columns x 3 rows at (125,26), step (18,18).
                addSlot(new OutputSlot(machineInventory,
                    StrandCasterBehavior.OUTPUT_START + j + i * 2, 125 + j * 18, 26 + i * 18));
            }
        }
        addPlayerInventory(inventory, 132);
    }

    public int amount() { return data.get(amount.index()); }
    public int capacity() { return data.get(capacity.index()); }
    public int color() { return data.get(color.index()); }
    public int water() { return data.get(water.index()); }
    public int steam() { return data.get(steam.index()); }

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
        } else {
            moved = moveItemStackTo(stack, StrandCasterBehavior.MOLD_SLOT,
                StrandCasterBehavior.MOLD_SLOT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Old {@code SlotCraftingOutput}: cast items cannot be inserted by hand. */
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
