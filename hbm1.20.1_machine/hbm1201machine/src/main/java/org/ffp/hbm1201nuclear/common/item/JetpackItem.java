package org.ffp.hbm1201nuclear.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import org.ffp.hbm1201nuclear.common.capability.HbmPlayerProps;
import org.ffp.hbm1201nuclear.common.capability.PlayerPropsCapability;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Old {@code JetpackBase}/{@code JetpackRegular}/{@code JetpackVectorized}/
 * {@code JetpackBooster}/{@code JetpackBreak} fuel tanks.
 *
 * <p>In 1.7.10 these were {@code ItemArmorMod}s that could also be worn directly in the chest slot.
 * The armour-mod system is not ported yet, so this batch exposes them as a zero-armour chestplate:
 * they still act as a jetpack while worn, and can later be attached as a {@code plate_only} mod
 * once {@code ArmorModHandler} exists.</p>
 */
public class JetpackItem extends LegacyArmorItem {

    public static final String NBT_FUEL = "fuel";

    /** Old per-class thrust constants. */
    public enum Kind {
        /** Old {@code JetpackRegular}: straight up, 5-tick fuel tick. */
        REGULAR(0.1D, 0.4D, 0.0D, 0.0D, 5, false, 1.5F),
        /** Old {@code JetpackVectorized}: look-vector thrust, capped at speed 2. */
        VECTOR(0.1D, 0.4D, 0.1D, 2.0D, 3, false, 1.5F),
        /** Old {@code JetpackBooster}: stronger thrust on balefire, capped at speed 5. */
        BOOSTER(0.1D, 0.6D, 0.25D, 5.0D, 1, false, 1.0F),
        /** Old {@code JetpackBreak}: automatic hover while falling. */
        HOVER(0.1D, 0.4D, 0.0D, 0.0D, 5, true, 1.5F);

        final double rise;
        final double riseCap;
        final double vector;
        final double vectorCap;
        final int drainEvery;
        final boolean hover;
        final float pitch;

        Kind(double rise, double riseCap, double vector, double vectorCap, int drainEvery,
             boolean hover, float pitch) {
            this.rise = rise;
            this.riseCap = riseCap;
            this.vector = vector;
            this.vectorCap = vectorCap;
            this.drainEvery = drainEvery;
            this.hover = hover;
            this.pitch = pitch;
        }
    }

    private final Kind kind;
    private final Supplier<Fluid> primaryFluid;
    private final List<Supplier<Fluid>> acceptedFluids;
    private final int maxFuel;
    private final int fillRate;

    public JetpackItem(ArmorMaterial material, Kind kind, Supplier<Fluid> primaryFluid,
                       List<Supplier<Fluid>> acceptedFluids, int maxFuel, int fillRate) {
        super(material, Type.CHESTPLATE, single(), null);
        this.kind = kind;
        this.primaryFluid = primaryFluid;
        this.acceptedFluids = acceptedFluids;
        this.maxFuel = maxFuel;
        this.fillRate = fillRate;
    }

    /** No inline {@code new} in the super arguments (devmonitor constructor instrumentation). */
    private static net.minecraft.world.item.Item.Properties single() {
        return new net.minecraft.world.item.Item.Properties().stacksTo(1);
    }

    public Kind kind() {
        return kind;
    }

    /** Tank size, exposed for the {@code /hbm armor filljetpack} debug command. */
    public int maxFuel() {
        return maxFuel;
    }

    /** Fluid per fuel unit when filling from a tank (old {@code fillRate}). */
    public int fillRate() {
        return fillRate;
    }

    // ------------------------------------------------------------------ fuel

    /** Old {@code JetpackFueledBase.getFuel}: a fresh jetpack is empty. */
    public int getFuel(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(NBT_FUEL)) return 0;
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

