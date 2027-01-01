package org.ffp.hbm1201resource.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
 * Ported legacy battery (battery pack / capacitor / self-charging isotope battery).
 *
 * <p>Internal storage is {@code long} (old capacities exceed int); the Forge
 * {@link IEnergyStorage} surface used by machine battery slots is clamped to int.
 * A fresh battery starts full, matching the legacy {@code ItemBattery#getCharge}.
 */
public class LegacyBatteryItem extends LegacyItem {

    public static final String ENERGY_TAG = "Energy";

    private final long capacity;
    private final long maxReceive;
    private final long maxExtract;
    private final boolean selfCharging;
    private final boolean creative;

    public LegacyBatteryItem(Properties properties, String id, long capacity,
                             long maxReceive, long maxExtract,
                             boolean selfCharging, boolean creative) {
        super(properties.stacksTo(1), id);
        this.capacity = Math.max(0, capacity);
        this.maxReceive = Math.max(0, maxReceive);
        this.maxExtract = Math.max(0, maxExtract);
        this.selfCharging = selfCharging;
        this.creative = creative;
    }

    public long capacity() {
        return capacity;
    }

    public static long stored(ItemStack stack, LegacyBatteryItem item) {
        if (item.creative) return Long.MAX_VALUE / 2;
        if (item.selfCharging) return item.capacity;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ENERGY_TAG)) return item.capacity;
        return Math.max(0, Math.min(item.capacity, tag.getLong(ENERGY_TAG)));
    }

    public static void setStored(ItemStack stack, long energy) {
        stack.getOrCreateTag().putLong(ENERGY_TAG, Math.max(0, energy));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (creative) {
            tooltip.add(Component.translatable("tooltip.hbm1201resource.battery.infinite").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal(UnitFormat.fe(stored(stack, this)) + " / " + UnitFormat.fe(capacity))
                .withStyle(ChatFormatting.GRAY));
        }
        if (selfCharging) tooltip.add(Component.translatable("tooltip.hbm1201resource.battery.self_charging").withStyle(ChatFormatting.GREEN));
        if (maxReceive > 0) tooltip.add(Component.translatable("tooltip.hbm1201resource.battery.charge",
            UnitFormat.fePerTick(maxReceive)).withStyle(ChatFormatting.GRAY));
        if (maxExtract > 0) tooltip.add(Component.translatable("tooltip.hbm1201resource.battery.discharge",
            UnitFormat.fePerTick(maxExtract)).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !creative;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        if (capacity <= 0) return 0;
        return (int) Math.min(13, Math.round(13.0D * stored(stack, this) / capacity));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x33CC33;
    }

    @Override
    public @Nullable ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new Provider(stack);
    }

    private final class Provider implements ICapabilityProvider {
        private final LazyOptional<IEnergyStorage> optional;

        private Provider(ItemStack stack) {
            this.optional = LazyOptional.of(() -> new BatteryStorage(stack));
        }

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return cap == ForgeCapabilities.ENERGY ? optional.cast() : LazyOptional.empty();
        }
    }

    private final class BatteryStorage implements IEnergyStorage {
        private final ItemStack stack;

        private BatteryStorage(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (creative || selfCharging || maxReceive <= 0) return 0;
            long current = stored(stack, LegacyBatteryItem.this);
            long accepted = Math.min(Math.min((long) maxReceive, LegacyBatteryItem.this.maxReceive),
                capacity - current);
            if (accepted <= 0) return 0;
            if (!simulate) setStored(stack, current + accepted);
            return (int) Math.min(Integer.MAX_VALUE, accepted);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            if (creative) return maxExtract;
            if (selfCharging) return (int) Math.min(Integer.MAX_VALUE, Math.min((long) maxExtract, capacity));
            long current = stored(stack, LegacyBatteryItem.this);
            long extracted = Math.min(Math.min((long) maxExtract, LegacyBatteryItem.this.maxExtract), current);
            if (extracted <= 0) return 0;
            if (!simulate) setStored(stack, current - extracted);
            return (int) Math.min(Integer.MAX_VALUE, extracted);
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, stored(stack, LegacyBatteryItem.this));
        }

        @Override
        public int getMaxEnergyStored() {
            return creative ? Integer.MAX_VALUE : (int) Math.min(Integer.MAX_VALUE, capacity);
        }

        @Override
        public boolean canExtract() {
            return creative || selfCharging || maxExtract > 0;
        }

        @Override
        public boolean canReceive() {
            return !creative && !selfCharging && maxReceive > 0;
        }
    }
}
