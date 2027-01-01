package org.ffp.hbm1201machine.common.reactor.dfc;

import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.explosion.NukeExplosionScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.menu.DfcCoreMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Old {@code TileEntityCore}: the DFC reaction core. Two generic fuel tanks, two catalyst slots and
 * one AMS core slot. Lasers are not absorbed: {@link #burn(long)} consumes fuel, adds heat and
 * returns the amplified joules so the beam can continue into a receiver.
 */
public class DfcCoreBlockEntity extends BlockEntity implements DfcLaserTarget, MenuProvider {

    public static final int TANK_CAPACITY = 128_000;
    public static final int SLOT_CATALYST_LEFT = 0;
    public static final int SLOT_CORE = 1;
    public static final int SLOT_CATALYST_RIGHT = 2;

    private final HbmFluidTank deuterium = new HbmFluidTank(null, TANK_CAPACITY, 2,
        HbmFluidTank.Mode.BOTH);
    private final HbmFluidTank tritium = new HbmFluidTank(null, TANK_CAPACITY, 2,
        HbmFluidTank.Mode.BOTH);
    private final IFluidHandler handler = FluidHandlers.of(List.of(deuterium, tritium));
    private final LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> handler);
    private final ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == SLOT_CORE) return stack.getItem() instanceof AmsCoreItem;
            return stack.getItem() instanceof AmsCatalystItem;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> inventory);

    private int heat;
    private int field;
    private int color;

    public DfcCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DFC_CORE.get(), pos, state);
    }

    /** Old tank 0: any DFC fuel (hydrogen/deuterium/tritium/...); kept under the old method name. */
    public HbmFluidTank deuteriumTank() {
        return deuterium;
    }

    /** Old tank 1, see {@link #deuteriumTank()}. */
    public HbmFluidTank tritiumTank() {
        return tritium;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int heat() {
        return heat;
    }

    public int field() {
        return field;
    }

    public int color() {
        return color;
    }

    public void setField(int value) {
        field = Math.max(field, value);
        setChanged();
    }

    @Override
    public long receiveLaser(long joules, Direction beamDirection) {
        return burn(joules);
    }

    /** Old {@code TileEntityCore.burn}. Returns the joules that continue down the beam. */
    public long burn(long joules) {
        if (joules <= 0L) return 0L;
        color = computeColor();
        if (!isReady()) return joules;

        long demand = (long) Math.ceil((double) joules / 1_000.0D);
        if (deuterium.getAmount() < demand || tritium.getAmount() < demand) return joules;

        heat += (int) Math.ceil((double) joules / 10_000.0D);
        deuterium.setAmount(deuterium.getAmount() - (int) Math.min(Integer.MAX_VALUE, demand));
        tritium.setAmount(tritium.getAmount() - (int) Math.min(Integer.MAX_VALUE, demand));

        double efficiency = fuelEfficiency(deuterium.getFluid())
            * fuelEfficiency(tritium.getFluid());
        return (long) ((double) joules * coreMultiplier() * efficiency);
    }

    private boolean isReady() {
        if (coreMultiplier() <= 0) return false;
        if (color == 0) return false;
        return fuelEfficiency(deuterium.getFluid()) > 0.0D
            && fuelEfficiency(tritium.getFluid()) > 0.0D;
    }

    private int coreMultiplier() {
        ItemStack core = inventory.getStackInSlot(SLOT_CORE);
        return core.getItem() instanceof AmsCoreItem ams ? ams.multiplier() : 0;
    }

    private int computeColor() {
        ItemStack left = inventory.getStackInSlot(SLOT_CATALYST_LEFT);
        ItemStack right = inventory.getStackInSlot(SLOT_CATALYST_RIGHT);
        if (!(left.getItem() instanceof AmsCatalystItem first)
            || !(right.getItem() instanceof AmsCatalystItem second)) {
            return 0;
        }
        int r = (((first.color() & 0xFF0000) >> 16) + ((second.color() & 0xFF0000) >> 16)) / 2;
        int g = (((first.color() & 0x00FF00) >> 8) + ((second.color() & 0x00FF00) >> 8)) / 2;
        int b = ((first.color() & 0x0000FF) + (second.color() & 0x0000FF)) / 2;
        return r << 16 | g << 8 | b;
    }

    /** Old {@code getFuelEfficiency}: the ten accepted fluids and their output multipliers. */
    public static double fuelEfficiency(@Nullable Fluid fluid) {
        if (fluid == null) return 0.0D;
        if (same(fluid, "hydrogen")) return 1.0D;
        if (same(fluid, "deuterium")) return 1.5D;
        if (same(fluid, "tritium")) return 1.7D;
        if (same(fluid, "oxygen")) return 1.2D;
        if (same(fluid, "peroxide")) return 1.4D;
        if (same(fluid, "xenon")) return 1.5D;
        if (same(fluid, "sas3")) return 2.0D;
        if (same(fluid, "balefire")) return 2.5D;
        if (same(fluid, "amat")) return 2.2D;
        if (same(fluid, "aschrab")) return 2.7D;
        return 0.0D;
    }

    private static boolean same(Fluid fluid, String name) {
        return FluidIds.isSame(fluid,
            FluidIds.byNameOrWaterWithNamespace(name, "hbm1201resource"));
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        color = computeColor();
        if (heat > 0 && heat >= field) {
            if (tooCloseToRecentBlast()) {
                // Old DFC: inside 300 blocks of another detonation only the radiation pulse runs.
                com.fireflytech.core.api.radiation.RadiationSystem.pulseArea(level, worldPosition,
                    100.0D, 6.0D);
                heat = 0;
                field = 0;
            } else {
                explode();
            }
        } else if (heat > 0) {
            com.fireflytech.core.api.radiation.RadiationSystem.pulseArea(level, worldPosition,
                Math.min(100, heat), 3.0D);
        }
        heat = 0;
        if (field > 0) field--;
        sync();
        if (level.getGameTime() % 20L == 0L) setChanged();
    }

    private void sync() {
        if (level != null && !level.isClientSide && level.getGameTime() % 10L == 0L) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game
        .ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    private void explode() {
        int fill = deuterium.getAmount() + tritium.getAmount();
        int mod = heat * 10;
        int size = Math.max(Math.min(fill * mod / (TANK_CAPACITY * 2), 1_000), 50);
        if (level instanceof ServerLevel serverLevel) {
            // Old EntityNukeExplosionMK3: radius = size, heavy fire/cloud; the paced engine
            // replaces the old int-power Level.explode call that could freeze on size 1000.
            NukeExplosionScheduler.schedule(serverLevel, worldPosition,
                ExplosionSpec.builder(ExplosionType.NUKE)
                    .radius(size)
                    .rayStrength(0.5F)
                    .radiation(1_000.0F)
                    .entityDamage(1.0D)
                    .build());
            RECENT.put(new BlastKey(level.dimension(), worldPosition.immutable()),
                level.getGameTime() + 1_200L);
            org.ffp.hbm1201nuclear.common.entity.FleijaCloudEntity.spawnRainbow(
                serverLevel, worldPosition, Math.max(60, size));
        }
        com.fireflytech.core.api.radiation.RadiationSystem.pulseArea(level, worldPosition,
            100.0D, 6.0D);
        heat = 0;
        field = 0;
    }

    private record BlastKey(ResourceKey<Level> dimension, BlockPos pos) {
    }

    private static final Map<BlastKey, Long> RECENT = new HashMap<>();

    private boolean tooCloseToRecentBlast() {
        long now = level.getGameTime();
        RECENT.entrySet().removeIf(entry -> entry.getValue() < now);
        for (Map.Entry<BlastKey, Long> entry : RECENT.entrySet()) {
            if (!entry.getKey().dimension().equals(level.dimension())) continue;
            if (entry.getKey().pos().distSqr(worldPosition) < 90_000L) return true;
        }
        return false;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) return fluidCapability.cast();
        if (capability == ForgeCapabilities.ITEM_HANDLER) return itemCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidCapability.invalidate();
        itemCapability.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("dfcHeat", heat);
        tag.putInt("dfcField", field);
        tag.putInt("dfcColor", color);
        deuterium.writeTo(tag, "dfcDeuterium");
        tritium.writeTo(tag, "dfcTritium");
        tag.put("dfcItems", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        heat = tag.getInt("dfcHeat");
        field = tag.getInt("dfcField");
        color = tag.getInt("dfcColor");
        deuterium.readFrom(tag, "dfcDeuterium");
        tritium.readFrom(tag, "dfcTritium");
        if (tag.contains("dfcItems")) inventory.deserializeNBT(tag.getCompound("dfcItems"));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.dfc_core");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DfcCoreMenu(id, inventory, this);
    }
}
