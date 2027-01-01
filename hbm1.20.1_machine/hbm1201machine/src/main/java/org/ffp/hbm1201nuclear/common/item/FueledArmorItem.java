package org.ffp.hbm1201nuclear.common.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Old {@code ArmorFSBFueled}: steam/diesel suits. Fuel is a plain amount (the accepted fluid is
 * fixed per item), the set only works while every worn piece still has fuel, and damage drains
 * fuel instead of durability.
 *
 * <p>The old {@code IFillableItem} let HBM canisters and tanks fill the suit. Here the suit is a
 * Forge {@code IFluidHandlerItem} (so any fluid handler can fill it) and right-clicking a block
 * with a fluid handler drains that handler into the suit, capped at {@code fillRate} per use.</p>
 */
public class FueledArmorItem extends SetBonusArmorItem {

    public static final String NBT_FUEL = "fuel";

    private final Supplier<Fluid> primaryFluid;
    private final List<Supplier<Fluid>> acceptedFluids;
    private final int maxFuel;
    private final int fillRate;
    private final int consumption;
    private final int drain;
    private final double slowMultiplier;

    public FueledArmorItem(ArmorMaterial material, Type type, Supplier<Fluid> primaryFluid,
                           List<Supplier<Fluid>> acceptedFluids, int maxFuel, int fillRate,
                           int consumption, int drain, double slowMultiplier,
                           MobEffectInstance... effects) {
        super(material, type, single(), null, false, false, effects);
        this.primaryFluid = primaryFluid;
        this.acceptedFluids = acceptedFluids;
        this.maxFuel = maxFuel;
        this.fillRate = fillRate;
        this.consumption = consumption;
        this.drain = drain;
        this.slowMultiplier = slowMultiplier;
    }

    /**
     * Old {@code ArmorDesh.getItemAttributeModifiers}: every steam-suit piece applies a
     * {@code -0.025} multiply-base speed modifier.
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slowMultiplier == 0.0D || slot != getEquipmentSlot()) {
            return super.getDefaultAttributeModifiers(slot);
        }
        java.util.UUID id = java.util.UUID.nameUUIDFromBytes(
            ("hbm_steamsuit_slow_" + getType().getName())
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder =
            ImmutableMultimap.builder();
        builder.putAll(super.getDefaultAttributeModifiers(slot));
        builder.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, "hbm_suit_slow",
            slowMultiplier, AttributeModifier.Operation.MULTIPLY_BASE));
        return builder.build();
    }

    private static net.minecraft.world.item.Item.Properties single() {
        return new net.minecraft.world.item.Item.Properties().stacksTo(1);
    }

    // ------------------------------------------------------------------ fuel

    /** Old {@code getFill}: a stack without NBT starts full. */
    public int getFuel(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(NBT_FUEL)) {
            setFuel(stack, maxFuel);
            return maxFuel;
        }
        return Mth.clamp(tag.getInt(NBT_FUEL), 0, maxFuel);
    }

    public void setFuel(ItemStack stack, int fuel) {
        stack.getOrCreateTag().putInt(NBT_FUEL, Mth.clamp(fuel, 0, maxFuel));
    }

    public boolean accepts(Fluid fluid) {
        if (fluid == null) return false;
        for (Supplier<Fluid> accepted : acceptedFluids) {
            if (accepted.get() == fluid) return true;
        }
        return false;
    }

    @Override
    protected boolean isPieceEnabled(ItemStack stack) {
        // Old ArmorFSBFueled.isArmorEnabled: no fuel means no set bonus.
        return getFuel(stack) > 0;
    }

    // ------------------------------------------------------------------ tick / damage

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity,
                              int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || !(entity instanceof Player player)) return;
        if (drain <= 0 || player.getAbilities().instabuild) return;
        if (player.getItemBySlot(getEquipmentSlot()) != stack) return;
        if (!hasFullSet(player)) return;
        if (level.getGameTime() % 10 != 0) return;
        setFuel(stack, getFuel(stack) - drain);
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity,
                                                   Consumer<T> onBroken) {
        // Old setDamage: durability damage becomes fuel loss, the item itself never breaks.
        setFuel(stack, getFuel(stack) - amount * consumption);
        return 0;
    }

    // ------------------------------------------------------------------ filling

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (getFuel(stack) >= maxFuel) return InteractionResult.PASS;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return InteractionResult.PASS;
        IFluidHandler handler = be
            .getCapability(ForgeCapabilities.FLUID_HANDLER, context.getClickedFace())
            .orElse(null);
        if (handler == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        return fillFrom(handler, stack) > 0
            ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    private int fillFrom(IFluidHandler handler, ItemStack stack) {
        int space = maxFuel - getFuel(stack);
        if (space <= 0) return 0;
        int want = Math.min(fillRate, space);
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack contents = handler.getFluidInTank(tank);
            if (contents.isEmpty() || !accepts(contents.getFluid())) continue;
            FluidStack drained = handler.drain(new FluidStack(contents.getFluid(), want),
                IFluidHandler.FluidAction.SIMULATE);
            if (drained.isEmpty()) continue;
            FluidStack executed = handler.drain(drained, IFluidHandler.FluidAction.EXECUTE);
            if (executed.isEmpty()) continue;
            setFuel(stack, getFuel(stack) + executed.getAmount());
            return executed.getAmount();
        }
        return 0;
    }

    // ------------------------------------------------------------------ fluid capability

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new ICapabilityProvider() {
            private final LazyOptional<IFluidHandlerItem> fluid =
                LazyOptional.of(() -> new Handler(stack));

            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> capability,
                                                     @Nullable net.minecraft.core.Direction side) {
                return capability == ForgeCapabilities.FLUID_HANDLER_ITEM
                    ? fluid.cast() : LazyOptional.empty();
            }
        };
    }

    private final class Handler implements IFluidHandlerItem {

        private final ItemStack stack;

        Handler(ItemStack stack) {
            this.stack = stack;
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
            int fuel = getFuel(stack);
            Fluid fluid = primaryFluid.get();
            return fuel <= 0 || fluid == null ? FluidStack.EMPTY
                : new FluidStack(fluid, fuel);
        }

        @Override
        public int getTankCapacity(int tank) {
            return maxFuel;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack fluidStack) {
            return accepts(fluidStack.getFluid());
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !accepts(resource.getFluid())) return 0;
            int accepted = Math.min(Math.min(resource.getAmount(), fillRate),
                maxFuel - getFuel(stack));
            if (accepted <= 0) return 0;
            if (action.execute()) setFuel(stack, getFuel(stack) + accepted);
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            // Old getUnloadSpeed returned 0: suits are only filled, never drained by pipes.
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }

    // ------------------------------------------------------------------ presentation

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getFuel(stack) < maxFuel;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getFuel(stack) / (float) maxFuel);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x3F76E4;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        Fluid fluid = primaryFluid.get();
        String name = fluid == null ? "Fuel"
            : fluid.getFluidType().getDescription().getString();
        tooltip.add(Component.literal(name + ": " + getFuel(stack) + " / " + maxFuel)
            .withStyle(ChatFormatting.GRAY));
    }
}
