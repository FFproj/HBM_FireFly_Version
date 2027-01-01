package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.items.IItemHandler;
import com.fireflytech.core.api.foundry.FoundryBase;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.material.ICrucibleAcceptor;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.material.MoltenMaterials;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.util.StatusLines;
import org.ffp.hbm1201resource.common.item.MaterialItemLookup;
import org.ffp.hbm1201resource.common.item.ScrapItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared state for foundry channel-type blocks (old {@code TileEntityFoundryBase}): one material
 * at a time, a capacity in quanta, pour-from-above and flow-from-a-side.
 */
public abstract class FoundryBaseBehavior implements MachineBehavior, ICrucibleAcceptor, FoundryBase,
    MachineRenderStateSource, StatusLineProvider {

    @Nullable
    protected ResourceLocation type;
    protected int amount;
    private boolean dirty;

    @Override
    public abstract int capacity();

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

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        if (type == null && amount != 0) amount = 0;
        flowTick(be);

        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /** Specialised flow logic; default does nothing (outlets, casting blocks). */
    protected void flowTick(MachineHost be) {}

    // ---------------- standard acceptor (core FoundryBase defaults) ----------------

    @Override
    public boolean standardCheck(MaterialStack stack) {
        return FoundryBase.super.standardCheck(stack);
    }

    @Override
    @Nullable
    public MaterialStack standardAdd(MaterialStack stack) {
        MaterialStack left = FoundryBase.super.standardAdd(stack);
        dirty = true;
        return left;
    }

    @Override
    public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY,
                                        double hitZ, Direction side, MaterialStack stack) {
        return FoundryBase.super.canAcceptPartialPour(side, stack);
    }

    @Override
    public MaterialStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ,
                              Direction side, MaterialStack stack) {
        return FoundryBase.super.pour(stack);
    }

    @Override
    public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        return FoundryBase.super.canAcceptPartialFlow(stack);
    }

    @Override
    public MaterialStack flow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        return FoundryBase.super.flow(stack);
    }

    // ---------------- render ----------------

    @Override
    public boolean renderWorking() {
        return amount > 0;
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
        return capacity() <= 0 ? 0.0F : Math.min(1.0F, (float) amount / capacity());
    }

    @Override
    public int renderFluidColor() {
        return type == null ? 0xFFFFFF : MoltenMaterials.colorOf(type);
    }

    // ---------------- persistence ----------------

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        saveBase(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        loadBase(tag);
    }

    @Nullable
    @Override
    public IItemHandler itemHandler() {
        return null;
    }

    /**
     * Old channel/tank block right-click: a shovel scoops the buffered material out as scrap.
     * Casting blocks and outlets override this with their own interactions.
     */
    @Override
    public boolean onUse(MachineHost be, net.minecraft.world.entity.player.Player player,
                         net.minecraft.world.InteractionHand hand, Direction side) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return false;
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(net.minecraft.tags.ItemTags.SHOVELS) || amount <= 0 || type == null) {
            return false;
        }
        ItemStack scrap = org.ffp.hbm1201resource.common.item.ScrapItem.create(
            new MaterialStack(type, amount), false);
        if (!player.getInventory().add(scrap)) player.drop(scrap, false);
        amount = 0;
        type = null;
        dirty = true;
        be.setChanged();
        return true;
    }

    // ---------------- break drop ----------------

    /**
     * Old {@code breakBlock}: every foundry block turns its molten buffer into a scrap stack.
     * Called from {@code MachineBlock.playerDestroy}/{@code onPartBroken} before the block is
     * gone; the inventory (if any) is dropped separately by the block.
     */
    @Override
    public void onBroken(MachineHost be, Level level, BlockPos pos) {
        if (level.isClientSide || amount <= 0 || type == null) return;
        Block.popResource(level, pos, ScrapItem.create(new MaterialStack(type, amount), false));
        amount = 0;
        type = null;
    }

    // ---------------- look overlay ----------------

    @Override
    public List<String> statusLines(MachineHost host) {
        List<String> lines = new ArrayList<>(3);
        if (type != null && amount > 0) {
            lines.add("§7Material: §f" + MaterialItemLookup.display(type).getString());
            int capacity = capacity();
            lines.add("§7Molten: §f" + ScrapItem.format(amount)
                + (capacity > 0 ? " §7/ §f" + ScrapItem.format(capacity) : ""));
            if (capacity > 0) lines.add(StatusLines.bar(amount, capacity));
        } else {
            lines.add("§7Empty");
        }
        return lines;
    }
}
