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
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Ported legacy portable container (canister / gas tank / universal tank / lead tank).
 *
 * <p>The legacy mod stored the fluid in item metadata; 1.20.1 has no metadata, so the fluid id
 * and amount live in NBT ({@code Fluid} + {@code Amount}). The item exposes
 * {@link IFluidHandlerItem} so tanks/pipes (including other mods) can fill and drain it.
 * Capacity is 1,000 mB, matching {@code FluidContainerRegistry} in the legacy source.
 *
 * <p>Both ends of a container family are handlers: the {@code *_empty} item is created with a
 * {@code fullItem} supplier, so filling it from a tank/bucket slot swaps the stack to the
 * {@code *_full} item (and draining that one back to {@code *_empty}).
 */
public class ResourceFluidContainerItem extends Item {

    /** Forge {@link FluidStack} layout: the fluid key and amount live on the item's root tag. */
    public static final String FLUID_TAG = "FluidName";
    /** Pre-2026-10 key (bare legacy id); read-only fallback for existing saves. */
    public static final String LEGACY_FLUID_TAG = "Fluid";
    public static final String AMOUNT_TAG = "Amount";

    /** Which legacy container family this item belongs to; controls which fluids it accepts. */
    public enum Kind {
        CANISTER, GAS_TANK, UNIVERSAL_TANK, LEAD_TANK
    }

    private final int capacity;
    private final Supplier<Item> emptyItem;
    /** Item this stack becomes once it holds fluid; {@code null} for the full variant itself. */
    @Nullable
    private final Supplier<Item> fullItem;
    private final Kind kind;

    public ResourceFluidContainerItem(Properties properties, int capacity, Supplier<Item> emptyItem, Kind kind) {
        this(properties, capacity, emptyItem, null, kind);
    }

    public ResourceFluidContainerItem(Properties properties, int capacity, Supplier<Item> emptyItem,
                                      @Nullable Supplier<Item> fullItem, Kind kind) {
        super(properties.stacksTo(1));
        this.capacity = capacity;
        this.emptyItem = emptyItem;
        this.fullItem = fullItem;
        this.kind = kind;
    }

    public boolean accepts(String fluidId) {
        FluidInfo info = FluidTraits.get(fluidId);
        if (info == null) return false;
        return switch (kind) {
            case CANISTER -> info.hasCanister();
            case GAS_TANK -> info.hasGasTank();
            case UNIVERSAL_TANK -> info.hasUniversalTank() && !info.has(FluidInfo.LEAD_CONTAINER);
            case LEAD_TANK -> info.hasUniversalTank();
        };
    }

    public int capacity() {
        return capacity;
    }

    /**
     * Full fluid registry key stored on the stack ({@code hbm1201resource:oil}). Uses the Forge
     * {@link FluidStack} layout ({@code FluidName} + {@code Amount}) and still reads the pre-2026-10
     * {@code Fluid} key (a bare legacy id) so old saves keep working.
     */
    @Nullable
    public static String fluidKey(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return null;
        if (tag.contains(FLUID_TAG)) {
            String key = tag.getString(FLUID_TAG);
            return key.isBlank() ? null : key;
        }
        if (tag.contains(LEGACY_FLUID_TAG)) {
            String id = tag.getString(LEGACY_FLUID_TAG);
            if (id.isBlank()) return null;
            if (id.contains(":")) return id;
            return id.equals("water") || id.equals("lava")
                ? "minecraft:" + id : Hbm1201resource.MODID + ":" + id;
        }
        return null;
    }

