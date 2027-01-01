package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.reactor.pwr.PwrControllerBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerPWR}: fuel in (slot 0), hot fuel out (slot 1), fluid identifier (slot 2).
 * The GUI is 176x188 and the player inventory sits at y=106 / hotbar 164.
 */
public class PwrMenu extends BaseMenu {

    private final PwrControllerBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle coreHeat;
    private final MenuDataBuilder.Handle coreCapacity;
    private final MenuDataBuilder.Handle hullHeat;
    private final MenuDataBuilder.Handle hullCapacity;
    private final MenuDataBuilder.Handle flux;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle processTime;
    private final MenuDataBuilder.Handle rodLevel;
    private final MenuDataBuilder.Handle rodTarget;
    private final MenuDataBuilder.Handle fuelIndex;
    private final MenuDataBuilder.Handle amountLoaded;
    private final MenuDataBuilder.Handle rodCount;
    private final MenuDataBuilder.Handle coolant;
    private final MenuDataBuilder.Handle hot;

    public PwrMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (PwrControllerBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public PwrMenu(int windowId, Inventory inventory, @Nullable PwrControllerBlockEntity be) {
        super(ModMenus.PWR_CONTROLLER.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.coreHeat = builder.longValue(() -> be == null ? 0L : be.coreHeat());
        this.coreCapacity = builder.longValue(() -> be == null ? 1L : be.coreHeatCapacity());
        this.hullHeat = builder.longValue(() -> be == null ? 0L : be.hullHeat());
        this.hullCapacity = builder.longValue(() -> be == null ? 1L : be.hullHeatCapacity());
        this.flux = builder.longValue(() -> be == null ? 0L : (long) (be.flux() * 100.0D));
        this.progress = builder.longValue(() -> be == null ? 0L : (long) be.progress());
        this.processTime = builder.longValue(() -> be == null ? 1L : (long) be.processTime());
        this.rodLevel = builder.intValue(() -> be == null ? 100 : (int) be.rodLevel());
        this.rodTarget = builder.intValue(() -> be == null ? 100 : (int) be.rodTarget());
        this.fuelIndex = builder.intValue(() -> be == null ? -1 : be.fuelIndex());
        this.amountLoaded = builder.intValue(() -> be == null ? 0 : be.amountLoaded());
        this.rodCount = builder.intValue(() -> be == null ? 0 : be.rodCount());
        this.coolant = builder.tank(() -> be == null ? null : be.coolantTank().getFluidStack(),
            () -> be == null ? 0 : be.coolantTank().getCapacity());
        this.hot = builder.tank(() -> be == null ? null : be.hotTank().getFluidStack(),
            () -> be == null ? 0 : be.hotTank().getCapacity());
        this.data = builder.build();
        addDataSlots(data);

        if (be != null) {
            // Old ContainerPWR slot coordinates.
            addSlot(new SlotItemHandler(be.inventory(), PwrControllerBlockEntity.SLOT_FUEL, 53, 5));
            addSlot(new SlotItemHandler(be.inventory(), PwrControllerBlockEntity.SLOT_HOT, 89, 32));
            addSlot(new SlotItemHandler(be.inventory(), PwrControllerBlockEntity.SLOT_FLUID, 8, 59));
        }
        addPlayerInventory(inventory, 106, 164);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null) return false;
        be.setRodTarget(id);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        if (be == null || be.getLevel() == null) return false;
        return player.distanceToSqr(be.getBlockPos().getX() + 0.5D,
            be.getBlockPos().getY() + 0.5D, be.getBlockPos().getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < 3) {
            moved = moveItemStackTo(stack, 3, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, 3, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    // --- synced values -------------------------------------------------------------------------

    public long coreHeat() { return longAt(data, coreHeat.index()); }
    public long coreCapacity() { return longAt(data, coreCapacity.index()); }
    public long hullHeat() { return longAt(data, hullHeat.index()); }
    public long hullCapacity() { return longAt(data, hullCapacity.index()); }
    public double flux() { return longAt(data, flux.index()) / 100.0D; }
    public long progress() { return longAt(data, progress.index()); }
    public long processTime() { return longAt(data, processTime.index()); }
    public int rodLevel() { return data.get(rodLevel.index()); }
    public int rodTarget() { return data.get(rodTarget.index()); }
    public int fuelIndex() { return data.get(fuelIndex.index()); }
    public int amountLoaded() { return data.get(amountLoaded.index()); }
    public int rodCount() { return data.get(rodCount.index()); }

    public long coolantAmount() { return longAt(data, coolant.index()); }
    public long coolantCapacity() { return longAt(data, coolant.index() + 2); }
    @Nullable public Fluid coolantFluid() { return FluidIds.byId(data.get(coolant.index() + 4)); }
    public long hotAmount() { return longAt(data, hot.index()); }
    public long hotCapacity() { return longAt(data, hot.index() + 2); }
    @Nullable public Fluid hotFluid() { return FluidIds.byId(data.get(hot.index() + 4)); }
}
