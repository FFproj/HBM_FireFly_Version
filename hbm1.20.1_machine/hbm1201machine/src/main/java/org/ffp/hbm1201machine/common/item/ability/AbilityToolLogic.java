package org.ffp.hbm1201machine.common.item.ability;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.recipe.CentrifugeRecipe;
import org.ffp.hbm1201machine.common.recipe.CrystallizerRecipe;
import org.ffp.hbm1201machine.common.recipe.ShredderRecipe;

/**
 * Runtime half of the old {@code ItemToolAbility}: preset cycling, area mining, fortune/silk
 * application, the conversion harvest abilities and the weapon modifiers.
 */
public final class AbilityToolLogic {

    /** Hard cap for one area-mining action to keep the server tick bounded. */
    public static final int MAX_EXTRA_BLOCKS = 512;
    public static final String ENERGY_TAG = "Energy";
    public static final String FUEL_TAG = "Fuel";
    private static final int MAX_RECURSION_VISITS = 2048;

    private AbilityToolLogic() {}

    public static int storedEnergy(ToolAbilitySpec spec, ItemStack stack) {
        if (!spec.powered()) {
            return 0;
        }
        if (!stack.hasTag() || !stack.getTag().contains(ENERGY_TAG)) {
            return spec.powerCapacity();
        }
        int stored = stack.getTag().getInt(ENERGY_TAG);
        return Math.max(0, Math.min(spec.powerCapacity(), stored));
    }

    public static void setStoredEnergy(ToolAbilitySpec spec, ItemStack stack, int energy) {
        if (!spec.powered()) {
            return;
        }
        stack.getOrCreateTag().putInt(ENERGY_TAG,
            Math.max(0, Math.min(spec.powerCapacity(), energy)));
    }

    public static int storedFuel(ToolAbilitySpec spec, ItemStack stack) {
        if (!spec.fueled()) {
            return 0;
        }
        if (!stack.hasTag() || !stack.getTag().contains(FUEL_TAG)) {
            return spec.fuelCapacity();
        }
        int stored = stack.getTag().getInt(FUEL_TAG);
        return Math.max(0, Math.min(spec.fuelCapacity(), stored));
    }

    public static void setStoredFuel(ToolAbilitySpec spec, ItemStack stack, int fuel) {
        if (!spec.fueled()) {
            return;
        }
        stack.getOrCreateTag().putInt(FUEL_TAG,
            Math.max(0, Math.min(spec.fuelCapacity(), fuel)));
    }

    public static boolean canOperate(ToolAbilitySpec spec, ItemStack stack) {
        if (spec.powered()) {
            return storedEnergy(spec, stack) >= spec.powerConsumption();
        }
        if (spec.fueled()) {
            return storedFuel(spec, stack) >= spec.fuelConsumption();
        }
        return true;
    }

    private static void consumePower(ToolAbilitySpec spec, ItemStack stack) {
        if (spec.powered()) {
            setStoredEnergy(spec, stack, storedEnergy(spec, stack) - spec.powerConsumption());
        } else if (spec.fueled()) {
            setStoredFuel(spec, stack, storedFuel(spec, stack) - spec.fuelConsumption());
        }
    }

