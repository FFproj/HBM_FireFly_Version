package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.items.IItemHandler;
import com.fireflytech.core.api.foundry.FoundryCastingBase;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.material.ICrucibleAcceptor;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.material.MoltenMaterials;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.common.util.StatusLines;
import org.ffp.hbm1201resource.common.item.MaterialItemLookup;
import org.ffp.hbm1201resource.common.item.Mold;
import org.ffp.hbm1201resource.common.item.MoldItem;
import org.ffp.hbm1201resource.common.item.ScrapItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Machine-side casting behaviour (basin / shallow mold). F3 moved the shared state — two slots,
 * cool-off 100/200, automation exposing only the output slot, break-scrap — into core
 * {@link FoundryCastingBase}; this class supplies the mold hooks from the resource module
 * ({@link MoldItem}) and the machine-facing pieces (use/particles/status).
 *
 * <p>Old behaviour kept: cast only when the buffer equals the mold cost, a matching-size mold is
 * installed and the output slot is empty; the block drops the mold/output automatically through
 * {@code MachineBlock} and the buffer as one scrap stack.
 */
public abstract class FoundryCastingBehavior extends FoundryCastingBase
    implements MachineBehavior, ICrucibleAcceptor, MachineRenderStateSource, StatusLineProvider {

    /** True for the basin (old mold size 1), false for the foundry mold block (size 0). */
    public abstract boolean largeMold();

    // ---------------- core mold hooks ----------------

    @Override
    public int moldSize() {
        return largeMold() ? 1 : 0;
    }

    @Override
    @NotNull
    public ItemStack installedMold() {
        ItemStack stack = inventory().getStackInSlot(MOLD_SLOT);
        if (stack.getItem() instanceof MoldItem mold && mold.mold().large() == largeMold()) {
            return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public int moldCost(ItemStack mold) {
        return mold.getItem() instanceof MoldItem item ? item.mold().cost() : 0;
    }

    @Override
    public boolean moldAccepts(ItemStack mold, ResourceLocation material) {
        return mold.getItem() instanceof MoldItem item && item.mold().accepts(material);
    }

    @Override
    public ItemStack createOutput(ItemStack mold, ResourceLocation material) {
        if (!(mold.getItem() instanceof MoldItem item)) return ItemStack.EMPTY;
        return item.mold().output(material);
    }

    @Override
    public ItemStack createScrap(ResourceLocation material, int amount) {
        return ScrapItem.create(new MaterialStack(material, amount), false);
    }

    // ---------------- acceptor ----------------

    @Override
    public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY,
                                        double hitZ, Direction side, MaterialStack stack) {
        return side == Direction.UP && standardCheck(stack);
    }

    @Override
    public MaterialStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ,
                              Direction side, MaterialStack stack) {
        MaterialStack left = standardAdd(stack);
        markChanged();
        return left;
    }

    @Override
    public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        return standardCheck(stack);
    }

    @Override
    public MaterialStack flow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        MaterialStack left = standardAdd(stack);
        markChanged();
        return left;
    }

    // ---------------- inventory / automation ----------------

    @Override
    @Nullable
    public IItemHandler itemHandler() {
        return inventory();
    }

    @Override
    @Nullable
    public IItemHandler itemHandler(@Nullable Direction side) {
        return side == null ? inventory() : automationView().forSide(side);
    }

    // ---------------- tick ----------------

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (castingTick()) be.setChanged();

        // Old randomDisplayTick: smoke above a full buffer.
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        int capacity = capacity();
        if (capacity <= 0 || amount() < capacity || level.random.nextInt(4) != 0) return;
        BlockPos pos = be.getBlockPos();
        double top = largeMold() ? 1.0D : 0.5D;
        server.sendParticles(ParticleTypes.SMOKE,
            pos.getX() + 0.25D + level.random.nextDouble() * 0.5D,
            pos.getY() + top,
            pos.getZ() + 0.25D + level.random.nextDouble() * 0.5D,
            1, 0.0D, 0.02D, 0.0D, 0.0D);
    }

    // ---------------- render state ----------------

    @Override
    public boolean renderWorking() {
        return amount() > 0;
    }

    @Override
    public int renderProgress() {
        return amount();
    }

    @Override
    public int renderDuration() {
        return Math.max(1, capacity());
    }

    @Override
    public float renderFill() {
        int capacity = capacity();
        return capacity <= 0 ? 0.0F : Math.min(1.0F, (float) amount() / capacity);
    }

    @Override
    public int renderFluidColor() {
        ResourceLocation type = type();
        return type == null ? 0xFFFFFF : MoltenMaterials.colorOf(type);
    }

    // ---------------- player interaction (old FoundryCastingBase.onBlockActivated) ------------

    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return false;
        ItemStack held = player.getItemInHand(hand);

        // 1. take the finished item
        ItemStack output = inventory().getStackInSlot(OUTPUT_SLOT);
        if (!output.isEmpty()) {
            give(player, output);
            inventory().setStackInSlot(OUTPUT_SLOT, ItemStack.EMPTY);
            be.setChanged();
            return true;
        }

        ItemStack moldStack = inventory().getStackInSlot(MOLD_SLOT);

        // 2. sneak + empty hand removes the mold (old screwdriver path)
        if (player.isShiftKeyDown() && held.isEmpty() && !moldStack.isEmpty()) {
            return removeMold(be, player, moldStack);
        }

        // 3. insert a matching mold; explain size/occupied failures instead of silently reporting
        if (held.getItem() instanceof MoldItem moldItem) {
            if (moldItem.mold().large() != largeMold()) {
                player.displayClientMessage(Component.translatable(
                    "message.hbm1201machine.foundry.wrong_mold_size",
                    Component.translatable(largeMold()
                        ? "message.hbm1201machine.foundry.mold_size_large"
                        : "message.hbm1201machine.foundry.mold_size_small")), true);
                return true;
            }
            if (!moldStack.isEmpty()) {
                player.displayClientMessage(Component.translatable(
                    "message.hbm1201machine.foundry.mold_installed"), true);
                return true;
            }
            inventory().setStackInSlot(MOLD_SLOT, held.copyWithCount(1));
            if (!player.getAbilities().instabuild) held.shrink(1);
            level.playSound(null, be.getBlockPos(), SoundEvents.ITEM_PICKUP,
                SoundSource.PLAYERS, 1.0F, 0.75F);
            be.setChanged();
            return true;
        }

        // 4. shovel out the molten material as scrap
        if (held.is(ItemTags.SHOVELS)) {
            if (amount() > 0 && type() != null) {
                give(player, createScrap(type(), amount()));
                setAmount(0);
                setType(null);
                be.setChanged();
            }
            return true;
        }
        return false;
    }

    /** Stage-1 tool entry point: the old screwdriver removes the mold. */
    @Override
    public boolean onToolUse(MachineHost be, Player player, InteractionHand hand,
                             com.fireflytech.core.api.machine.MachineToolType tool, Direction side) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return false;
        if (tool != com.fireflytech.core.api.machine.MachineToolType.SCREWDRIVER
            && tool != com.fireflytech.core.api.machine.MachineToolType.HAND_DRILL) return false;
        ItemStack moldStack = inventory().getStackInSlot(MOLD_SLOT);
        if (moldStack.isEmpty()) return false;
        return removeMold(be, player, moldStack);
    }

    private boolean removeMold(MachineHost be, Player player, ItemStack moldStack) {
        if (amount() > 0) {
            player.displayClientMessage(
                Component.translatable("message.hbm1201machine.foundry.mold_locked"), true);
            return true;
        }
        give(player, moldStack);
        inventory().setStackInSlot(MOLD_SLOT, ItemStack.EMPTY);
        be.setChanged();
        return true;
    }

    private static void give(Player player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack.copy())) player.drop(stack.copy(), false);
    }

    // ---------------- break drop ----------------

    /** Old breakBlock: the buffer becomes one scrap stack; slots are dropped by the block. */
    @Override
    public void onBroken(MachineHost be, Level level, BlockPos pos) {
        if (level.isClientSide) return;
        ItemStack scrap = scrapOnBreak();
        if (!scrap.isEmpty()) Block.popResource(level, pos, scrap);
        setAmount(0);
        setType(null);
    }

    // ---------------- status ----------------

    @Override
    public List<String> statusLines(MachineHost host) {
        List<String> lines = new ArrayList<>(5);
        if (type() != null && amount() > 0) {
            lines.add("§7Material: §f" + MaterialItemLookup.display(type()).getString());
            int capacity = capacity();
            lines.add("§7Molten: §f" + ScrapItem.format(amount())
                + (capacity > 0 ? " §7/ §f" + ScrapItem.format(capacity) : ""));
            if (capacity > 0) lines.add(StatusLines.bar(amount(), capacity));
        } else {
            lines.add("§7Empty");
        }
        ItemStack mold = installedMold();
        String moldName = mold.getItem() instanceof MoldItem item ? item.mold().name() : "none";
        lines.add("§7Mold: §f" + moldName);
        int capacity = capacity();
        if (!mold.isEmpty() && capacity > 0 && amount() >= capacity) {
            lines.add("§7Casting: §f" + Math.max(0, cooloff()) + "t");
        }
        return lines;
    }

    // ---------------- persistence ----------------

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        saveCasting(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        loadCasting(tag);
    }
}
