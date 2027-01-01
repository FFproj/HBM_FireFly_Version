package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkFlux;
import com.fireflytech.core.api.rbmk.RbmkFuelDefinition;
import com.fireflytech.core.api.rbmk.RbmkFuelRod;
import com.fireflytech.core.api.rbmk.RbmkFuels;
import com.fireflytech.core.api.rbmk.RbmkColumnRenderState;
import com.fireflytech.core.api.rbmk.RbmkRules;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.MenuProvider;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod;
import org.ffp.hbm1201machine.common.menu.RbmkFuelMenu;
import org.ffp.hbm1201machine.common.ror.IRORInfo;
import org.ffp.hbm1201machine.common.ror.IRORValueProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Fuel channel block entity: one rod slot plus the old rod burn state on the item stack. */
public class RbmkFuelRodBlockEntity extends RbmkColumnBlockEntity
    implements RbmkFuelRod, MenuProvider, IRORValueProvider {

    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getItem() instanceof ItemRbmkFuelRod;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            syncNow();
        }
    };

    public RbmkFuelRodBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public ItemStack rodStack() {
        return inventory.getStackInSlot(0);
    }

    /**
     * Old {@code TileEntityRBMKRod#coldEnoughForManual}: a rod above 200°C hull temperature
     * cannot be pulled out by hand. Autoloaders use the looser 1,000°C limit.
     */
    public boolean canManuallyExtract() {
        return !hasFuel() || hullHeat() <= 200.0D;
    }

    public void dropContents() {
        if (level == null) return;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.extractItem(slot, inventory.getSlotLimit(slot), false);
            if (!stack.isEmpty()) {
                net.minecraft.world.level.block.Block.popResource(level, worldPosition, stack);
            }
        }
    }

    // --- RbmkFuelRod ---------------------------------------------------------------------------

    @Override
    public @Nullable RbmkFuelDefinition fuel() {
        return RbmkFuels.fromStack(rodStack());
    }

    @Override
    public boolean hasFuel() {
        return fuel() != null;
    }

    @Override
    public double remainingYield() {
        return fuel() == null ? 0.0D : ItemRbmkFuelRod.getYield(rodStack());
    }

    @Override
    public double enrichment() {
        return fuel() == null ? 0.0D : ItemRbmkFuelRod.getEnrichment(rodStack());
    }

    @Override
    public double poison() {
        return fuel() == null ? 0.0D : ItemRbmkFuelRod.getPoison(rodStack());
    }

    @Override
    public double coreHeat() {
        return fuel() == null ? 20.0D : ItemRbmkFuelRod.getCoreHeat(rodStack());
    }

    @Override
    public double hullHeat() {
        return fuel() == null ? 20.0D : ItemRbmkFuelRod.getHullHeat(rodStack());
    }

    @Override
    public double burn(double inFlux) {
        if (fuel() == null || level == null) return 0.0D;
        return ItemRbmkFuelRod.burn(rodStack(), inFlux, RbmkRules.get(level));
    }

    @Override
    public void updateHeat(double diffusionMod) {
        if (fuel() != null) ItemRbmkFuelRod.updateHeat(rodStack(), diffusionMod);
    }

    @Override
    public double provideHeat(double columnHeat) {
        return fuel() == null ? 0.0D
            : ItemRbmkFuelRod.provideHeat(rodStack(), columnHeat, RbmkRules.get(level));
    }

    @Override
    public int rodColor() {
        RbmkFuelDefinition definition = fuel();
        return definition == null ? 0xFFFFFF : definition.color();
    }

    @Override
    public boolean selfModerated() {
        return getBlockState().getBlock() instanceof RbmkRodBlock rod && rod.moderated();
    }

    @Override
    public boolean reaSim() {
        return getBlockState().getBlock() instanceof RbmkRodBlock rod && rod.reaSim();
    }

    @Override
    public double moderatorEfficiency() {
        return selfModerated() ? 1.0D : super.moderatorEfficiency();
    }

    @Override
    public RbmkColumnRenderState rbmkRenderState() {
        return new RbmkColumnRenderState(rodColor(), 0.0D, heat, hasLid(),
            fluxQuantity > 5.0D && hasFuel(), 0.0D);
    }

    // --- persistence ---------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("rbmkItems", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("rbmkItems")) inventory.deserializeNBT(tag.getCompound("rbmkItems"));
    }

    // --- menu ----------------------------------------------------------------------------------

    // --- ROR values (old TileEntityRBMKRod) ----------------------------------------------------

    @Override
    public String[] getFunctionInfo() {
        return new String[] {
            IRORInfo.PREFIX_VALUE + "columnheat",
            IRORInfo.PREFIX_VALUE + "rodheat",
            IRORInfo.PREFIX_VALUE + "depletion",
            IRORInfo.PREFIX_VALUE + "xenon",
            IRORInfo.PREFIX_VALUE + "fastflux",
            IRORInfo.PREFIX_VALUE + "slowflux",
            IRORInfo.PREFIX_VALUE + "flux"
        };
    }

    @Override
    public @Nullable String provideRORValue(String name) {
        if ((IRORInfo.PREFIX_VALUE + "columnheat").equals(name)) {
            return Integer.toString((int) heat);
        }
        if (hasFuel()) {
            if ((IRORInfo.PREFIX_VALUE + "rodheat").equals(name)) {
                return Integer.toString((int) hullHeat());
            }
            if ((IRORInfo.PREFIX_VALUE + "depletion").equals(name)) {
                return Integer.toString((int) (100.0D - enrichment() * 100.0D));
            }
            if ((IRORInfo.PREFIX_VALUE + "xenon").equals(name)) {
                return Integer.toString((int) poison());
            }
        }
        RbmkFlux flux = receivedFlux();
        double quantity = flux.quantity();
        double fast = quantity * flux.fastRatio();
        double slow = quantity * (1.0D - flux.fastRatio());
        if ((IRORInfo.PREFIX_VALUE + "fastflux").equals(name)) {
            return Integer.toString((int) fast);
        }
        if ((IRORInfo.PREFIX_VALUE + "slowflux").equals(name)) {
            return Integer.toString((int) slow);
        }
        if ((IRORInfo.PREFIX_VALUE + "flux").equals(name)) {
            return Integer.toString((int) fast + (int) slow);
        }
        return null;
    }

    @Override
    public Component getDisplayName() {
        if (reaSim()) {
            return Component.translatable(selfModerated()
                ? "container.hbm1201machine.rbmk_rod_reasim_mod"
                : "container.hbm1201machine.rbmk_rod_reasim");
        }
        return Component.translatable(selfModerated()
            ? "container.hbm1201machine.rbmk_rod_mod"
            : "container.hbm1201machine.rbmk_rod");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkFuelMenu(id, inventory, this);
    }
}
