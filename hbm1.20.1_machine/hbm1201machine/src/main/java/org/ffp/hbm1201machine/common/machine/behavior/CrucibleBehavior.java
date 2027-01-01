package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.material.CrucibleUtil;
import com.fireflytech.core.api.material.ICrucibleAcceptor;
import com.fireflytech.core.api.material.MaterialItems;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.material.MoltenMaterial;
import com.fireflytech.core.api.material.MoltenMaterials;
import com.fireflytech.core.api.recipe.ModuleSelection;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.menu.CrucibleMenu;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.recipe.CrucibleCatalogBuilder;
import org.ffp.hbm1201machine.common.recipe.CrucibleRecipe;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.ffp.hbm1201resource.common.item.ScrapItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Crucible, ported from {@code TileEntityCrucible}.
 *
 * <ul>
 *   <li>pulls heat (TU) from an {@link IHeatSource} below (25% diffusion, 100,000 TU buffer);</li>
 *   <li>smelts smeltable items in slots 1..9 into material stacks: 5% of the heat above 50,000
 *       TU becomes progress, 20,000 progress melts one item;</li>
 *   <li>a selected alloy recipe converts the recipe stack every {@code frequency} ticks; anything
 *       not part of the recipe goes to the waste stack;</li>
 *   <li>pours both stacks straight down from the front face (6 blocks, 3 nuggets per tick, safe);</li>
 *   <li>right-click with a shovel gives the molten content back as scrap items;</li>
 *   <li>holds 10 slots: slot 0 is unused, 1..9 are the item buffer (old layout).</li>
 * </ul>
 */
