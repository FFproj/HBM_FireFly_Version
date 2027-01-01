package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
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
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.CyclotronBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineCyclotron}: 3 lanes + battery + two upgrades, 190x215. */
public class CyclotronMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = CyclotronBehavior.SLOT_COUNT;

    private static final int[][] SLOT_POS = {
        {11, 18}, {11, 36}, {11, 54},
        {101, 18}, {101, 36}, {101, 54},
        {131, 18}, {131, 36}, {131, 54},
        {168, 83}, {60, 81}, {78, 81}
    };

    private final MachineBlockEntity be;
    @Nullable
    private final CyclotronBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle water;
    private final MenuDataBuilder.Handle steam;
    private final MenuDataBuilder.Handle amat;

    public CyclotronMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public CyclotronMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.CYCLOTRON.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof CyclotronBehavior cyclotron ? cyclotron : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.water = builder.intValue(() -> behavior == null ? 0 : behavior.water().getAmount());
        this.steam = builder.intValue(() -> behavior == null ? 0 : behavior.steam().getAmount());
        this.amat = builder.intValue(() -> behavior == null ? 0 : behavior.amat().getAmount());
        this.data = builder.build();
        addDataSlots(data);

        for (int i = 0; i < MACHINE_SLOTS; i++) {
            final int index = i;
            boolean output = i >= 6 && i <= 8;
            addSlot(new SlotItemHandler(machineInventory, index,
                SLOT_POS[i][0], SLOT_POS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !output && index < 6;
                }
            });
        }
        addPlayerInventoryAt(inventory, 15, 133);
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
        } else {
            moved = moveItemStackTo(stack, 0, 6, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long power() {
        return longAt(data, power.index());
    }

    public long capacity() {
        return be.getMaxEnergyStoredLong();
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int duration() {
        return CyclotronBehavior.DURATION;
    }

    public int water() {
        return data.get(water.index());
    }

    public int steam() {
        return data.get(steam.index());
    }

    public int amat() {
        return data.get(amat.index());
    }
}
