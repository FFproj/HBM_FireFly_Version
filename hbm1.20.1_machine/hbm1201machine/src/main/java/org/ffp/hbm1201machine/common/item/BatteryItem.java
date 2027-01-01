package org.ffp.hbm1201machine.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import com.fireflytech.core.common.util.UnitFormat;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * HBM-style battery item: stores FE in its stack NBT and exposes the Forge {@code IEnergyStorage}
 * capability, so machines with a battery slot can discharge it. The texture is the old HBM
 * {@code battery_creative_new.png}.
 */
public class BatteryItem extends Item {

    public static final String ENERGY_TAG = "Energy";

    private final int capacity;
    private final int maxReceive;
    private final int maxExtract;

    public BatteryItem(Properties properties, int capacity, int maxReceive, int maxExtract) {
        super(properties.stacksTo(1));
        this.capacity = capacity;
        this.maxReceive = Math.max(0, maxReceive);
        this.maxExtract = Math.max(0, maxExtract);
    }

    public int capacity() {
        return capacity;
    }

    public static int getStored(ItemStack stack, int capacity) {
        // A freshly obtained battery starts full; once drained/charged the NBT tag is written.
        if (!stack.hasTag() || !stack.getTag().contains(ENERGY_TAG)) return capacity;
        int stored = stack.getTag().getInt(ENERGY_TAG);
        return Math.max(0, Math.min(capacity, stored));
    }

    public static void setStored(ItemStack stack, int energy) {
        stack.getOrCreateTag().putInt(ENERGY_TAG, Math.max(0, energy));
    }

    @Override
    public @Nullable ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new BatteryEnergy(stack, capacity, maxReceive, maxExtract);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int stored = getStored(stack, capacity);
        tooltip.add(Component.literal(UnitFormat.fe(stored) + " / " + UnitFormat.fe(capacity))
            .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int stored = getStored(stack, capacity);
        return capacity <= 0 ? 0 : Math.min(13, Math.round(13.0F * stored / capacity));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x33CC33;
    }

    private static final class BatteryEnergy implements ICapabilityProvider, IEnergyStorage {

        private final ItemStack stack;
        private final int capacity;
        private final int maxReceive;
        private final int maxExtract;
        private final LazyOptional<IEnergyStorage> optional = LazyOptional.of(() -> this);

        BatteryEnergy(ItemStack stack, int capacity, int maxReceive, int maxExtract) {
            this.stack = stack;
            this.capacity = capacity;
            this.maxReceive = maxReceive;
            this.maxExtract = maxExtract;
        }

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable net.minecraft.core.Direction side) {
            return cap == ForgeCapabilities.ENERGY ? optional.cast() : LazyOptional.empty();
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int stored = getStored(stack, capacity);
            int accepted = Math.min(Math.min(maxReceive, this.maxReceive), capacity - stored);
            if (accepted <= 0) return 0;
            if (!simulate) setStored(stack, stored + accepted);
            return accepted;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            int stored = getStored(stack, capacity);
            int extracted = Math.min(Math.min(maxExtract, this.maxExtract), stored);
            if (extracted <= 0) return 0;
            if (!simulate) setStored(stack, stored - extracted);
            return extracted;
        }

        @Override
        public int getEnergyStored() {
            return getStored(stack, capacity);
        }

        @Override
        public int getMaxEnergyStored() {
            return capacity;
        }

        @Override
        public boolean canExtract() {
            return maxExtract > 0;
        }

        @Override
        public boolean canReceive() {
            return maxReceive > 0;
        }
    }
}
