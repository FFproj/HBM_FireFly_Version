package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.energy.SimpleEnergyStorage;
import com.fireflytech.core.api.rbmk.RbmkColumnRenderState;
import com.fireflytech.core.api.rbmk.RbmkControlRod;
import com.fireflytech.core.api.rbmk.RbmkRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.ffp.hbm1201machine.common.menu.RbmkControlMenu;
import org.ffp.hbm1201machine.common.ror.IRORInfo;
import org.ffp.hbm1201machine.common.ror.IRORInteractive;
import org.ffp.hbm1201machine.common.ror.IRORValueProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Manual control rod. {@code insertion} is 1 when fully inserted (maximum absorption), the
 * inverse of the old 1.7.10 {@code level} (extraction). The core moves the rod towards
 * {@code target} at {@code speed * controlSpeed}.
 */
public class RbmkControlRodBlockEntity extends RbmkColumnBlockEntity
    implements RbmkControlRod, MenuProvider, IRORValueProvider, IRORInteractive {

    public static final double DEFAULT_SPEED = 0.00277D;
    /** Old ReaSim control rod: 50,000 HE buffer, 5,000 HE per movement tick. */
    public static final int POWER_CAPACITY = 50_000;
    public static final int POWER_PER_MOVE = 5_000;

    // Old control rods defaulted to level 0 = fully inserted (safe on placement).
    private double insertion = 1.0D;
    private double target = 1.0D;
    /** Extraction at the moment the target changed; old {@code startingLevel}. */
    private double startingInsertion = 1.0D;
    /** Old console colour group: 0..4 (red/yellow/green/blue/purple) or -1 for none. */
    private int color = -1;
    private final SimpleEnergyStorage energy =
        new SimpleEnergyStorage(POWER_CAPACITY, POWER_CAPACITY, 0);
    private final LazyOptional<IEnergyStorage> energyCapability =
        LazyOptional.of(() -> energy);

    public RbmkControlRodBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public double insertion() {
        return insertion;
    }

    private int moveSoundTicks;

    @Override
    public void setInsertion(double value) {
        double next = clamp01(value);
        if (requiresPower() && next != insertion) {
            energy.consumeEnergyInternal(POWER_PER_MOVE);
        }
        if (getLevel() instanceof net.minecraft.server.level.ServerLevel server
            && Math.abs(next - insertion) > 1.0E-6D && moveSoundTicks++ % 20 == 0) {
            server.playSound(null, worldPosition,
                org.ffp.hbm1201machine.common.init.ModSounds.RBMK_AZ5_COVER.get(),
                net.minecraft.sounds.SoundSource.BLOCKS, 0.25F, 1.4F);
        }
        insertion = next;
        markRenderDirty();
    }

    @Override
    public double target() {
        return target;
    }

    @Override
    public void setTarget(double value) {
        double next = clamp01(value);
        if (next != target) {
            // Old setTarget(): remember where the rod started so the surge amplitude is the
            // total insertion distance requested by this move.
            startingInsertion = insertion;
            target = next;
            markRenderDirty();
        }
    }

    @Override
    public double speed() {
        return DEFAULT_SPEED;
    }

    @Override
    public double absorption() {
        return 1.0D;
    }

    @Override
    public double surge() {
        double amplitude = target - startingInsertion;
        if (amplitude <= 0.0D) return 0.0D;
        double wave = Math.sin(Math.pow(clamp01(insertion), 15.0D) * Math.PI);
        double modifier = level == null ? 1.0D : RbmkRules.get(level).controlSurgeMod();
        return wave * amplitude * modifier;
    }

    /** Colour group shown by the console, -1 when the rod is not assigned to one. */
    public int color() {
        return color;
    }

    /** Assigns an old console colour group; values outside 0..4 clear the colour. */
    public void setColor(int value) {
        int next = value >= 0 && value <= 4 ? value : -1;
        if (next == color) return;
        color = next;
        setChanged();
        syncNow();
    }

    @Override
    public boolean selfModerated() {
        return getBlockState().getBlock() instanceof RbmkControlBlock control
            && control.moderated();
    }

    @Override
    public boolean reaSim() {
        Block block = getBlockState().getBlock();
        if (block instanceof RbmkControlBlock control) return control.reaSim();
        if (block instanceof RbmkAutoControlBlock auto) return auto.reaSim();
        return false;
    }

    /** Old ReaSim control rods are the only RBMK controls that consume energy. */
    public boolean requiresPower() {
        return reaSim();
    }

    @Override
    public boolean hasPower() {
        return !requiresPower() || energy.getEnergyStored() >= POWER_PER_MOVE;
    }

    public long energyStored() {
        return energy.getEnergyStored();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                      @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY && side == Direction.DOWN
            && requiresPower()) {
            return energyCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
    }

    @Override
    public double moderatorEfficiency() {
        return selfModerated() ? 1.0D : super.moderatorEfficiency();
    }

    @Override
    public RbmkColumnRenderState rbmkRenderState() {
        return new RbmkColumnRenderState(0xFFFFFF, insertion, heat, hasLid(), insertion > 0.0D,
            0.0D);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("rbmkInsertion", insertion);
        tag.putDouble("rbmkTarget", target);
        tag.putInt("rbmkColor", color);
        tag.putLong("rbmkPower", energy.getEnergyStored());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        insertion = clamp01(tag.getDouble("rbmkInsertion"));
        target = clamp01(tag.getDouble("rbmkTarget"));
        int storedColor = tag.contains("rbmkColor") ? tag.getInt("rbmkColor") : -1;
        color = storedColor >= 0 && storedColor <= 4 ? storedColor : -1;
        energy.addEnergyInternal(Math.max(0L, tag.getLong("rbmkPower")));
    }

    // --- ROR values/functions (old TileEntityRBMKControlManual) --------------------------------

    @Override
    public String[] getFunctionInfo() {
        return new String[] {
            IRORInfo.PREFIX_VALUE + "extraction",
            IRORInfo.PREFIX_FUNCTION + "setrods" + IRORInteractive.NAME_SEPARATOR + "percent",
            IRORInfo.PREFIX_FUNCTION + "extendrods" + IRORInteractive.NAME_SEPARATOR
                + "percent"
        };
    }

    @Override
    public @Nullable String provideRORValue(String name) {
        if ((IRORInfo.PREFIX_VALUE + "extraction").equals(name)) {
            // The old value was the rod level (extraction); the core stores the inverse.
            return Integer.toString((int) ((1.0D - insertion) * 100.0D));
        }
        return null;
    }

    @Override
    public @Nullable String runRORFunction(String name, String[] params) {
        if ((IRORInfo.PREFIX_FUNCTION + "setrods").equals(name) && params.length > 0) {
            int percent = IRORInteractive.parseInt(params[0], 0, 100);
            setTarget(1.0D - percent / 100.0D);
            return null;
        }
        if ((IRORInfo.PREFIX_FUNCTION + "extendrods").equals(name) && params.length > 0) {
            int percent = IRORInteractive.parseInt(params[0], -100, 100);
            // Old code moved the extraction target by percent/100; the stored target is insertion.
            setTarget(target() - percent / 100.0D);
            return null;
        }
        return null;
    }

    @Override
    public Component getDisplayName() {
        if (reaSim()) {
            return Component.translatable("container.hbm1201machine.rbmk_control_reasim");
        }
        return Component.translatable(selfModerated()
            ? "container.hbm1201machine.rbmk_control_mod"
            : "container.hbm1201machine.rbmk_control");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkControlMenu(id, inventory, this);
    }

    private static double clamp01(double value) {
        if (!Double.isFinite(value)) return 0.0D;
        return Math.max(0.0D, Math.min(1.0D, value));
    }
}