    // ------------------------------------------------------------------ tick

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot,
                              boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!(entity instanceof Player player)) return;
        if (player.getItemBySlot(EquipmentSlot.CHEST) != stack) return;
        HbmPlayerProps props = PlayerPropsCapability.get(player);
        if (props == null) return;
        if (getFuel(stack) <= 0) return;

        boolean active = props.isJetpackActive();
        boolean lifting;
        boolean hovering = false;

        if (kind.hover) {
            // Old JetpackBreak: sneaking while the key is down drops the hover.
            boolean wantsHover = player.isShiftKeyDown() && active;
            boolean shouldHover = wantsHover || !player.isShiftKeyDown();
            lifting = active && !wantsHover;
            hovering = !lifting && shouldHover && !player.onGround()
                && props.backpackEnabled();
        } else {
            lifting = active;
        }

        if (lifting) {
            lift(player);
            if (!level.isClientSide && player.tickCount % kind.drainEvery == 0) {
                setFuel(stack, getFuel(stack) - 1);
            }
        } else if (hovering) {
            glide(player);
            if (!level.isClientSide && player.tickCount % 10 == 0) {
                setFuel(stack, getFuel(stack) - 1);
            }
        }
    }

    /** Old {@code JetpackRegular}/{@code Vectorized}/{@code Booster} thrust. */
    private void lift(Player player) {
        Vec3 motion = player.getDeltaMovement();
        double y = motion.y;
        if (y < kind.riseCap) {
            y += kind.rise;
        }

        if (kind.vector > 0.0D) {
            Vec3 look = player.getLookAngle();
            if (motion.length() < kind.vectorCap) {
                double vx = motion.x + look.x * kind.vector;
                double vy = y + look.y * kind.vector;
                double vz = motion.z + look.z * kind.vector;
                player.setDeltaMovement(vx, vy, vz);
                if (look.y > 0.0D) player.fallDistance = 0.0F;
            } else {
                player.setDeltaMovement(motion.x, y, motion.z);
            }
        } else {
            player.setDeltaMovement(motion.x, y, motion.z);
            player.fallDistance = 0.0F;
        }

        if (!player.level().isClientSide) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                org.ffp.hbm1201machine.common.init.ModSounds.WEAPON_FLAMETHROWER_SHOOT.get(),
                SoundSource.PLAYERS, 0.25F, kind.pitch);
        }
    }

    /** Old {@code JetpackBreak} hover: damp the fall, keep air speed. */
    private void glide(Player player) {
        Vec3 motion = player.getDeltaMovement();
        double y = motion.y;
        if (y < -1.0D) {
            y += 0.2D;
        } else if (y < -0.1D) {
            y += 0.1D;
        } else if (y < 0.0D) {
            y = 0.0D;
        }
        player.setDeltaMovement(motion.x * 1.025D, y, motion.z * 1.025D);
        player.fallDistance = 0.0F;

        if (!player.level().isClientSide) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                org.ffp.hbm1201machine.common.init.ModSounds.WEAPON_FLAMETHROWER_SHOOT.get(),
                SoundSource.PLAYERS, 0.25F, kind.pitch);
        }
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount,
                                                   @Nullable T entity, Consumer<T> onBroken) {
        // Old jetpacks are armour-mod items with no durability; fuel is the only resource.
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

    // ------------------------------------------------------------------ capabilities

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new ICapabilityProvider() {
            private final LazyOptional<IFluidHandlerItem> fluid =
                LazyOptional.of(() -> new Handler(stack));

            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> capability,
                                                     @Nullable Direction side) {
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
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }

    // ------------------------------------------------------------------ client

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(org.ffp.hbm1201nuclear.client.armor.JetpackArmorExtensions.INSTANCE);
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
        tooltip.add(Component.literal(name + ": " + getFuel(stack) + " mB / " + maxFuel + " mB")
            .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("hbm1201nuclear.tooltip.jetpack_wear")
            .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("hbm1201nuclear.tooltip.jetpack_toggle")
            .withStyle(ChatFormatting.GRAY));
    }
}
