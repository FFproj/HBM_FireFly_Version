package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.Tags;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.util.StatusLines;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Sawmill, ported from {@code TileEntitySawmill}:
 * <ul>
 *   <li>3x2x3 sliced multiblock; no FE or fluid ports — heat is pulled from the block below the
 *       master (10% of the source's stored heat per tick, discarded at the end of the tick);</li>
 *   <li>slots 0 input, 1 output, 2 sawdust byproduct; the blade starts installed and is only
 *       re-inserted (right-click with a sawblade) after an overspeed explosion destroys it;</li>
 *   <li>recipes: logs -&gt; the vanilla planks result x6/4, planks -&gt; 6 sticks,
 *       sticks -&gt; sawdust, saplings -&gt; 1 stick; 50% sawdust from logs, 10% from the rest;</li>
 *   <li>heat &gt;= 100 starts the 600-point progress (heat/10 per tick); sustained heat &gt; 300
 *       for 300 ticks overspeeds and destroys the blade with an explosion (no player damage pass,
 *       no flying blade entity in this first port).</li>
 * </ul>
 *
 * <p>Right-click: insert a sawblade when missing, collect outputs, or insert one processable item.
 */
public final class SawmillBehavior implements MachineBehavior, StatusLineProvider,
    MachineRenderStateSource {

    public static final String MACHINE = "machine_sawmill";
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int BYPRODUCT = 2;
    public static final int SLOT_COUNT = 3;

    public static final int PROCESS_TIME = 600;
    public static final int MIN_HEAT = 100;
    public static final int OVERSPEED_HEAT = 300;
    public static final int OVERSPEED_TICKS = 300;
    private static final double HEAT_DIFFUSION = 0.1D;

    private static final AbstractContainerMenu DUMMY_MENU = new AbstractContainerMenu(null, 0) {
        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return false;
        }
    };

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            // The old TE only accepts a single processable item when every output slot is empty;
            // recipe lookup needs a level, so the tick rejects non-wood items instead.
            return slot == INPUT
                && inventory.getStackInSlot(INPUT).isEmpty()
                && inventory.getStackInSlot(OUTPUT).isEmpty()
                && inventory.getStackInSlot(BYPRODUCT).isEmpty();
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == INPUT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = buildSided(inventory);
    private final TransientCraftingContainer grid1 =
        new TransientCraftingContainer(DUMMY_MENU, 1, 1);

    private boolean hasBlade = true;
    private int progress;
    private int overspeed;
    private int lastHeat;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public boolean hasBlade() {
        return hasBlade;
    }

    public int progress() {
        return progress;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        if (!hasBlade) {
            progress = 0;
            overspeed = 0;
            lastHeat = 0;
            return;
        }

        int heat = pullHeat(level, be);
        lastHeat = heat;
        if (heat >= MIN_HEAT) {
            ItemStack input = inventory.getStackInSlot(INPUT);
            ItemStack result = input.isEmpty() ? ItemStack.EMPTY : getOutput(level, input);
            if (!result.isEmpty() && inventory.getStackInSlot(OUTPUT).isEmpty()) {
                progress += heat / 10;
                if (progress >= PROCESS_TIME) {
                    progress = 0;
                    produce(level, input, result);
                }
            } else {
                progress = 0;
            }
        } else {
            progress = 0;
        }

        if (heat > OVERSPEED_HEAT) {
            overspeed++;
            if (overspeed > OVERSPEED_TICKS) {
                overspeed = 0;
                hasBlade = false;
                progress = 0;
                dirty = true;
                BlockPos pos = be.getBlockPos();
                level.explode(null, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    5.0F, Level.ExplosionInteraction.NONE);
            }
        } else {
            overspeed = 0;
        }
    }

    private int pullHeat(Level level, MachineHost be) {
        BlockPos below = be.getBlockPos().below();
        if (!level.isLoaded(below)) return 0;
        BlockEntity neighbour = level.getBlockEntity(below);
        if (!(neighbour instanceof IHeatSource source)) return 0;
        int amount = (int) (source.getHeatStored() * HEAT_DIFFUSION);
        if (amount <= 0) return 0;
        source.useUpHeat(amount);
        return amount;
    }

    private void produce(Level level, ItemStack input, ItemStack result) {
        input.shrink(1);
        inventory.setStackInSlot(INPUT, input.isEmpty() ? ItemStack.EMPTY : input);
        inventory.setStackInSlot(OUTPUT, result.copy());
        ItemStack sawdust = sawdust();
        if (!ItemStack.isSameItemSameTags(result, sawdust)
            && inventory.getStackInSlot(BYPRODUCT).isEmpty()) {
            float chance = result.is(Items.STICK) ? 0.1F : 0.5F;
            if (level.random.nextFloat() < chance) {
                inventory.setStackInSlot(BYPRODUCT, sawdust.copy());
            }
        }
        dirty = true;
    }

    private static ItemStack sawdust() {
        return new ItemStack(ModItems.LEGACY_M2_ITEMS.get("powder_sawdust").get());
    }

    /** Old {@code getOutput}: log -> planks x6/4, planks -> 6 sticks, stick -> sawdust, sapling -> stick. */
    private ItemStack getOutput(Level level, ItemStack input) {
        if (input.is(Tags.Items.RODS_WOODEN)) return sawdust();
        if (input.is(ItemTags.LOGS)) {
            grid1.setItem(0, input.copyWithCount(1));
            ItemStack planks = level.getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, grid1, level)
                .filter(r -> r instanceof CraftingRecipe)
                .map(r -> ((CraftingRecipe) r).assemble(grid1, level.registryAccess()))
                .orElse(ItemStack.EMPTY);
            if (planks.isEmpty()) return ItemStack.EMPTY;
            ItemStack result = planks.copy();
            result.setCount(result.getCount() * 6 / 4);
            return result;
        }
        if (input.is(ItemTags.PLANKS)) return new ItemStack(Items.STICK, 6);
        if (input.is(ItemTags.SAPLINGS)) return new ItemStack(Items.STICK, 1);
        return ItemStack.EMPTY;
    }

    private boolean isProcessable(Level level, ItemStack stack) {
        return !getOutput(level, stack).isEmpty();
    }

    /**
     * Logs, planks and saplings are {@code BlockItem}s. Without this the generic machine click
     * handler places them on the machine face instead of feeding the sawmill.
     */
    @Override
    public boolean interceptsPlacement(MachineHost be, ItemStack stack) {
        Level level = be.getLevel();
        if (level == null || stack.isEmpty()) return false;
        if (!hasBlade) return stack.is(ModItems.SAWBLADE.get());
        return isProcessable(level, stack);
    }

    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return false;
        ItemStack held = player.getItemInHand(hand);

        if (!hasBlade) {
            if (!held.is(ModItems.SAWBLADE.get())) {
                player.displayClientMessage(
                    Component.translatable(
                        "message.hbm1201machine.sawmill.no_blade"), true);
                return true;
            }
            if (!player.getAbilities().instabuild) held.shrink(1);
            hasBlade = true;
            progress = 0;
            overspeed = 0;
            dirty = true;
            be.setChanged();
            level.playSound(null, be.getBlockPos(), SoundEvents.ITEM_PICKUP,
                SoundSource.PLAYERS, 1.0F, 0.75F);
            return true;
        }

        ItemStack output = inventory.getStackInSlot(OUTPUT);
        ItemStack byproduct = inventory.getStackInSlot(BYPRODUCT);
        if (!output.isEmpty() || !byproduct.isEmpty()) {
            give(player, output);
            give(player, byproduct);
            inventory.setStackInSlot(OUTPUT, ItemStack.EMPTY);
            inventory.setStackInSlot(BYPRODUCT, ItemStack.EMPTY);
            dirty = true;
            be.setChanged();
            return true;
        }

        if (inventory.getStackInSlot(INPUT).isEmpty() && !held.isEmpty()
            && isProcessable(level, held)) {
            inventory.setStackInSlot(INPUT, held.copyWithCount(1));
            if (!player.getAbilities().instabuild) held.shrink(1);
            dirty = true;
            be.setChanged();
            return true;
        }

        // The old sawmill has no GUI; report the state in the action bar instead of doing nothing.
        if (inventory.getStackInSlot(INPUT).isEmpty()) {
            player.displayClientMessage(Component.translatable(
                "message.hbm1201machine.sawmill.empty"), true);
        } else {
            player.displayClientMessage(Component.translatable(
                "message.hbm1201machine.sawmill.status", progress * 100 / PROCESS_TIME), true);
        }
        return true;
    }

    // --- render state (client blade/gear spin) ------------------------------------------------

    @Override
    public boolean renderWorking() {
        return hasBlade && lastHeat > 0;
    }

    @Override
    public int renderProgress() {
        return progress;
    }

    @Override
    public int renderDuration() {
        return PROCESS_TIME;
    }

    /** Heat-proportional speed; the client cache multiplies this by 6 degrees per tick. */
    @Override
    public int renderSpeed() {
        return hasBlade && lastHeat > 0 ? Math.max(1, lastHeat / 72) : 0;
    }

    /** aux[0] = blade installed, so the client can hide the blade group after an overspeed. */
    @Override
    public int[] renderAux() {
        return new int[]{hasBlade ? 1 : 0};
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(6);
        lines.add("§7Blade: " + (hasBlade ? "§aInstalled" : "§cMissing"));
        ItemStack input = inventory.getStackInSlot(INPUT);
        lines.add("§7Input: " + (input.isEmpty() ? "§8Empty"
            : "§f" + input.getHoverName().getString() + " §7x" + input.getCount()));
        lines.add("§7Heat: §f" + lastHeat + " §7TU/t");
        if (!hasBlade) {
            lines.add("§7State: §cNo blade — right-click with a sawblade");
        } else if (input.isEmpty()) {
            lines.add("§7State: §8Idle — insert logs/planks/sticks/saplings");
        } else if (!inventory.getStackInSlot(OUTPUT).isEmpty()) {
            lines.add("§7State: §6Output full — right-click to collect");
        } else if (lastHeat < MIN_HEAT) {
            lines.add("§7State: §6No heat — place a heater below");
        } else {
            lines.add(StatusLines.progress("Progress", progress, PROCESS_TIME));
            lines.add("§7State: §aMilling");
        }
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        if (!hasBlade) return MachineStatusLine.of(MachineStatus.NO_INPUT);
        if (inventory.getStackInSlot(INPUT).isEmpty()) return MachineStatusLine.of(MachineStatus.IDLE);
        if (!inventory.getStackInSlot(OUTPUT).isEmpty()) {
            return MachineStatusLine.of(MachineStatus.NO_OUTPUT_SPACE);
        }
        if (lastHeat < MIN_HEAT) return MachineStatusLine.of(MachineStatus.NO_ENERGY);
        return MachineStatusLine.of(MachineStatus.WORKING);
    }

    private static void give(Player player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack.copy())) {
            player.drop(stack.copy(), false);
        }
    }

    private static SidedItemHandler buildSided(ItemStackHandler inventory) {
        SidedItemHandler.Builder builder = SidedItemHandler.builder(inventory);
        for (Direction side : Direction.values()) {
            builder.insert(side, INPUT);
            builder.extract(side, OUTPUT, BYPRODUCT);
        }
        return builder.build();
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putBoolean("hasBlade", hasBlade);
        tag.putInt("progress", progress);
        tag.putInt("overspeed", overspeed);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        hasBlade = !tag.contains("hasBlade") || tag.getBoolean("hasBlade");
        progress = tag.getInt("progress");
        overspeed = tag.getInt("overspeed");
    }
}
