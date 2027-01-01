package org.ffp.hbm1201machine.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraftforge.network.NetworkHooks;
import com.fireflytech.core.api.machine.MachineCapability;
import com.fireflytech.core.api.machine.MachineIoMode;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.jetbrains.annotations.Nullable;

/**
 * Unified per-face I/O panel (分析/243 P3a / N2): six faces × three capabilities, shared by
 * single-block machines/barrels and by multiblock port cells.
 *
 * <p>Rows are {@link #SIDES} (DOWN/UP/NORTH/SOUTH/WEST/EAST), columns are
 * {@link #CAPABILITIES} (ITEM/FLUID/ENERGY). Every value travels through vanilla data slots and
 * container-button clicks; the server validates against {@code MachineFaceSpec},
 * {@code MachinePortViews.allowsFace} and the actual capability, and writes through
 * {@link MachineBlockEntity#setFaceMode}. Disabled cells are mirrored so the client can grey them.
 */
public class MachineFaceConfigMenu extends BaseMenu {

    /** Fixed display/click order of the six faces. */
    public static final Direction[] SIDES = {
        Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };
    public static final MachineCapability[] CAPABILITIES = MachineCapability.values();
    public static final int CAPS = CAPABILITIES.length;
    public static final int CELLS = SIDES.length * CAPS;

    /** Apply one mode to every supported cell. */
    public static final int ALL_NONE = 100;
    public static final int ALL_IN = 101;
    public static final int ALL_OUT = 102;
    public static final int ALL_BOTH = 103;
    /** Clear the runtime overrides of this cell (back to the behaviour defaults). */
    public static final int RESET = 110;

    private final MachineBlockEntity be;
    private final BlockPos cell;
    private final boolean portCell;
    private final int focusFace;
    private final ContainerData data;

    public MachineFaceConfigMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()),
            buf.readBoolean() ? buf.readBlockPos() : null, buf.readByte());
    }

    public MachineFaceConfigMenu(int windowId, Inventory inventory, MachineBlockEntity be,
                                 @Nullable BlockPos portOffset, int focusFace) {
        super(ModMenus.FACE_CONFIG.get(), windowId);
        this.be = be;
        this.portCell = portOffset != null;
        this.cell = portOffset == null ? BlockPos.ZERO : portOffset.immutable();
        this.focusFace = focusFace;
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        for (int i = 0; i < CELLS; i++) {
            final int cellIndex = i;
            builder.intValue(() -> {
                int faceIndex = cellIndex / CAPS;
                MachineCapability capability = CAPABILITIES[cellIndex % CAPS];
                return be.faceMode(cell, SIDES[faceIndex], capability).ordinal();
            });
        }
        for (int i = 0; i < CELLS; i++) {
            final int cellIndex = i;
            builder.intValue(() -> {
                int faceIndex = cellIndex / CAPS;
                MachineCapability capability = CAPABILITIES[cellIndex % CAPS];
                return be.supportsFaceCapability(cell, SIDES[faceIndex], capability) ? 1 : 0;
            });
        }
        builder.intValue(() -> portCell ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);
    }

    /** Server entry point used by the barrel/port menus and the configurator. */
    public static void open(ServerPlayer player, MachineBlockEntity be,
                            @Nullable BlockPos portOffset, int focusFace) {
        NetworkHooks.openScreen(player, new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.literal("Face IO");
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                return new MachineFaceConfigMenu(id, inventory, be, portOffset, focusFace);
            }
        }, buf -> writeOpenData(buf, be.getBlockPos(), portOffset, focusFace));
    }

    public static void writeOpenData(FriendlyByteBuf buf, BlockPos master,
                                     @Nullable BlockPos portOffset, int focusFace) {
        buf.writeBlockPos(master);
        buf.writeBoolean(portOffset != null);
        if (portOffset != null) buf.writeBlockPos(portOffset);
        buf.writeByte(focusFace);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    // --- client-readable state -------------------------------------------------------------

    /** Configured cell (master-local); {@link BlockPos#ZERO} for a single-block machine. */
    public BlockPos cell() {
        return cell;
    }

    public boolean isPortCell() {
        return portCell;
    }

    /** Face row highlighted when the panel was opened from an in-world click, else -1. */
    public int focusFace() {
        return focusFace;
    }

    public MachineIoMode mode(int faceIndex, MachineCapability capability) {
        if (faceIndex < 0 || faceIndex >= SIDES.length) return MachineIoMode.NONE;
        int ordinal = data.get(index(faceIndex, capability));
        MachineIoMode[] modes = MachineIoMode.values();
        return modes[Math.max(0, Math.min(modes.length - 1, ordinal))];
    }

    public boolean allowed(int faceIndex, MachineCapability capability) {
        if (faceIndex < 0 || faceIndex >= SIDES.length) return false;
        return data.get(CELLS + index(faceIndex, capability)) != 0;
    }

    public static int index(int faceIndex, MachineCapability capability) {
        return faceIndex * CAPS + capability.ordinal();
    }

    /** Row index of a world face, or -1 when the panel should not highlight a row. */
    public static int focusIndex(@Nullable Direction face) {
        if (face == null) return -1;
        for (int i = 0; i < SIDES.length; i++) {
            if (SIDES[i] == face) return i;
        }
        return -1;
    }

    // --- clicks ----------------------------------------------------------------------------

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return applyClick(be, cell, id);
    }

    /**
     * Button logic shared by the menu and the dev-only {@code /hbm face click} command, so the
     * smoke can exercise the exact click path without a GUI.
     */
    public static boolean applyClick(@Nullable MachineBlockEntity be, BlockPos cell, int id) {
        if (be == null || cell == null) return false;
        if (id >= 0 && id < CELLS) {
            int faceIndex = id / CAPS;
            MachineCapability capability = CAPABILITIES[id % CAPS];
            Direction face = SIDES[faceIndex];
            MachineIoMode next = nextMode(be.faceMode(cell, face, capability));
            return be.setFaceMode(cell, face, capability, next);
        }
        if (id >= ALL_NONE && id <= ALL_BOTH) {
            MachineIoMode target = MachineIoMode.values()[id - ALL_NONE];
            boolean changed = false;
            for (Direction face : SIDES) {
                for (MachineCapability capability : CAPABILITIES) {
                    changed |= be.applyFaceModeSilent(cell, face, capability, target);
                }
            }
            if (changed) be.onPortConfigChanged();
            return changed;
        }
        if (id == RESET) {
            be.clearFaceModes(cell, null);
            return true;
        }
        return false;
    }

    private static MachineIoMode nextMode(MachineIoMode current) {
        MachineIoMode[] modes = MachineIoMode.values();
        return modes[(current.ordinal() + 1) % modes.length];
    }

}
