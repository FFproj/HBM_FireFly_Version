package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ported legacy {@code ItemInfiniteFluid} ({@code fluid_barrel_infinite}).
 *
 * <p>The old item was a 1,000,000,000 mB source whose type was fixed at construction; here the
 * type is chosen once by filling it (a bucket or tank click sets the fluid) and then it drains
 * without ever emptying. Filling an already-typed barrel with a different fluid is rejected.
 */
public class InfiniteFluidBarrelItem extends Item {

    /** Old {@code ItemInfiniteFluid} amount. */
    public static final int AMOUNT = 1_000_000_000;

    public InfiniteFluidBarrelItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Nullable
    public static String fluidKey(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return null;
        String key = tag.getString(ResourceFluidContainerItem.FLUID_TAG);
        return key.isBlank() ? null : key;
    }

    @Nullable
    public static String fluidId(ItemStack stack) {
        String key = fluidKey(stack);
        if (key == null) return null;
        String id = ResourceFluids.idOf(ForgeRegistries.FLUIDS.getValue(ResourceLocation.tryParse(key)));
        return id;
    }

    @Override
    public Component getName(ItemStack stack) {
        String id = fluidId(stack);
        return id == null
            ? Component.translatable(getDescriptionId() + ".empty")
            : Component.translatable(getDescriptionId(), Component.translatable("fluid.hbm1201resource." + id));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm1201resource.infinite_barrel")
            .withStyle(ChatFormatting.GOLD));
        String id = fluidId(stack);
        if (id == null) {
            tooltip.add(Component.translatable("tooltip.hbm1201resource.infinite_barrel.empty")
                .withStyle(ChatFormatting.GRAY));
        } else if (FluidTraits.get(id) != null) {
            tooltip.add(Component.translatable("fluid.hbm1201resource." + id)
                .withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new Provider(stack);
    }

    private static final class Provider implements ICapabilityProvider {
        private final LazyOptional<IFluidHandlerItem> holder;

        private Provider(ItemStack stack) {
            this.holder = LazyOptional.of(() -> new Handler(stack));
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(cap, holder);
        }
    }

    private static final class Handler implements IFluidHandlerItem {
        private final ItemStack stack;

        private Handler(ItemStack stack) {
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
            String key = fluidKey(stack);
            if (key == null) return FluidStack.EMPTY;
            Fluid fluid = ForgeRegistries.FLUIDS.getValue(ResourceLocation.tryParse(key));
            return fluid == null || fluid == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(fluid, AMOUNT);
        }

        @Override
        public int getTankCapacity(int tank) {
            return AMOUNT;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack fluid) {
            String id = ResourceFluids.idOf(fluid.getFluid());
            if (id == null) return false;
            FluidStack current = getFluidInTank(0);
            return current.isEmpty() || current.isFluidEqual(fluid);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isFluidValid(0, resource)) return 0;
            int accepted = Math.min(AMOUNT, resource.getAmount());
            if (action.execute()) {
                CompoundTag tag = stack.getOrCreateTag();
                tag.putString(ResourceFluidContainerItem.FLUID_TAG, fluidKeyOf(resource));
                tag.remove(ResourceFluidContainerItem.LEGACY_FLUID_TAG);
            }
            return accepted;
        }

        /** The infinite barrel never runs dry, so draining leaves the stack untouched. */
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack current = getFluidInTank(0);
            return !current.isEmpty() && current.isFluidEqual(resource)
                ? new FluidStack(current.getFluid(), Math.min(resource.getAmount(), AMOUNT))
                : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack current = getFluidInTank(0);
            return current.isEmpty() || maxDrain <= 0
                ? FluidStack.EMPTY
                : new FluidStack(current.getFluid(), Math.min(maxDrain, AMOUNT));
        }

        private static String fluidKeyOf(FluidStack stack) {
            ResourceLocation key = ForgeRegistries.FLUIDS.getKey(stack.getFluid());
            return key == null ? "" : key.toString();
        }
    }
}