public final class CrucibleBehavior implements MachineBehavior, ICrucibleAcceptor,
    StatusLineProvider, MachineRenderStateSource {

    public static final String MACHINE = "machine_crucible";

    public static final int SLOT_COUNT = 10;
    public static final int INPUT_START = 1;
    public static final int INPUT_END = 9;

    public static final int RECIPE_CAPACITY = MaterialShape.BLOCK.q(16);
    public static final int WASTE_CAPACITY = MaterialShape.BLOCK.q(16);
    public static final int PROCESS_TIME = 20_000;
    public static final int MAX_HEAT = 100_000;
    public static final double DIFFUSION = 0.25D;
    private static final int POUR_QUANTA = MaterialShape.NUGGET.q(3);

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot >= INPUT_START && slot <= INPUT_END && MaterialItems.isSmeltable(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /** Old getSlotsForFace = 1..9: automation never touches the hidden slot 0. */
    private final SidedItemHandler automation = buildAutomation();

    private SidedItemHandler buildAutomation() {
        SidedItemHandler.Builder builder = SidedItemHandler.builder(inventory);
        int[] slots = new int[INPUT_END - INPUT_START + 1];
        for (int i = 0; i < slots.length; i++) slots[i] = INPUT_START + i;
        for (Direction side : Direction.values()) {
            builder.insert(side, slots);
            builder.extract(side, slots);
        }
        return builder.build();
    }

    @Nullable
    private String recipeName;
    /** Modern authoritative selection (recipe id); {@link #recipeName} is kept for old saves. */
    @Nullable
    private ResourceLocation selectedRecipeId;
    private final List<MaterialStack> recipeStack = new ArrayList<>();
    private final List<MaterialStack> wasteStack = new ArrayList<>();
    private int progress;
    private int heat;
    private boolean dirty;
    private int entityTimer;

    // ---------------- state accessors (menu/screen) ----------------

    public ItemStackHandler inventory() {
        return inventory;
    }

    @Nullable
    public String recipeName() {
        return recipeName;
    }

    public int progress() {
        return progress;
    }

    public int heat() {
        return heat;
    }

    public List<MaterialStack> recipeStack() {
        return recipeStack;
    }

    public List<MaterialStack> wasteStack() {
        return wasteStack;
    }

    @Nullable
    public CrucibleRecipe loadedRecipe(Level level) {
        if (level == null) return null;
        List<CrucibleRecipe> recipes = level.getRecipeManager().getAllRecipesFor(
            ModRecipeTypes.CRUCIBLE.get());
        if (selectedRecipeId != null) {
            for (CrucibleRecipe recipe : recipes) {
                if (recipe.getId().equals(selectedRecipeId)) return recipe;
            }
            return null;
        }
        if (recipeName == null) return null;
        for (CrucibleRecipe recipe : recipes) {
            if (recipe.name().equals(recipeName)) {
                // Resolve a legacy name-only save to the modern id so the selection panel shows
                // the same locked recipe without waiting for a re-selection.
                selectedRecipeId = recipe.getId();
                return recipe;
            }
        }
        return null;
    }

    /** Cycles through the loaded alloy recipes plus the "no recipe" state (legacy button). */
    public void cycleRecipe(Level level) {
        List<CrucibleRecipe> recipes = level.getRecipeManager().getAllRecipesFor(
            ModRecipeTypes.CRUCIBLE.get());
        if (recipes.isEmpty()) return;
        int index = -1;
        for (int i = 0; i < recipes.size(); i++) {
            CrucibleRecipe recipe = recipes.get(i);
            if ((selectedRecipeId != null && selectedRecipeId.equals(recipe.getId()))
                || (selectedRecipeId == null && recipeName != null
                    && recipeName.equals(recipe.name()))) {
                index = i;
                break;
            }
        }
        index++;
        if (index >= recipes.size()) {
            recipeName = null;
            selectedRecipeId = null;
        } else {
            recipeName = recipes.get(index).name();
            selectedRecipeId = recipes.get(index).getId();
        }
        dirty = true;
    }

    // ---------------- modern recipe catalog / selection (分析/241 shared widgets) -------------

    /** Server-side directory for the searchable recipe panel. Sorted for stable display. */
    public RecipeCatalog catalog(Level level) {
        List<CrucibleRecipe> recipes = new ArrayList<>(level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.CRUCIBLE.get()));
        recipes.sort(java.util.Comparator.comparing(recipe -> recipe.getId().toString()));
        return CrucibleCatalogBuilder.build(recipes, 0);
    }

    /** Snapshot of the alloy gauge contents for the GUI packet. */
    public List<MaterialStack> contentsRecipe() {
        return CrucibleUtil.copy(recipeStack);
    }

    /** Snapshot of the waste gauge contents for the GUI packet. */
    public List<MaterialStack> contentsWaste() {
        return CrucibleUtil.copy(wasteStack);
    }

    /** Alloy recipe ids whose inputs are fully present in {@code recipeStack} right now. */
    public List<ResourceLocation> craftable(Level level) {
        List<ResourceLocation> out = new ArrayList<>();
        if (level == null) return out;
        for (CrucibleRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.CRUCIBLE.get())) {
            boolean ready = true;
            for (MaterialStack input : recipe.inputs()) {
                if (amountOf(recipeStack, input.material()) < input.amount()) {
                    ready = false;
                    break;
                }
            }
            if (ready) out.add(recipe.getId());
        }
        return out;
    }

    public ModuleSelection selection() {
        return new ModuleSelection(0,
            selectedRecipeId == null ? RecipeSelectionMode.FIRST_MATCH : RecipeSelectionMode.LOCKED,
            selectedRecipeId);
    }

    /** Lock a concrete alloy recipe from the selection panel. */
    public boolean selectRecipe(Level level, @Nullable ResourceLocation id) {
        if (level == null || id == null) return false;
        for (CrucibleRecipe recipe : level.getRecipeManager().getAllRecipesFor(
            ModRecipeTypes.CRUCIBLE.get())) {
            if (recipe.getId().equals(id)) {
                selectedRecipeId = id;
                recipeName = recipe.name();
                dirty = true;
                return true;
            }
        }
        return false;
    }

    /** Release the lock; "auto" for the crucible means no alloy recipe (melt-only). */
    public boolean selectAuto() {
        selectedRecipeId = null;
        recipeName = null;
        dirty = true;
        return true;
    }

    // ---------------- tick ----------------

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        BlockPos pos = be.getBlockPos();

        tryPullHeat(level, pos);

        if (++entityTimer % 5 == 0) {
            collectDroppedItems(level, pos);
            damageEntities(level, pos);
        }

        int total = CrucibleUtil.total(recipeStack) + CrucibleUtil.total(wasteStack);
        double fill = (double) total / (double) (RECIPE_CAPACITY + WASTE_CAPACITY);

        if (!trySmelt(level)) {
            progress = 0;
        }
        tryRecipe(level);

        Direction dir = facing(level, pos);
        if (dir != null) {
            // Old TileEntityCrucible: waste pours toward the BACK, product toward the FACING.
            pourFront(level, pos, dir.getOpposite(), wasteStack, level.getGameTime());
            pourFront(level, pos, dir, recipeStack, level.getGameTime());
        }

        // Old "tower" particle: a tall dark plume while the crucible holds molten material.
        if (level.getGameTime() % 10 == 0 && level instanceof ServerLevel server
            && (!recipeStack.isEmpty() || !wasteStack.isEmpty())) {
            server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                1, 0.15D, 0.0D, 0.15D, 0.02D);
        }

        CrucibleUtil.clean(recipeStack);
        CrucibleUtil.clean(wasteStack);

        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private int pourParticleTicks;

    /**
     * Old pour geometry: 1.875 blocks in front at y+0.25, straight down 6, side UP. If the low
     * ray finds nothing, retry from the spout height (y+1.25) so a basin at the same level as the
     * crucible is still reachable (card 57 §3.2).
     */
    /**
     * Old pour geometry: 1.875 blocks in front at y+0.25, straight down 6, side UP. Additional
     * candidates (spout height y+1.25, then the adjacent cell at 1.5) are only tried when the
     * previous attempt moved nothing — this covers a basin at the same level (the low ray starts
     * inside it and hits a non-UP face) or one block closer.
     */
    private static final double[][] POUR_CANDIDATES = {
        {1.875D, 0.25D}, {1.875D, 1.25D}, {1.5D, 0.25D}, {1.5D, 1.25D}
    };

    private void pourFront(Level level, BlockPos pos, Direction dir, List<MaterialStack> stacks,
                           long gameTime) {
        if (stacks.isEmpty()) return;
        int before = CrucibleUtil.total(stacks);
        Vec3 impact = null;

        for (double[] candidate : POUR_CANDIDATES) {
            Vec3 start = new Vec3(pos.getX() + 0.5 + dir.getStepX() * candidate[0],
                pos.getY() + candidate[1], pos.getZ() + 0.5 + dir.getStepZ() * candidate[0]);
            CrucibleUtil.PourTarget target = CrucibleUtil.getPouringTarget(level, start, 6);
            if (target.acceptor() == null) continue;
            CrucibleUtil.pourFullStack(level, start, 6, true, stacks, POUR_QUANTA);
            if (CrucibleUtil.total(stacks) < before) {
                impact = target.hit() == null ? null : target.hit().getLocation();
                break;
            }
        }

        // Old TileEntityCrucible: SOOT_PER_SECOND / 20 for each pouring stack and tick.
        if (impact != null) {
            PollutionSystem.add(level, pos, PollutionType.SOOT, 0.002F);
        }

        // Old HBM sent a "foundry" particle stream; approximate it with lava sparks at the
        // impact every other tick.
        if (impact != null && level instanceof ServerLevel server && ++pourParticleTicks % 2 == 0) {
            server.sendParticles(ParticleTypes.LAVA, impact.x, impact.y + 0.05, impact.z,
                1, 0.05D, 0.0D, 0.05D, 0.0D);
        }
    }

    /**
     * Diagnostic for {@code /hbm machine probe}: where the product/waste streams land for the
     * primary and fallback pour points, and whether the first material would be accepted.
     */
    public String pourReport(Level level, BlockPos pos) {
        Direction dir = facing(level, pos);
        if (dir == null) return "facing=unknown";
        StringBuilder out = new StringBuilder("facing=").append(dir);
        appendPourSide(out, level, pos, dir, "product", recipeStack);
        appendPourSide(out, level, pos, dir.getOpposite(), "waste", wasteStack);
        return out.toString();
    }

    private void appendPourSide(StringBuilder out, Level level, BlockPos pos, Direction dir,
                                String label, List<MaterialStack> stacks) {
        MaterialStack probe = stacks.isEmpty() ? null : stacks.get(0);
        out.append(" | ").append(label).append(" stacks=").append(CrucibleUtil.total(stacks));
        for (double[] candidate : POUR_CANDIDATES) {
            Vec3 start = new Vec3(pos.getX() + 0.5 + dir.getStepX() * candidate[0],
                pos.getY() + candidate[1], pos.getZ() + 0.5 + dir.getStepZ() * candidate[0]);
            CrucibleUtil.PourTarget target = CrucibleUtil.getPouringTarget(level, start, 6);
            out.append(' ').append(candidate[0]).append('/').append(candidate[1]).append('=');
            if (target.hit() == null || target.acceptor() == null) {
                out.append("none");
                continue;
            }
            var hit = target.hit();
            out.append(hit.getBlockPos().toShortString()).append(':').append(hit.getDirection());
            if (probe != null) {
                boolean accepted = target.acceptor().canAcceptPartialPour(level, hit.getBlockPos(),
                    hit.getLocation().x, hit.getLocation().y, hit.getLocation().z,
                    hit.getDirection(), probe.copy());
                out.append(accepted ? ":accept" : ":reject");
            }
        }
    }

    private void tryPullHeat(Level level, BlockPos pos) {
        if (heat >= MAX_HEAT) return;
        if (level.getBlockEntity(pos.below()) instanceof IHeatSource source) {
            int diff = source.getHeatStored() - heat;
            if (diff == 0) return;
            diff = Math.min(diff, MAX_HEAT - heat);
            if (diff > 0) {
                diff = (int) Math.ceil(diff * DIFFUSION);
                source.useUpHeat(diff);
                heat += diff;
                if (heat > MAX_HEAT) heat = MAX_HEAT;
                return;
            }
        }
        heat = Math.max(heat - Math.max(heat / 1000, 1), 0);
    }

    private void collectDroppedItems(Level level, BlockPos pos) {
        AABB box = new AABB(pos.getX() - 0.5, pos.getY() + 0.5, pos.getZ() - 0.5,
            pos.getX() + 1.5, pos.getY() + 1.0, pos.getZ() + 1.5);
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (entity.isRemoved()) continue;
            ItemStack stack = entity.getItem();
            if (!isItemSmeltable(stack, loadedRecipe(level))) continue;

            for (int i = INPUT_START; i <= INPUT_END; i++) {
                if (!inventory.getStackInSlot(i).isEmpty()) continue;
                ItemStack single = stack.copy();
                single.setCount(1);
                inventory.setStackInSlot(i, single);
                stack.shrink(1);
                if (stack.isEmpty()) {
                    entity.discard();
                } else {
                    entity.setItem(stack);
                }
                dirty = true;
                break;
            }
        }
    }

    private void damageEntities(Level level, BlockPos pos) {
        int total = CrucibleUtil.total(recipeStack) + CrucibleUtil.total(wasteStack);
        double fill = (double) total / (double) (RECIPE_CAPACITY + WASTE_CAPACITY);
        double levelHeight = fill * 0.875D;
        AABB box = new AABB(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
            pos.getX() + 0.5, pos.getY() + 0.5 + levelHeight, pos.getZ() + 0.5).inflate(1, 0, 1);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
            entity.hurt(level.damageSources().lava(), 5.0F);
            entity.setSecondsOnFire(5);
        }
    }

    private boolean trySmelt(Level level) {
        if (heat < MAX_HEAT / 2) return false;
        int slot = firstSmeltableSlot(level);
        if (slot < 0) return false;

        int delta = (int) ((heat - MAX_HEAT / 2) * 0.05);
        progress += delta;
        heat -= delta;

        if (progress >= PROCESS_TIME) {
            progress = 0;
            smelt(level, slot);
        }
        return true;
    }

    private void smelt(Level level, int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        List<MaterialStack> materials = MaterialItems.smeltedOf(stack);
        CrucibleRecipe recipe = loadedRecipe(level);

        for (MaterialStack material : materials) {
            boolean partOfRecipe = recipe != null
                && (amountOf(recipe.inputs(), material.material()) > 0
                    || amountOf(recipe.outputs(), material.material()) > 0);
            CrucibleUtil.add(partOfRecipe ? recipeStack : wasteStack, material);
        }
        inventory.extractItem(slot, 1, false);
        dirty = true;
    }

    private int firstSmeltableSlot(Level level) {
        for (int i = INPUT_START; i <= INPUT_END; i++) {
            if (isItemSmeltable(inventory.getStackInSlot(i), loadedRecipe(level))) return i;
        }
        return -1;
    }

    private void tryRecipe(Level level) {
        CrucibleRecipe recipe = loadedRecipe(level);
        if (recipe == null) return;
        if (level.getGameTime() % recipe.frequency() != 0) return;

        for (MaterialStack input : recipe.inputs()) {
            if (amountOf(recipeStack, input.material()) < input.amount()) return;
        }
        for (MaterialStack stack : recipeStack) {
            stack.setAmount(stack.amount() - amountOf(recipe.inputs(), stack.material()));
        }
        for (MaterialStack output : recipe.outputs()) {
            CrucibleUtil.add(recipeStack, output);
        }
        dirty = true;
    }

    // ---------------- smelting rules (old isItemSmeltable) ----------------

    public boolean isItemSmeltable(ItemStack stack, @Nullable CrucibleRecipe recipe) {
        List<MaterialStack> materials = MaterialItems.smeltedOf(stack);
        if (materials.isEmpty()) return false;

        int recipeAmount = CrucibleUtil.total(recipeStack);
        int wasteAmount = CrucibleUtil.total(wasteStack);
        int recipeContent = recipe == null ? 0 : recipe.inputAmount();
        boolean matchesRecipe = recipe == null;

        for (MaterialStack material : materials) {
            if (recipe == null) {
                wasteAmount += material.amount();
                continue;
            }
            if (amountOf(recipe.outputs(), material.material()) > 0) {
                recipeAmount += material.amount();
                matchesRecipe = true;
                continue;
            }
            int required = amountOf(recipe.inputs(), material.material());
            if (required == 0) {
                wasteAmount += material.amount();
            } else {
                int maximum = required * RECIPE_CAPACITY / Math.max(1, recipeContent);
                int stored = amountOf(recipeStack, material.material());
                matchesRecipe = true;
                recipeAmount += material.amount();
                if (stored + material.amount() > maximum) return false;
            }
        }
        return recipeAmount <= RECIPE_CAPACITY && wasteAmount <= WASTE_CAPACITY && matchesRecipe;
    }

    private static int amountOf(List<MaterialStack> stacks, ResourceLocation material) {
        int total = 0;
        for (MaterialStack stack : stacks) {
            if (stack.matches(material)) total += stack.amount();
        }
        return total;
    }

    // ---------------- pour in ----------------

    @Nullable
    static Direction facing(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return null;
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY,
                                        double hitZ, Direction side, MaterialStack stack) {
        // 1.0.27 crucible is the one foundry block that does NOT require side == UP.
        return canAdd(stack, loadedRecipe(level));
    }

    @Override
    public MaterialStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ,
                              Direction side, MaterialStack stack) {
        return add(stack, loadedRecipe(level));
    }

    private boolean canAdd(MaterialStack stack, @Nullable CrucibleRecipe recipe) {
        if (recipe == null) {
            return CrucibleUtil.total(wasteStack) < WASTE_CAPACITY;
        }
        int content = recipe.inputAmount();
        int required = amountOf(recipe.inputs(), stack.material());
        int maximum = required * RECIPE_CAPACITY / Math.max(1, content);
        int stored = amountOf(recipeStack, stack.material());
        return stored < maximum && CrucibleUtil.total(recipeStack) < RECIPE_CAPACITY;
    }

    private MaterialStack add(MaterialStack stack, @Nullable CrucibleRecipe recipe) {
        if (recipe == null) {
            int stored = CrucibleUtil.total(wasteStack);
            int toAdd = Math.min(stack.amount(), WASTE_CAPACITY - stored);
            if (toAdd <= 0) return stack;
            CrucibleUtil.add(wasteStack, new MaterialStack(stack.material(), toAdd));
            stack.setAmount(stack.amount() - toAdd);
            dirty = true;
            return stack.isEmpty() ? null : stack;
        }

        int content = recipe.inputAmount();
        int required = amountOf(recipe.inputs(), stack.material());
        int maximum = required * RECIPE_CAPACITY / Math.max(1, content);
        int stored = amountOf(recipeStack, stack.material());
        int storedTotal = CrucibleUtil.total(recipeStack);

        int toAdd = Math.min(maximum - stored, RECIPE_CAPACITY - storedTotal);
        toAdd = Math.min(toAdd, stack.amount());
        if (toAdd <= 0) return stack;

        CrucibleUtil.add(recipeStack, new MaterialStack(stack.material(), toAdd));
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

    // ---------------- shovel extraction ----------------

    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return false;
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof ShovelItem) && !held.is(ItemTags.SHOVELS)) return false;
        if (recipeStack.isEmpty() && wasteStack.isEmpty()) return false;

        List<MaterialStack> all = new ArrayList<>(recipeStack);
        all.addAll(wasteStack);
        for (MaterialStack stack : all) {
            ItemStack scrap = ScrapItem.create(stack, false);
            if (!player.getInventory().add(scrap)) {
                player.drop(scrap, false);
            }
        }
        recipeStack.clear();
        wasteStack.clear();
        dirty = true;
        be.setChanged();
        level.playSound(null, be.getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS,
            1.0F, 0.75F);
        return true;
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

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new CrucibleMenu(windowId, playerInventory, be);
    }

    // ---------------- status / render ----------------

    @Override
    public List<String> statusLines(MachineHost host) {
        List<String> lines = new ArrayList<>(2);
        lines.add(statusLine(host).text().getString());
        Level level = host.getLevel();
        BlockPos pos = host.getBlockPos();
        int total = CrucibleUtil.total(recipeStack) + CrucibleUtil.total(wasteStack);
        if (level != null && total > 0) {
            Direction dir = facing(level, pos);
            if (dir != null) {
                boolean anyTarget = false;
                boolean anyAccepted = false;
                anyTarget |= probePour(level, pos, dir);
                anyTarget |= probePour(level, pos, dir.getOpposite());
                anyAccepted = pourAccepted(level, pos, dir, recipeStack)
                    || pourAccepted(level, pos, dir.getOpposite(), wasteStack);
                if (!anyAccepted) {
                    if (anyTarget) {
                        lines.add("§7Pour: §cblocked §7(target rejects: basin needs a matching "
                            + "mold and an empty output slot)");
                    } else {
                        lines.add("§7Pour: §cno target §7(facing "
                            + dir.getSerializedName()
                            + "; place a basin/channel 2 blocks in front, one below)");
                    }
                }
            }
        }
        return lines;
    }

    /** True when at least one pour candidate hits any crucible acceptor (accepted or not). */
    private static boolean probePour(Level level, BlockPos pos, Direction dir) {
        for (double[] candidate : POUR_CANDIDATES) {
            Vec3 start = new Vec3(pos.getX() + 0.5 + dir.getStepX() * candidate[0],
                pos.getY() + candidate[1], pos.getZ() + 0.5 + dir.getStepZ() * candidate[0]);
            CrucibleUtil.PourTarget target = CrucibleUtil.getPouringTarget(level, start, 6);
            if (target.hit() != null && target.acceptor() != null) return true;
        }
        return false;
    }

    /** True when a candidate's acceptor would accept the first material of {@code stacks}. */
    private static boolean pourAccepted(Level level, BlockPos pos, Direction dir,
                                        List<MaterialStack> stacks) {
        if (stacks.isEmpty()) return false;
        MaterialStack probe = stacks.get(0);
        for (double[] candidate : POUR_CANDIDATES) {
            Vec3 start = new Vec3(pos.getX() + 0.5 + dir.getStepX() * candidate[0],
                pos.getY() + candidate[1], pos.getZ() + 0.5 + dir.getStepZ() * candidate[0]);
            CrucibleUtil.PourTarget target = CrucibleUtil.getPouringTarget(level, start, 6);
            if (target.hit() == null || target.acceptor() == null) continue;
            var hit = target.hit();
            if (target.acceptor().canAcceptPartialPour(level, hit.getBlockPos(),
                hit.getLocation().x, hit.getLocation().y, hit.getLocation().z,
                hit.getDirection(), probe.copy())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public com.fireflytech.core.api.machine.MachineStatusLine statusLine(MachineHost be) {
        if (heat < MAX_HEAT / 2) {
            return new com.fireflytech.core.api.machine.MachineStatusLine(
                com.fireflytech.core.api.machine.MachineStatus.NO_ENERGY,
                Component.translatable("status.hbm1201machine.crucible.cold", heat, MAX_HEAT));
        }
        if (firstSmeltableSlot(be.getLevel()) < 0 && recipeStack.isEmpty() && wasteStack.isEmpty()) {
            return new com.fireflytech.core.api.machine.MachineStatusLine(
                com.fireflytech.core.api.machine.MachineStatus.NO_INPUT,
                Component.translatable("status.hbm1201machine.crucible.no_input"));
        }
        return new com.fireflytech.core.api.machine.MachineStatusLine(
            com.fireflytech.core.api.machine.MachineStatus.WORKING,
            Component.translatable("status.hbm1201machine.crucible.working",
                progress * 100 / PROCESS_TIME, heat));
    }

    @Override
    public boolean renderWorking() {
        return heat >= MAX_HEAT / 2 && (!recipeStack.isEmpty() || !wasteStack.isEmpty());
    }

    @Override
    public int renderProgress() {
        return progress;
    }

    @Override
    public int renderDuration() {
        return PROCESS_TIME;
    }

    @Override
    public float renderFill() {
        int total = CrucibleUtil.total(recipeStack) + CrucibleUtil.total(wasteStack);
        return Math.min(1.0F, (float) total / (RECIPE_CAPACITY + WASTE_CAPACITY));
    }

    @Override
    public int renderFluidColor() {
        MaterialStack first = recipeStack.isEmpty()
            ? (wasteStack.isEmpty() ? null : wasteStack.get(0))
            : recipeStack.get(0);
        if (first == null) return 0xFFFFFF;
        MoltenMaterial material = MoltenMaterials.get(first.material());
        return material == null ? 0xFFFFFF : material.moltenColor();
    }

    // ---------------- persistence ----------------

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putString("recipe", recipeName == null ? "null" : recipeName);
        if (selectedRecipeId != null) tag.putString("recipeId", selectedRecipeId.toString());
        tag.put("recipeStack", saveStacks(recipeStack));
        tag.put("wasteStack", saveStacks(wasteStack));
        tag.putInt("progress", progress);
        tag.putInt("heat", heat);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        String recipe = tag.getString("recipe");
        recipeName = recipe.isEmpty() || "null".equals(recipe) ? null : recipe;
        selectedRecipeId = tag.contains("recipeId")
            ? ResourceLocation.tryParse(tag.getString("recipeId")) : null;
        recipeStack.clear();
        wasteStack.clear();
        recipeStack.addAll(loadStacks(tag.getCompound("recipeStack")));
        wasteStack.addAll(loadStacks(tag.getCompound("wasteStack")));
        progress = tag.getInt("progress");
        heat = tag.getInt("heat");
    }

    private static CompoundTag saveStacks(List<MaterialStack> stacks) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Count", stacks.size());
        for (int i = 0; i < stacks.size(); i++) {
            tag.put("S" + i, stacks.get(i).save());
        }
        return tag;
    }

    private static List<MaterialStack> loadStacks(CompoundTag tag) {
        List<MaterialStack> out = new ArrayList<>();
        int count = tag.getInt("Count");
        for (int i = 0; i < count; i++) {
            MaterialStack stack = MaterialStack.load(tag.getCompound("S" + i));
            if (stack != null) out.add(stack);
        }
        return out;
    }
}
