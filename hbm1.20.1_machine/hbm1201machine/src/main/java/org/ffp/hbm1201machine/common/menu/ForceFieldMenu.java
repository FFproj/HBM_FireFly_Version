package org.ffp.hbm1201machine.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.ForceFieldBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerForceField} (176x168): battery (26,53), radius upgrade (89,35) and health
 * upgrade (107,35), plus the player inventory. The toggle button is menu button id 0.
 */
public class ForceFieldMenu extends BaseMenu {

    public static final int BATTERY_SLOT = 26;
    public static final int RADIUS_SLOT = 89;
    public static final int HEALTH_SLOT = 107;
    public static final int SLOT_Y = 35;
    public static final int BATTERY_Y = 53;
    public static final int TOGGLE_BUTTON = 0;

    @Nullable
    private final MachineHost host;
    @Nullable
    private final ForceFieldBehavior behavior;
    private final ContainerData data;

    public ForceFieldMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, resolve(inventory, buf.readBlockPos()));
    }

    public ForceFieldMenu(int containerId, Inventory inventory, @Nullable MachineHost host) {
        this(containerId, inventory, host,
            host != null && host.behavior() instanceof ForceFieldBehavior field ? field : null);
    }

    public ForceFieldMenu(int containerId, Inventory inventory, @Nullable MachineHost host,
                          @Nullable ForceFieldBehavior behavior) {
        super(ModMenus.FORCEFIELD.get(), containerId);
        this.host = host;
        this.behavior = behavior;
        if (behavior != null) {
            addSlot(new SlotItemHandler(behavior.inventory(), ForceFieldBehavior.BATTERY,
                BATTERY_SLOT, BATTERY_Y));
            addSlot(new SlotItemHandler(behavior.inventory(), ForceFieldBehavior.RADIUS_UPGRADE,
                RADIUS_SLOT, SLOT_Y));
            addSlot(new SlotItemHandler(behavior.inventory(), ForceFieldBehavior.HEALTH_UPGRADE,
                HEALTH_SLOT, SLOT_Y));
        }
        addPlayerInventory(inventory, 84);

        boolean client = host != null && host.getLevel() != null
            && host.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        builder.longValue(() -> host == null ? 0L : host.getEnergyStoredLong());
        builder.intValue(() -> behavior == null ? 0 : behavior.health());
        builder.intValue(() -> behavior == null ? 0 : behavior.maxHealth());
        builder.intValue(() -> behavior != null && behavior.on() ? 1 : 0);
        builder.intValue(() -> behavior == null ? 0 : behavior.cooldown());
        builder.intValue(() -> behavior == null ? 0 : (int) behavior.radius());
        builder.intValue(() -> behavior == null ? 0 : behavior.consumption());
        this.data = builder.build();
        addDataSlots(data);
    }

    @Nullable
    private static MachineHost resolve(Inventory inventory, BlockPos pos) {
        BlockEntity be = inventory.player.level().getBlockEntity(pos);
        return be instanceof MachineHost machine ? machine : null;
    }

    @Override
    public boolean stillValid(Player player) {
        if (host == null || host.getLevel() == null) return false;
        return stillValid(ContainerLevelAccess.create(host.getLevel(), host.getBlockPos()),
            player, host.getLevel().getBlockState(host.getBlockPos()).getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != TOGGLE_BUTTON || behavior == null) return false;
        behavior.setOn(!behavior.on());
        if (host != null) {
            host.setChanged();
            var level = host.getLevel();
            if (level != null && !level.isClientSide) {
                var state = level.getBlockState(host.getBlockPos());
                level.sendBlockUpdated(host.getBlockPos(), state, state, 3);
            }
        }
        return true;
    }

    public long power() {
        return ((long) data.get(1) << 16) | (data.get(0) & 0xFFFFL);
    }

    public int health() { return data.get(2); }
    public int maxHealth() { return data.get(3); }
    public boolean on() { return data.get(4) != 0; }
    public int cooldown() { return data.get(5); }
    public int radius() { return data.get(6); }
    public int consumption() { return data.get(7); }
}