    /** Powered tools burn FE, fueled tools drink fuel, regular tools take durability damage. */
    private static void consumeForBlock(ToolAbilitySpec spec, ItemStack stack, Player player) {
        if (spec.powered() || spec.fueled()) {
            consumePower(spec, stack);
        } else {
            stack.hurtAndBreak(1, player,
                brokenEntity -> brokenEntity.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        }
    }

    public static boolean isBarVisible(ToolAbilitySpec spec, ItemStack stack) {
        if (spec.powered()) {
            return storedEnergy(spec, stack) < spec.powerCapacity();
        }
        if (spec.fueled()) {
            return storedFuel(spec, stack) < spec.fuelCapacity();
        }
        return false;
    }

    public static int barWidth(ToolAbilitySpec spec, ItemStack stack) {
        int stored;
        int capacity;
        if (spec.powered()) {
            stored = storedEnergy(spec, stack);
            capacity = spec.powerCapacity();
        } else if (spec.fueled()) {
            stored = storedFuel(spec, stack);
            capacity = spec.fuelCapacity();
        } else {
            return 0;
        }
        if (capacity <= 0) {
            return 0;
        }
        return Math.min(13, Math.round(13.0F * stored / capacity));
    }

    public static int barColor() {
        return 0x33CC33;
    }

    public static ICapabilityProvider capabilityProvider(ToolAbilitySpec spec, ItemStack stack) {
        if (spec.powered()) {
            return new ToolEnergy(spec, stack);
        }
        if (spec.fueled()) {
            return new ToolFluid(spec, stack);
        }
        return null;
    }

    /** Fueled tools expose a single-tank item fluid handler; they never give fuel back. */
    private static final class ToolFluid implements ICapabilityProvider, IFluidHandlerItem {

        private final ToolAbilitySpec spec;
        private final ItemStack stack;
        private final LazyOptional<IFluidHandlerItem> optional = LazyOptional.of(() -> this);

        ToolFluid(ToolAbilitySpec spec, ItemStack stack) {
            this.spec = spec;
            this.stack = stack;
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap,
                net.minecraft.core.Direction side) {
            if (cap == ForgeCapabilities.FLUID_HANDLER_ITEM) {
                return optional.cast();
            }
            return LazyOptional.empty();
        }

        @Override
        public ItemStack getContainer() {
            return stack;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            int amount = storedFuel(spec, stack);
            if (amount <= 0 || spec.acceptedFuels().isEmpty()) {
                return FluidStack.EMPTY;
            }
            var fluid = ForgeRegistries.FLUIDS.getValue(
                new net.minecraft.resources.ResourceLocation(spec.acceptedFuels().get(0)));
            if (fluid == null) {
                return FluidStack.EMPTY;
            }
            return new FluidStack(fluid, amount);
        }

        @Override
        public int getTankCapacity(int tank) {
            return spec.fuelCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack fluid) {
            if (fluid.isEmpty()) {
                return false;
            }
            var key = ForgeRegistries.FLUIDS.getKey(fluid.getFluid());
            return key != null && spec.acceptsFuel(key.getPath());
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isFluidValid(0, resource)) {
                return 0;
            }
            int stored = storedFuel(spec, stack);
            int accepted = Math.min(Math.min(resource.getAmount(), spec.fuelFillRate()),
                spec.fuelCapacity() - stored);
            if (accepted <= 0) {
                return 0;
            }
            if (action.execute()) {
                setStoredFuel(spec, stack, stored + accepted);
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }

    private static final class ToolEnergy implements ICapabilityProvider, IEnergyStorage {

        private final ToolAbilitySpec spec;
        private final ItemStack stack;
        private final LazyOptional<IEnergyStorage> optional = LazyOptional.of(() -> this);

        ToolEnergy(ToolAbilitySpec spec, ItemStack stack) {
            this.spec = spec;
            this.stack = stack;
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap,
                net.minecraft.core.Direction side) {
            if (cap == ForgeCapabilities.ENERGY) {
                return optional.cast();
            }
            return LazyOptional.empty();
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int stored = storedEnergy(spec, stack);
            int accepted = Math.min(Math.min(maxReceive, spec.powerChargeRate()),
                spec.powerCapacity() - stored);
            if (accepted <= 0) {
                return 0;
            }
            if (!simulate) {
                setStoredEnergy(spec, stack, stored + accepted);
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return storedEnergy(spec, stack);
        }

        @Override
        public int getMaxEnergyStored() {
            return spec.powerCapacity();
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }

    public static InteractionResultHolder<ItemStack> cycle(ToolAbilitySpec spec, Level level,
            Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            int next;
            if (player.isShiftKeyDown()) {
                next = 0;
            } else {
                next = (spec.presetIndex(stack) + 1) % spec.presetCount();
            }
            applyPreset(spec, stack, next);
            ToolAbilitySpec.Preset preset = spec.presetAt(next);
            player.displayClientMessage(Component.translatable(
                "tooltip.hbm1201machine.ability.current",
                ToolAbilitySpec.describe(preset)), true);
            float pitch;
            if (preset.isNone()) {
                pitch = 0.75F;
            } else {
                pitch = 1.25F;
            }
            player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,
                0.25F, pitch);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Applies a preset without playing feedback; also used by the development probe. */
    public static void applyPreset(ToolAbilitySpec spec, ItemStack stack, int index) {
        spec.setPresetIndex(stack, index);
        applyEnchantments(stack, spec.presetAt(index));
    }

    private static void applyEnchantments(ItemStack stack, ToolAbilitySpec.Preset preset) {
        Map<Enchantment, Integer> enchants =
            new HashMap<>(EnchantmentHelper.getEnchantments(stack));
        enchants.remove(Enchantments.SILK_TOUCH);
        enchants.remove(Enchantments.BLOCK_FORTUNE);
        if (preset.harvest() != null) {
            if (preset.harvest().harvest() == ToolAbilitySpec.Harvest.SILK) {
                enchants.put(Enchantments.SILK_TOUCH, 1);
            } else if (preset.harvest().harvest() == ToolAbilitySpec.Harvest.LUCK) {
                enchants.put(Enchantments.BLOCK_FORTUNE,
                    ToolAbilitySpec.luckPower(preset.harvest().level()));
            }
        }
        EnchantmentHelper.setEnchantments(enchants, stack);
    }

    /**
     * Forge hook that runs before the block is removed. The conversion harvest abilities own the
     * reference block's drops, so they cancel the vanilla break; the explosion area ability does
     * the same and lets the explosion carve the block.
     */
    public static boolean onBlockStartBreak(ToolAbilitySpec spec, ItemStack stack, Level level,
            BlockPos pos, Player player) {
        if (level.isClientSide) {
            return false;
        }
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        if (!canOperate(spec, stack)) {
            return false;
        }
        BlockState state = server.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(server, pos) < 0.0F) {
            return false;
        }
        if (!stack.isCorrectToolForDrops(state)) {
            return false;
        }
        ToolAbilitySpec.Preset preset = spec.presetAt(spec.presetIndex(stack));
        if (preset.harvest() != null
            && ToolAbilitySpec.isConversion(preset.harvest().harvest())) {
            breakWithHarvest(server, player, stack, spec, preset.harvest().harvest(), pos, state);
            if (preset.area() != null
                && preset.area().area() != ToolAbilitySpec.Area.EXPLOSION) {
                breakAreaWithHarvest(server, player, stack, spec, preset, pos, state);
            }
            return true;
        }
        if (preset.area() != null
            && preset.area().area() == ToolAbilitySpec.Area.EXPLOSION) {
            float strength = ToolAbilitySpec.explosionStrength(preset.area().level());
            server.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                strength, Level.ExplosionInteraction.TNT);
            consumeForBlock(spec, stack, player);
            return true;
        }
        return false;
    }

    /** Called after the reference block was destroyed; breaks the extra preset blocks. */
    public static void afterMine(ToolAbilitySpec spec, ItemStack stack, Level level,
            BlockState state, BlockPos pos, LivingEntity entity) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (!(entity instanceof Player player)) {
            return;
        }
        if (!canOperate(spec, stack)) {
            return;
        }
        ToolAbilitySpec.Preset preset = spec.presetAt(spec.presetIndex(stack));
        if (preset.area() == null) {
            return;
        }
        if (preset.area().area() == ToolAbilitySpec.Area.EXPLOSION) {
            return;
        }
        if (spec.powered() || spec.fueled()) {
            // Vanilla already damaged a durability tool for the reference block.
            consumeForBlock(spec, stack, player);
        }
        breakAreaPlain(server, player, stack, spec, preset, pos, state);
    }

    private static void breakAreaPlain(ServerLevel server, Player player, ItemStack stack,
            ToolAbilitySpec spec, ToolAbilitySpec.Preset preset, BlockPos pos,
            BlockState state) {
        Block refBlock = state.getBlock();
        float refSpeed = state.getDestroySpeed(server, pos);
        List<BlockPos> targets = collectTargets(server, player, preset.area(), pos, refBlock);
        int broken = 0;
        for (BlockPos target : targets) {
            if (broken >= MAX_EXTRA_BLOCKS || stack.isEmpty()) {
                break;
            }
            BlockState targetState = validTarget(server, stack, target, refSpeed);
            if (targetState == null) {
                continue;
            }
            BlockEntity blockEntity = server.getBlockEntity(target);
            targetState.getBlock().playerDestroy(server, player, target, targetState,
                blockEntity, stack);
            server.removeBlock(target, false);
            server.levelEvent(2001, target, Block.getId(targetState));
            consumeForBlock(spec, stack, player);
            broken++;
        }
    }

    private static void breakAreaWithHarvest(ServerLevel server, Player player, ItemStack stack,
            ToolAbilitySpec spec, ToolAbilitySpec.Preset preset, BlockPos pos, BlockState state) {
        Block refBlock = state.getBlock();
        float refSpeed = state.getDestroySpeed(server, pos);
        List<BlockPos> targets = collectTargets(server, player, preset.area(), pos, refBlock);
        int broken = 0;
        for (BlockPos target : targets) {
            if (broken >= MAX_EXTRA_BLOCKS || stack.isEmpty()) {
                break;
            }
            BlockState targetState = validTarget(server, stack, target, refSpeed);
            if (targetState == null) {
                continue;
            }
            breakWithHarvest(server, player, stack, spec, preset.harvest().harvest(), target,
                targetState);
            broken++;
        }
    }

    /** Returns the target state when it is safe to break, or null when it should be skipped. */
    private static BlockState validTarget(ServerLevel server, ItemStack stack, BlockPos target,
            float refSpeed) {
        if (!server.hasChunkAt(target)) {
            return null;
        }
        BlockState targetState = server.getBlockState(target);
        if (targetState.isAir()) {
            return null;
        }
        float speed = targetState.getDestroySpeed(server, target);
        if (speed < 0.0F) {
            return null;
        }
        if (refSpeed > 0.0F && speed > refSpeed * 10.0F) {
            return null;
        }
        if (!stack.isCorrectToolForDrops(targetState)) {
            return null;
        }
        return targetState;
    }

    private static void breakWithHarvest(ServerLevel server, Player player, ItemStack stack,
            ToolAbilitySpec spec, ToolAbilitySpec.Harvest harvest, BlockPos pos,
            BlockState state) {
        BlockEntity blockEntity = server.getBlockEntity(pos);
        List<ItemStack> drops = Block.getDrops(state, server, pos, blockEntity, player, stack);
        List<ItemStack> output = convertDrops(server, harvest, state, drops);
        server.removeBlock(pos, false);
        server.levelEvent(2001, pos, Block.getId(state));
        for (ItemStack drop : output) {
            Block.popResource(server, pos, drop);
        }
        consumeForBlock(spec, stack, player);
    }

    private static List<ItemStack> convertDrops(ServerLevel server,
            ToolAbilitySpec.Harvest harvest, BlockState state, List<ItemStack> drops) {
        if (harvest == ToolAbilitySpec.Harvest.SMELTER) {
            return smeltDrops(server, drops);
        }
        if (harvest == ToolAbilitySpec.Harvest.SHREDDER) {
            return shredderDrops(server, state, drops);
        }
        if (harvest == ToolAbilitySpec.Harvest.CENTRIFUGE) {
            return centrifugeDrops(server, state, drops);
        }
        if (harvest == ToolAbilitySpec.Harvest.CRYSTALLIZER) {
            return crystallizerDrops(server, state, drops);
        }
        if (harvest == ToolAbilitySpec.Harvest.MERCURY) {
            return mercuryDrops(server, state, drops);
        }
        return drops;
    }

    private static List<ItemStack> smeltDrops(ServerLevel server, List<ItemStack> drops) {
        List<ItemStack> output = new ArrayList<>();
        for (ItemStack drop : drops) {
            ItemStack result = server.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(drop), server)
                .map(recipe -> recipe.getResultItem(server.registryAccess()).copy())
                .orElse(ItemStack.EMPTY);
            if (result.isEmpty()) {
                output.add(drop);
            } else {
                result.setCount(result.getCount() * drop.getCount());
                output.add(result);
            }
        }
        return output;
    }

