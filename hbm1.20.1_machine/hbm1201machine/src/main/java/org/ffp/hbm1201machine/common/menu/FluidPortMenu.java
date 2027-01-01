package org.ffp.hbm1201machine.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.FluidPortConfigurable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Generic per-port role/fluid overview (分析/213, generalised in 分析/215 S1). Opens on any
 * machine whose behaviour implements {@link FluidPortConfigurable}; each row cycles its port
 * INPUT → OUTPUT → OFF → BOTH, which changes the fluid graph (and handler) that port joins.
 *
 * <p>Two data slots per row: the role ordinal and the port's fluid registry id (0 = untyped). The
 * role is authoritative for the network; the fluid id only drives the row label.
 */
public class FluidPortMenu extends BaseMenu {

    public static final int TOP = 22;
    public static final int ROW_H = 14;
    /** Data slots per port row: role ordinal, fluid registry id. */
    public static final int SLOTS_PER_PORT = 2;
    /** Button ids {@code FACE_BASE + row} open the unified face panel for that port. */
    public static final int FACE_BASE = 1000;

    private final MachineBlockEntity be;
    @Nullable
    private final FluidPortConfigurable ports;
    private final List<BlockPos> cells;
    private final ContainerData data;

    public FluidPortMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FluidPortMenu(int containerId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.FLUID_PORTS.get(), containerId);
        this.be = be;
        // The behaviour's own port settings win (condenser family); every other machine uses the
        // block entity's per-port overrides (分析/221).
        FluidPortConfigurable configurable = be;
        if (be.behavior() instanceof FluidPortConfigurable candidate) configurable = candidate;
        this.ports = configurable;
        // Energy-only port cells are not fluid-configurable: list just the fluid ports.
        List<BlockPos> fluidCells = new ArrayList<>();
        for (BlockPos cell : configurable.fluidPortCells(be)) {
            if (configurable.isFluidPort(be, cell)) fluidCells.add(cell);
        }
        this.cells = List.copyOf(fluidCells);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        for (BlockPos cell : cells) {
            builder.intValue(() -> ports == null
                ? 0 : ports.fluidPortSetting(be, cell).role().ordinal());
            builder.intValue(() -> ports == null ? 0 : FluidIds.id(ports.fluidForPort(be, cell)));
        }
        this.data = builder.build();
        addDataSlots(data);
        addPlayerInventory(inventory, playerInvY(cells.size()));
    }

    public static int playerInvY(int portCount) {
        return TOP + portCount * ROW_H + 8;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (ports == null) return false;
        if (id >= FACE_BASE && id < FACE_BASE + cells.size()) {
            if (player instanceof ServerPlayer serverPlayer) {
                MachineFaceConfigMenu.open(serverPlayer, be, cells.get(id - FACE_BASE), -1);
            }
            return true;
        }
        if (id < 0 || id >= cells.size()) return false;
        ports.cycleFluidPort(be, cells.get(id));
        be.refreshFluidNodes();
        be.setChanged();
        return true;
    }

    public int portCount() { return cells.size(); }

    public BlockPos portOffset(int index) { return cells.get(index); }

    public FluidPortRole role(int index) {
        if (index < 0 || index >= cells.size()) return FluidPortRole.UNSPECIFIED;
        return roleOrdinal(data.get(index * SLOTS_PER_PORT));
    }

    /** Fluid the port currently serves, or null for OFF/BOTH/untyped rows. */
    @Nullable
    public Fluid fluid(int index) {
        if (index < 0 || index >= cells.size()) return null;
        int id = data.get(index * SLOTS_PER_PORT + 1);
        if (id <= 0) return null;
        return FluidIds.byId(id);
    }

    private static FluidPortRole roleOrdinal(int value) {
        FluidPortRole[] values = FluidPortRole.values();
        int index = Math.max(0, Math.min(values.length - 1, value));
        return values[index];
    }

}
