package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.foundry.FoundryBase;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.material.CrucibleUtil;
import com.fireflytech.core.api.material.ICrucibleAcceptor;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.material.MoltenMaterials;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.menu.StrandCasterMenu;
import org.ffp.hbm1201resource.common.item.Mold;
import org.ffp.hbm1201resource.common.item.MoldItem;
import org.ffp.hbm1201resource.common.item.ScrapItem;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Strand caster, ported from {@code TileEntityMachineStrandCaster}.
 *
 * <ul>
 *   <li>holds one molten material (quanta) poured in from above (crucible/channel);</li>
 *   <li>an installed mold (slot 0) casts molten metal into slots 1..6;</li>
 *   <li>casting flushes when 9 molds are ready or after 200 idle ticks (old 10 s rule);</li>
 *   <li>each cast consumes 5 x mold cost mB of water and produces the same amount of spent
 *       steam;</li>
 *   <li>capacity is mold cost x 10 (50,000 without a mold); overfill is spat out as scrap.</li>
 * </ul>
 */
public final class StrandCasterBehavior implements MachineBehavior, ICrucibleAcceptor,
    FoundryBase, MachineRenderStateSource {

    public static final String MACHINE = "machine_strand_caster";

    public static final int SLOT_COUNT = 7;
    public static final int MOLD_SLOT = 0;
    public static final int OUTPUT_START = 1;
    public static final int OUTPUT_END = 6;

    public static final int WATER_CAPACITY = 64_000;
    public static final int STEAM_CAPACITY = 64_000;
    private static final int DEFAULT_CAPACITY = 50_000;

    @Nullable
    private static Fluid spentSteam() {
        return FluidIds.byName("hbm1201resource:spentsteam");
    }

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == MOLD_SLOT && stack.getItem() instanceof MoldItem;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /** Old sided inventory: automation may insert the mold (0) and extract outputs (1..6) only. */
    private final com.fireflytech.core.api.machine.SidedItemHandler automation =
        buildAutomation(inventory);

    private static com.fireflytech.core.api.machine.SidedItemHandler buildAutomation(
        ItemStackHandler inventory) {
        var builder = com.fireflytech.core.api.machine.SidedItemHandler.builder(inventory);
        for (Direction side : Direction.values()) {
            builder.insert(side, MOLD_SLOT);
            builder.extract(side, OUTPUT_START, OUTPUT_START + 1, OUTPUT_START + 2,
                OUTPUT_START + 3, OUTPUT_START + 4, OUTPUT_START + 5);
        }
        return builder.build();
    }

    private final HbmFluidTank water = new HbmFluidTank(Fluids.WATER, WATER_CAPACITY, 0,
        HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank steam = new HbmFluidTank(spentSteam(), STEAM_CAPACITY, 0,
        HbmFluidTank.Mode.OUTPUT);

    @Nullable
    private ResourceLocation type;
    private int amount;
    private long lastProgressTick;
    private boolean dirty;

    // ---------------- accessors ----------------

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank water() {
        return water;
    }

    public HbmFluidTank steam() {
        return steam;
    }

    @Override
    @Nullable
    public ResourceLocation type() {
        return type;
    }

    @Override
    public int amount() {
        return amount;
    }

    @Override
    public void setType(@Nullable ResourceLocation type) {
        this.type = type;
    }

    @Override
    public void setAmount(int amount) {
        this.amount = Math.max(0, amount);
    }

    @Nullable
    public ResourceLocation moltenType() {
        return type;
    }

    public int moltenAmount() {
        return amount;
    }

    @Nullable
    public Mold installedMold() {
        ItemStack stack = inventory.getStackInSlot(MOLD_SLOT);
        return stack.getItem() instanceof MoldItem mold ? mold.mold() : null;
    }

    @Override
    public int capacity() {
        Mold mold = installedMold();
        return mold == null ? DEFAULT_CAPACITY : mold.cost() * 10;
    }

    /** Old pour limit: 9 casts worth, not the 10-cast buffer capacity. */
    private int pourLimit() {
        Mold mold = installedMold();
        return mold == null ? capacity() : mold.cost() * 9;
    }

    private int waterRequired() {
        Mold mold = installedMold();
        return mold == null ? 50 : 5 * mold.cost();
    }

    // ---------------- tick ----------------

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        BlockPos pos = be.getBlockPos();

        if (amount > capacity()) {
            int excess = amount - capacity();
            amount = capacity();
            if (type != null && excess > 0) {
                ItemStack scrap = ScrapItem.create(new MaterialStack(type, excess), true);
                net.minecraft.world.entity.item.ItemEntity item =
                    new net.minecraft.world.entity.item.ItemEntity(level,
                        pos.getX() + 0.5, pos.getY() + 2, pos.getZ() + 0.5, scrap);
                level.addFreshEntity(item);
            }
        }
        if (amount == 0) type = null;

        int moldsToCast = maxProcessable();
        if (moldsToCast > 0 && type != null) {
            Mold mold = installedMold();
            long time = level.getGameTime();
            if (mold != null && (moldsToCast >= 9 || time >= lastProgressTick + 200)) {
                cast(mold, moldsToCast);
                lastProgressTick = time;
            }
        }

        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void cast(Mold mold, int moldsToCast) {
        ItemStack out = mold.output(type);
        if (out.isEmpty()) return;

        amount -= moldsToCast * mold.cost();
        int remaining = out.getCount() * moldsToCast;
        int maxStack = out.getMaxStackSize();

        for (int i = OUTPUT_START; i <= OUTPUT_END && remaining > 0; i++) {
            ItemStack slot = inventory.getStackInSlot(i);
            if (slot.isEmpty()) {
                ItemStack created = out.copy();
                created.setCount(0);
                inventory.setStackInSlot(i, created);
                slot = created;
            }
            if (!ItemStack.isSameItemSameTags(slot, out)) continue;
            int toDeposit = Math.min(remaining, maxStack - slot.getCount());
            slot.grow(toDeposit);
            inventory.setStackInSlot(i, slot);
            remaining -= toDeposit;
        }

        int water = waterRequired() * moldsToCast;
        int used = Math.min(water, this.water.getAmount());
        this.water.setAmount(this.water.getAmount() - used);
        int steamSpace = this.steam.getCapacity() - this.steam.getAmount();
        this.steam.setAmount(this.steam.getAmount() + Math.min(used, steamSpace));
        dirty = true;
    }

    private int maxProcessable() {
        Mold mold = installedMold();
        if (type == null || mold == null) return 0;
        ItemStack out = mold.output(type);
        if (out.isEmpty()) return 0;

        int freeSlots = 0;
        int stackLimit = out.getMaxStackSize();
        for (int i = OUTPUT_START; i <= OUTPUT_END; i++) {
            ItemStack slot = inventory.getStackInSlot(i);
            if (slot.isEmpty()) freeSlots += stackLimit;
            else if (ItemStack.isSameItemSameTags(slot, out)) freeSlots += stackLimit - slot.getCount();
        }

        int molds = amount / mold.cost();
        molds = Math.min(molds, freeSlots / Math.max(1, out.getCount()));
        molds = Math.min(molds, water.getAmount() / Math.max(1, waterRequired()));
        molds = Math.min(molds, (steam.getCapacity() - steam.getAmount()) / Math.max(1, waterRequired()));
        return molds;
    }

    // ---------------- molten input ----------------

    /**
     * Old {@code getMetalPourPos}: four cells on the master's y+2 layer, in the 2x2 quadrant
     * described by {@code -facing} and {@code rotation(UP)} (old ForgeDirection rotation is
     * clockwise in 1.20 terms: SOUTH -> WEST): (0,0), -dir, rot, rot-dir.
     */
    private static boolean isPourCell(Level level, BlockPos pos) {
        BlockPos master = pos;
        if (level.getBlockEntity(pos)
            instanceof com.fireflytech.core.common.blockentity.MachinePartBlockEntity part
            && part.getMasterPos() != null) {
            master = part.getMasterPos();
        }
        if (pos.getY() != master.getY() + 2) return false;

        var state = level.getBlockState(pos);
        if (!state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)) {
            return false;
        }
        Direction dir = state.getValue(
            net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
        Direction rot = dir.getClockWise();
        int dx = pos.getX() - master.getX();
        int dz = pos.getZ() - master.getZ();
        int fx = dir.getStepX(), fz = dir.getStepZ();
        int rx = rot.getStepX(), rz = rot.getStepZ();
        return (dx == 0 && dz == 0)
            || (dx == -fx && dz == -fz)
            || (dx == rx && dz == rz)
            || (dx == rx - fx && dz == rz - fz);
    }

    @Override
    public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY,
                                        double hitZ, Direction side, MaterialStack stack) {
        if (side != Direction.UP || !isPourCell(level, pos)) return false;
        if (type != null && !type.equals(stack.material()) && amount > 0) return false;
        return amount < pourLimit() && installedMold() != null;
    }

    @Override
    public MaterialStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ,
                              Direction side, MaterialStack stack) {
        type = stack.material();
        int toAdd = Math.min(stack.amount(), pourLimit() - amount);
        if (toAdd <= 0) return stack;
        amount += toAdd;
        stack.setAmount(stack.amount() - toAdd);
        dirty = true;
        return stack.isEmpty() ? null : stack;
    }

    @Override
    public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        return false;
    }

    @Override
    public MaterialStack flow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        return stack;
    }

    // ---------------- fluid ports ----------------

    @Override
    public IFluidHandler fluidHandler() {
        return FluidHandlers.both(water, steam);
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return fluidHandler();
    }

    @Override
    public IFluidHandler fluidHandlerForPort(MachineHost be, BlockPos offset,
                                             @Nullable Direction side) {
        return FluidHandlers.both(water, steam);
    }

    @Override
    public List<Fluid> fluidTypes() {
        Fluid spent = spentSteam();
        return spent == null ? List.of(Fluids.WATER) : List.of(Fluids.WATER, spent);
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return fluidTypes();
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
        MachineHost be, BlockPos offset, @Nullable Direction side) {
        return com.fireflytech.core.api.fluid.FluidPortRole.BOTH;
    }

    // ---------------- interaction ----------------

    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return false;
        ItemStack held = player.getItemInHand(hand);

        if (held.getItem() instanceof MoldItem && inventory.getStackInSlot(MOLD_SLOT).isEmpty()) {
            ItemStack inserted = held.copy();
            inserted.setCount(1);
            inventory.setStackInSlot(MOLD_SLOT, inserted);
            if (!player.getAbilities().instabuild) held.shrink(1);
            level.playSound(null, be.getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS,
                1.0F, 1.0F);
            dirty = true;
            return true;
        }

        if ((held.getItem() instanceof ShovelItem || held.is(ItemTags.SHOVELS)) && amount > 0) {
            ItemStack scrap = ScrapItem.create(new MaterialStack(type, amount), true);
            if (!player.getInventory().add(scrap)) player.drop(scrap, false);
            amount = 0;
            type = null;
            dirty = true;
            be.setChanged();
            return true;
        }
        return false;
    }

    // ---------------- menu ----------------

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(@Nullable Direction side) {
        return side == null ? inventory : automation.forSide(side);
    }

    @Override
    public IItemHandler menuInventory() {
        return inventory;
    }

    /** Old breakBlock: the molten buffer drops as one scrap stack (slots drop via the block). */
    @Override
    public void onBroken(MachineHost be, Level level, BlockPos pos) {
        if (level.isClientSide || amount <= 0 || type == null) return;
        net.minecraft.world.level.block.Block.popResource(level, pos,
            ScrapItem.create(new MaterialStack(type, amount), false));
        amount = 0;
        type = null;
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new StrandCasterMenu(windowId, playerInventory, be);
    }

    // ---------------- render state ----------------

    @Override
    public boolean renderWorking() {
        return amount > 0 && installedMold() != null;
    }

    @Override
    public int renderProgress() {
        return amount;
    }

    @Override
    public int renderDuration() {
        return Math.max(1, capacity());
    }

    @Override
    public float renderFill() {
        return Math.min(1.0F, (float) amount / Math.max(1, capacity()));
    }

    @Override
    public int renderFluidColor() {
        return type == null ? 0xFFFFFF : MoltenMaterials.colorOf(type);
    }

    // ---------------- persistence ----------------

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("waterAmount", water.getAmount());
        tag.putInt("steamAmount", steam.getAmount());
        if (type != null) tag.putString("type", type.toString());
        tag.putInt("amount", amount);
        tag.putLong("lastProgress", lastProgressTick);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        water.setAmount(tag.getInt("waterAmount"));
        steam.setAmount(tag.getInt("steamAmount"));
        type = tag.contains("type") ? ResourceLocation.tryParse(tag.getString("type")) : null;
        amount = tag.getInt("amount");
        lastProgressTick = tag.getLong("lastProgress");
    }
}