    private static ItemStack blockInput(BlockState state) {
        if (state.getBlock().asItem() == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(state.getBlock().asItem());
    }

    private static List<ItemStack> shredderDrops(ServerLevel server, BlockState state,
            List<ItemStack> fallback) {
        ItemStack input = blockInput(state);
        if (input.isEmpty()) {
            return fallback;
        }
        ShredderRecipe recipe = server.getRecipeManager()
            .getRecipeFor(ModRecipeTypes.SHREDDER.get(), new SimpleContainer(input), server)
            .orElse(null);
        if (recipe == null || recipe.result().isEmpty()) {
            return fallback;
        }
        return Collections.singletonList(recipe.result());
    }

    private static List<ItemStack> centrifugeDrops(ServerLevel server, BlockState state,
            List<ItemStack> fallback) {
        ItemStack input = blockInput(state);
        if (input.isEmpty()) {
            return fallback;
        }
        CentrifugeRecipe recipe = server.getRecipeManager()
            .getRecipeFor(ModRecipeTypes.CENTRIFUGE.get(), new SimpleContainer(input), server)
            .orElse(null);
        if (recipe == null) {
            return fallback;
        }
        List<ItemStack> output = new ArrayList<>();
        for (int i = 0; i < recipe.resultCount(); i++) {
            ItemStack result = recipe.result(i);
            if (!result.isEmpty()) {
                output.add(result);
            }
        }
        if (output.isEmpty()) {
            return fallback;
        }
        return output;
    }

    private static List<ItemStack> crystallizerDrops(ServerLevel server, BlockState state,
            List<ItemStack> fallback) {
        ItemStack input = blockInput(state);
        if (input.isEmpty()) {
            return fallback;
        }
        CrystallizerRecipe recipe = server.getRecipeManager()
            .getRecipeFor(ModRecipeTypes.CRYSTALLIZER.get(), new SimpleContainer(input), server)
            .orElse(null);
        if (recipe == null || recipe.result().isEmpty()) {
            return fallback;
        }
        return Collections.singletonList(recipe.result());
    }

    private static List<ItemStack> mercuryDrops(ServerLevel server, BlockState state,
            List<ItemStack> fallback) {
        int amount = 0;
        if (state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)) {
            amount = 4 + server.random.nextInt(5);
        } else if (state.is(Blocks.REDSTONE_BLOCK)) {
            amount = 8 + server.random.nextInt(7);
        }
        if (amount <= 0) {
            return fallback;
        }
        var mercury = org.ffp.hbm1201resource.common.init.ModItems.LEGACY_MATERIAL_ITEMS
            .get("ingot_mercury");
        if (mercury == null) {
            return fallback;
        }
        return Collections.singletonList(new ItemStack(mercury.get(), amount));
    }