    /** Legacy id (path) used by {@link FluidTraits}/{@link FluidData}, or null for foreign fluids. */
    @Nullable
    public static String getFluidId(ItemStack stack) {
        String key = fluidKey(stack);
        if (key == null) return null;
        ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null) return null;
        if (id.getNamespace().equals("minecraft")
            && (id.getPath().equals("water") || id.getPath().equals("lava"))) {
            return id.getPath();
        }
        return id.getNamespace().equals(Hbm1201resource.MODID) ? id.getPath() : null;
    }

    public static int getAmount(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getInt(AMOUNT_TAG) : 0;
    }

    /** {@code fluidId} may be a full registry key or a legacy bare id. */
    public static ItemStack withFluid(Item item, String fluidId, int amount) {
        ItemStack stack = new ItemStack(item);
        if (fluidId != null && !fluidId.isBlank() && amount > 0) {
            String key = fluidId.contains(":") ? fluidId
                : (fluidId.equals("water") || fluidId.equals("lava")
                    ? "minecraft:" + fluidId : Hbm1201resource.MODID + ":" + fluidId);
            CompoundTag tag = stack.getOrCreateTag();
            tag.remove(LEGACY_FLUID_TAG);
            tag.putString(FLUID_TAG, key);
            tag.putInt(AMOUNT_TAG, amount);
        }
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        String fluidId = getFluidId(stack);
        // Only the full variant has a ".empty" fallback name; the empty item is its own name.
        if (fluidId == null && fullItem == null) {
            return Component.translatable(getDescriptionId() + ".empty");
        }
        if (fluidId == null) return Component.translatable(getDescriptionId());
        return Component.translatable(getDescriptionId(), Component.translatable("fluid.hbm1201resource." + fluidId));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String fluidId = getFluidId(stack);
        if (fluidId == null) return;
        FluidInfo info = FluidTraits.get(fluidId);
        if (info == null) return;

        tooltip.add(Component.translatable("hbm1201resource.tooltip.amount", getAmount(stack), capacity)
            .withStyle(ChatFormatting.GRAY));
        addTrait(tooltip, info, FluidInfo.GASEOUS, "hbm1201resource.trait.gaseous");
        addTrait(tooltip, info, FluidInfo.GASEOUS_ART, "hbm1201resource.trait.gaseous_art");
        addTrait(tooltip, info, FluidInfo.LIQUID, "hbm1201resource.trait.liquid");
        addTrait(tooltip, info, FluidInfo.VISCOUS, "hbm1201resource.trait.viscous");
        if (info.flammableEnergy() > 0) {
            tooltip.add(Component.translatable("hbm1201resource.tooltip.flammable", info.flammableEnergy())
                .withStyle(ChatFormatting.YELLOW));
        }
        if (info.fuelGrade() != FluidInfo.FuelGrade.NONE) {
            tooltip.add(Component.translatable("hbm1201resource.tooltip.combustible", info.combustionEnergy())
                .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("hbm1201resource.tooltip.fuel_grade",
                Component.translatable("hbm1201resource.fuel." + info.fuelGrade().name().toLowerCase()))
                .withStyle(ChatFormatting.GOLD));
        }
        if (info.corrosiveRating() > 0) {
            tooltip.add(Component.translatable("hbm1201resource.trait.corrosive")
                .withStyle(info.corrosiveRating() > 50 ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
        }
        if (info.has(FluidInfo.POISON) || info.poisonLevel() > 0) {
            tooltip.add(Component.translatable("hbm1201resource.trait.poison").withStyle(ChatFormatting.GREEN));
        }
        if (info.ventRadiation() > 0) {
            tooltip.add(Component.translatable("hbm1201resource.trait.radioactive").withStyle(ChatFormatting.YELLOW));
        }
        if (info.has(FluidInfo.POLLUTING)) {
            tooltip.add(Component.translatable("hbm1201resource.trait.polluting").withStyle(ChatFormatting.GOLD));
        }
        addTrait(tooltip, info, FluidInfo.UNSIPHONABLE, "hbm1201resource.trait.unsiphonable");
        addTrait(tooltip, info, FluidInfo.ANTIMATTER, "hbm1201resource.trait.antimatter");
        addTrait(tooltip, info, FluidInfo.PLASMA, "hbm1201resource.trait.plasma");
        addTrait(tooltip, info, FluidInfo.LEAD_CONTAINER, "hbm1201resource.trait.lead_container");
    }

    private static void addTrait(List<Component> tooltip, FluidInfo info, int trait, String key) {
        if (key != null && info.has(trait)) {
            tooltip.add(Component.translatable(key).withStyle(ChatFormatting.BLUE));
        }
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return new ItemStack(emptyItem.get());
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new Provider(stack);
    }

    private final class Provider implements ICapabilityProvider {
        private final LazyOptional<IFluidHandlerItem> holder;

        private Provider(ItemStack stack) {
            this.holder = LazyOptional.of(() -> new Handler(stack));
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(cap, holder);
        }
    }

    private final class Handler implements IFluidHandlerItem {
        private ItemStack stack;

        private Handler(ItemStack stack) {
            this.stack = stack;
        }

        private FluidStack contents() {
            String key = fluidKey(stack);
            if (key == null) return FluidStack.EMPTY;
            ResourceLocation id = ResourceLocation.tryParse(key);
            Fluid fluid = id == null ? null : ForgeRegistries.FLUIDS.getValue(id);
            int amount = getAmount(stack);
            return fluid == null || fluid == Fluids.EMPTY || amount <= 0
                ? FluidStack.EMPTY : new FluidStack(fluid, amount);
        }

        @Override
        public ItemStack getContainer() {
            return contents().isEmpty() ? new ItemStack(emptyItem.get()) : stack;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return contents();
        }

        @Override
        public int getTankCapacity(int tank) {
            return capacity;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack fluid) {
            String id = ResourceFluids.idOf(fluid.getFluid());
            if (id == null || !accepts(id)) return false;
            FluidStack current = contents();
            return current.isEmpty() || current.isFluidEqual(fluid);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return 0;
            String id = ResourceFluids.idOf(resource.getFluid());
            if (id == null || !accepts(id)) return 0;
            FluidStack current = contents();
            if (!current.isEmpty() && !current.isFluidEqual(resource)) return 0;
            int accepted = Math.min(capacity - current.getAmount(), resource.getAmount());
            if (accepted <= 0) return 0;
            if (action.execute()) {
                // The empty item becomes the full variant so the stack shows the right model/name.
                Item target = fullItem != null ? fullItem.get() : stack.getItem();
                stack = withFluid(target, id, current.getAmount() + accepted);
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return FluidStack.EMPTY;
            FluidStack current = contents();
            if (current.isEmpty() || !current.isFluidEqual(resource)) return FluidStack.EMPTY;
            return drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack current = contents();
            if (current.isEmpty() || maxDrain <= 0) return FluidStack.EMPTY;
            int drained = Math.min(maxDrain, current.getAmount());
            FluidStack result = new FluidStack(current.getFluid(), drained);
            if (action.execute()) {
                int remaining = current.getAmount() - drained;
                if (remaining <= 0) {
                    stack = new ItemStack(emptyItem.get());
                } else {
                    stack.getOrCreateTag().putInt(AMOUNT_TAG, remaining);
                }
            }
            return result;
        }
    }
}
