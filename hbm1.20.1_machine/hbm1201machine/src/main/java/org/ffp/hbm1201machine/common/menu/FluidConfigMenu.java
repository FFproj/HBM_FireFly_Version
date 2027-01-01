package org.ffp.hbm1201machine.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.SlotItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidFilter;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.FluidTags;
import com.fireflytech.core.api.machine.MachineCapability;
import com.fireflytech.core.api.machine.MachineIoMode;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.jetbrains.annotations.Nullable;

/**
 * Per-face fluid IO panel plus the endpoint filter.
 *
 * <p>Opened by sneak-right-clicking a machine with the {@link org.ffp.hbm1201machine.common.item.FluidConfiguratorItem}.
 * The top row configures the machine's {@link FluidFilter}: a cartridge slot (drop a fluid
 * container to whitelist that fluid), a white/black toggle and a clear button; a tag grid below
 * covers fluid classes. The six rows below that are the per-face NONE/INPUT/OUTPUT/BOTH modes.
 *
 * <p>Everything travels through vanilla data slots and container-button clicks, so the panel needs
 * no custom network code.
 */
public class FluidConfigMenu extends BaseMenu {

    /** Fixed display/click order of the six faces. */
    public static final Direction[] SIDES = {
        Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    /** Button ids: 0..5 cycle one face, 10..13 set every face, 20.. toggles, 30+ tags. */
    public static final int ALL_NONE = 10;
    public static final int ALL_INPUT = 11;
    public static final int ALL_OUTPUT = 12;
    public static final int ALL_BOTH = 13;
    public static final int FILTER_TOGGLE_BLACKLIST = 20;
    public static final int FILTER_CLEAR = 21;
    public static final int FILTER_TAG_BASE = 30;

    /** Cartridge slot position in screen coordinates. */
    public static final int SLOT_X = 10;
    public static final int SLOT_Y = 20;

    private final MachineBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle filterKind;
    private final MenuDataBuilder.Handle blacklist;
    private final MenuDataBuilder.Handle filterFluid;
    private final MenuDataBuilder.Handle filterTag;

    public FluidConfigMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FluidConfigMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.FLUID_CONFIG.get(), windowId);
        this.be = be;
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        // Same storage as the unified face panel (分析/536 P2): MachineFaceConfig, not the
        // behaviour's legacy side map.
        for (Direction side : SIDES) {
            builder.intValue(() -> be.faceMode(BlockPos.ZERO, side, MachineCapability.FLUID)
                .ordinal());
        }
        this.filterKind = builder.intValue(() -> be.fluidFilter().kind().ordinal());
        this.blacklist = builder.intValue(() -> be.fluidFilter().blacklist() ? 1 : 0);
        this.filterFluid = builder.intValue(() -> {
            FluidFilter filter = be.fluidFilter();
            if (filter.kind() != FluidFilter.Kind.FLUID || filter.id() == null) return -1;
            Fluid fluid = ForgeRegistries.FLUIDS.getValue(filter.id());
            return fluid == null ? -1 : FluidIds.id(fluid);
        });
        this.filterTag = builder.intValue(() -> {
            FluidFilter filter = be.fluidFilter();
            if (filter.kind() != FluidFilter.Kind.TAG || filter.id() == null) return -1;
            for (int i = 0; i < FluidTags.ALL.size(); i++) {
                if (FluidTags.ALL.get(i).location().equals(filter.id())) return i;
            }
            return -1;
        });
        this.data = builder.build();
        addDataSlots(data);
        addSlot(new SlotItemHandler(be.filterSlot(), 0, SLOT_X, SLOT_Y));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    // ------------------------------------------------------------------ face IO

    /** Mode ordinal for row {@code index} (0..5, order = {@link #SIDES}). */
    public int mode(int index) {
        return index >= 0 && index < SIDES.length ? data.get(index) : 0;
    }

    @Nullable
    public FluidSideMode modeOf(int index) {
        if (index < 0 || index >= SIDES.length) return null;
        MachineIoMode[] modes = MachineIoMode.values();
        int ordinal = Math.max(0, Math.min(modes.length - 1, mode(index)));
        return modes[ordinal].asFluidSideMode();
    }

    // -------------------------------------------------------------------- filter

    public FluidFilter.Kind filterKind() {
        int ordinal = data.get(filterKind.index());
        FluidFilter.Kind[] kinds = FluidFilter.Kind.values();
        return ordinal >= 0 && ordinal < kinds.length ? kinds[ordinal] : FluidFilter.Kind.NONE;
    }

    public boolean blacklist() {
        return data.get(blacklist.index()) != 0;
    }

    /** Display text of the filter: {@code all fluids}, a fluid name or a tag name. */
    public String filterLabel() {
        FluidFilter.Kind kind = filterKind();
        if (kind == FluidFilter.Kind.NONE) return "all fluids";
        if (kind == FluidFilter.Kind.TAG) {
            int index = data.get(filterTag.index());
            return index >= 0 && index < FluidTags.ALL.size()
                ? tagName(FluidTags.ALL.get(index)) : "tag";
        }
        Fluid fluid = FluidIds.byId(data.get(filterFluid.index()));
        return fluid == null ? "?" : new FluidStack(fluid, 1).getDisplayName().getString();
    }

    public static String tagName(TagKey<Fluid> tag) {
        return tag.location().getPath().replace('/', ' ').toUpperCase(java.util.Locale.ROOT);
    }

    // -------------------------------------------------------------------- clicks

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < SIDES.length) {
            return be.cycleFaceMode(BlockPos.ZERO, SIDES[id], MachineCapability.FLUID) != null;
        } else if (id >= ALL_NONE && id <= ALL_BOTH) {
            MachineIoMode target = MachineIoMode.values()[id - ALL_NONE];
            boolean changed = false;
            for (Direction side : SIDES) {
                changed |= be.applyFaceModeSilent(BlockPos.ZERO, side,
                    MachineCapability.FLUID, target);
            }
            if (changed) be.onPortConfigChanged();
            return changed;
        } else if (id == FILTER_TOGGLE_BLACKLIST) {
            FluidFilter filter = be.fluidFilter();
            be.setFluidFilter(filter.flipped());
        } else if (id == FILTER_CLEAR) {
            be.filterSlot().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            be.setFluidFilter(FluidFilter.none());
        } else if (id >= FILTER_TAG_BASE && id < FILTER_TAG_BASE + FluidTags.ALL.size()) {
            TagKey<Fluid> tag = FluidTags.ALL.get(id - FILTER_TAG_BASE);
            be.filterSlot().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            be.setFluidFilter(FluidFilter.ofTag(tag.location(), be.fluidFilter().blacklist()));
        } else {
            return false;
        }
        be.setChanged();
        return true;
    }

}