    private static List<BlockPos> collectTargets(ServerLevel level, Player player,
            ToolAbilitySpec.AreaEntry area, BlockPos pos, Block refBlock) {
        if (area.area() == ToolAbilitySpec.Area.RECURSION) {
            return collectRecursion(level, pos, refBlock,
                ToolAbilitySpec.recursionRadius(area.level()));
        }
        int range = ToolAbilitySpec.hammerRange(area.level());
        if (area.area() == ToolAbilitySpec.Area.HAMMER) {
            return collectHammer(pos, range, false, player);
        }
        return collectHammer(pos, range, true, player);
    }

    private static List<BlockPos> collectRecursion(ServerLevel level, BlockPos origin,
            Block refBlock, int radius) {
        List<BlockPos> targets = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        visited.add(origin);
        double radiusSq = (double) radius * radius;
        while (!queue.isEmpty() && visited.size() < MAX_RECURSION_VISITS
            && targets.size() < MAX_EXTRA_BLOCKS) {
            BlockPos current = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        BlockPos next = current.offset(dx, dy, dz);
                        if (visited.contains(next)) {
                            continue;
                        }
                        if (next.distSqr(origin) > radiusSq) {
                            continue;
                        }
                        BlockState state = level.getBlockState(next);
                        if (state.getBlock() != refBlock) {
                            continue;
                        }
                        visited.add(next);
                        targets.add(next);
                        queue.add(next);
                    }
                }
            }
        }
        return targets;
    }

    private static List<BlockPos> collectHammer(BlockPos pos, int range, boolean flat,
            Player player) {
        int xRange = range;
        int yRange = range;
        int zRange = range;
        if (flat) {
            Vec3 eye = player.getEyePosition();
            Vec3 center = Vec3.atCenterOf(pos);
            double dx = Math.abs(eye.x - center.x);
            double dy = Math.abs(eye.y - center.y);
            double dz = Math.abs(eye.z - center.z);
            if (dy >= dx && dy >= dz) {
                yRange = 0;
            } else if (dx >= dz) {
                xRange = 0;
            } else {
                zRange = 0;
            }
        }
        List<BlockPos> targets = new ArrayList<>();
        for (int dx = -xRange; dx <= xRange; dx++) {
            for (int dy = -yRange; dy <= yRange; dy++) {
                for (int dz = -zRange; dz <= zRange; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    targets.add(pos.offset(dx, dy, dz));
                    if (targets.size() >= MAX_EXTRA_BLOCKS) {
                        return targets;
                    }
                }
            }
        }
        return targets;
    }

    /** Always-active weapon modifiers: STUN, VAMPIRE, FIRE, PHOSPHORUS and BEHEADER. */
    public static void onHurt(ToolAbilitySpec spec, ItemStack stack, LivingEntity target,
            LivingEntity attacker) {
        if (!(attacker.level() instanceof ServerLevel server)) {
            return;
        }
        if (spec.powered() || spec.fueled()) {
            if (!canOperate(spec, stack)) {
                return;
            }
            consumePower(spec, stack);
        }
        if (spec.stunSeconds() > 0) {
            int duration = spec.stunSeconds() * 20;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 4));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 4));
        }
        if (spec.vampireLevel() >= 0 && !target.isDeadOrDying() && target.getHealth() > 0.0F) {
            float amount = ToolAbilitySpec.vampireAmount(spec.vampireLevel());
            target.hurt(server.damageSources().magic(), amount);
            attacker.heal(amount);
        }
        if (spec.fireLevel() >= 0) {
            target.setSecondsOnFire(ToolAbilitySpec.fireSeconds(spec.fireLevel()));
        }
        if (spec.phosphorusLevel() >= 0) {
            target.setSecondsOnFire(ToolAbilitySpec.phosphorusSeconds(spec.phosphorusLevel()));
        }
        if (spec.beheader() && target.isDeadOrDying()) {
            dropHead(server, target);
        }
    }

    private static void dropHead(ServerLevel server, LivingEntity target) {
        ItemStack drop;
        if (target instanceof WitherSkeleton) {
            if (server.random.nextInt(20) == 0) {
                drop = new ItemStack(Items.WITHER_SKELETON_SKULL);
            } else {
                drop = new ItemStack(Items.COAL, 3);
            }
        } else if (target instanceof Skeleton) {
            drop = new ItemStack(Items.SKELETON_SKULL);
        } else if (target instanceof Zombie) {
            drop = new ItemStack(Items.ZOMBIE_HEAD);
        } else if (target instanceof Creeper) {
            drop = new ItemStack(Items.CREEPER_HEAD);
        } else if (target instanceof MagmaCube) {
            drop = new ItemStack(Items.MAGMA_CREAM, 3);
        } else if (target instanceof Slime) {
            drop = new ItemStack(Items.SLIME_BALL, 3);
        } else if (target instanceof Player player) {
            drop = new ItemStack(Items.PLAYER_HEAD);
            drop.getOrCreateTag().putString("SkullOwner", player.getGameProfile().getName());
        } else {
            target.spawnAtLocation(new ItemStack(Items.ROTTEN_FLESH, 3));
            target.spawnAtLocation(new ItemStack(Items.BONE, 2));
            return;
        }
        target.spawnAtLocation(drop);
    }

    public static boolean isFoil(ToolAbilitySpec spec, ItemStack stack) {
        return spec.presetIndex(stack) != 0;
    }

    public static void appendTooltip(ToolAbilitySpec spec, ItemStack stack,
            List<Component> tooltip) {
        if (spec.powered()) {
            tooltip.add(Component.literal(storedEnergy(spec, stack) + " / "
                + spec.powerCapacity() + " FE").withStyle(ChatFormatting.GRAY));
        }
        if (spec.fueled()) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.ability.fuel",
                storedFuel(spec, stack), spec.fuelCapacity()).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("tooltip.hbm1201machine.ability.header")
            .withStyle(ChatFormatting.GRAY));
        for (int i = 1; i < spec.presetCount(); i++) {
            tooltip.add(Component.literal("  ")
                .append(ToolAbilitySpec.describe(spec.presetAt(i)))
                .withStyle(ChatFormatting.GOLD));
        }
        if (spec.stunSeconds() > 0) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.ability.stun",
                spec.stunSeconds()).withStyle(ChatFormatting.RED));
        }
        if (spec.vampireLevel() >= 0) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.ability.vampire",
                ToolAbilitySpec.vampireAmount(spec.vampireLevel()))
                .withStyle(ChatFormatting.RED));
        }
        if (spec.fireLevel() >= 0) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.ability.fire",
                ToolAbilitySpec.fireSeconds(spec.fireLevel())).withStyle(ChatFormatting.RED));
        }
        if (spec.phosphorusLevel() >= 0) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.ability.phosphorus",
                ToolAbilitySpec.phosphorusSeconds(spec.phosphorusLevel()))
                .withStyle(ChatFormatting.RED));
        }
        if (spec.beheader()) {
            tooltip.add(Component.translatable("tooltip.hbm1201machine.ability.beheader")
                .withStyle(ChatFormatting.RED));
        }
        tooltip.add(Component.translatable("tooltip.hbm1201machine.ability.current",
            ToolAbilitySpec.describe(spec.presetAt(spec.presetIndex(stack))))
            .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.hbm1201machine.ability.cycle")
            .withStyle(ChatFormatting.DARK_GRAY));
    }
}
