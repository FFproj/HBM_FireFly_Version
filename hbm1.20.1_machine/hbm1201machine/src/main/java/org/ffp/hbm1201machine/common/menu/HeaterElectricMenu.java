package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.HeaterElectricBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Menu for the electric heater. It carries no item slots — the machine is fed by cables — only the
 * player inventory plus synced values: energy (FE), heat (TU), setting (0..10) and on/off.
 *
 * <p>Energy can exceed the 16-bit data-slot range (capacity 100,460 FE), so it is split across two
 * indices (low/high 16 bits); see {@link BaseMenu#longAt}. The player inventory uses the old
 * 176x204 heat-exchanger panel layout (rows at 122, hotbar at 180). Button id 0 steps the setting
 * up and id 1 steps it down (old screwdriver toggle).
 */
public class HeaterElectricMenu extends BaseMenu {

    public static final int BUTTON_SETTING_UP = 0;
    public static final int BUTTON_SETTING_DOWN = 1;

    /** Heat has no hard cap; the gauge uses this nominal full scale (old TU values stay ~10^4). */
    public static final long HEAT_DISPLAY_MAX = 100_000L;

    /** Player inventory y for the 176x204 old heat-exchanger panel. */
    private static final int PLAYER_INV_Y = 122;

    private final MachineBlockEntity be;
    @Nullable
    private final HeaterElectricBehavior behavior;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle setting;
    private final MenuDataBuilder.Handle on;

    /** Network constructor: the block position is the only extra data. */
    public HeaterElectricMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public HeaterElectricMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.HEATER_ELECTRIC.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof HeaterElectricBehavior heater ? heater : null;
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.heat = builder.longValue(
            () -> behavior == null ? 0L : behavior.getHeatStored());
        this.setting = builder.intValue(
            () -> behavior == null ? 0 : behavior.getSetting());
        this.on = builder.intValue(() -> behavior != null && behavior.isOn() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);
        addPlayerInventory(inventory, PLAYER_INV_Y);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY; // no machine slots
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        if (id == BUTTON_SETTING_UP) {
            behavior.cycleSetting();
            be.setChanged();
            return true;
        }
        if (id == BUTTON_SETTING_DOWN) {
            behavior.cycleSettingBack();
            be.setChanged();
            return true;
        }
        return false;
    }

    // --- data accessors for the screen ---

    public long energy() {
        return longAt(data, energy.index());
    }

    /** Capacity is a static def value, so the client-side block entity already knows it. */
    public long maxEnergy() {
        return be.getMaxEnergyStoredLong();
    }

    /** Heat is an uncapped int; split it so values above 32767 survive the sync. */
    public long heat() {
        return longAt(data, heat.index());
    }

    public int setting() {
        return data.get(setting.index());
    }

    public boolean isOn() {
        return data.get(on.index()) != 0;
    }

    public int maxSetting() {
        return HeaterElectricBehavior.MAX_SETTING;
    }

    /** Computed from the synced setting so the tooltip is correct on the client too. */
    public long consumptionForDisplay() {
        int setting = setting();
        return setting <= 0 ? 0L : (long) (Math.pow(setting, 1.4D) * 200.0D);
    }

    public int heatGenForDisplay() {
        return setting() * 100;
    }

}
