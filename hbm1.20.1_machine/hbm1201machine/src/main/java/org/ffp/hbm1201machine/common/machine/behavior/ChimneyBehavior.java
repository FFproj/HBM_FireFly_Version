package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared chimney logic, ported from {@code TileEntityChimneyBase}:
 * <ul>
 *   <li>three 1,000,000 mB smoke tanks (smoke / leaded / poison), input only;</li>
 *   <li>every received mB becomes fly ash (and soot for the industrial chimney);</li>
 *   <li>ash/soot are flushed into an ashpit directly below the master each tick;</li>
 *   <li>smoke plume particles while a chimney received smoke in the last second;</li>
 *   <li>received mB / 100 becomes pollution for the matching channel (old
 *       {@code TileEntityChimneyBase}).</li>
 * </ul>
 */
public abstract class ChimneyBehavior implements MachineBehavior, StatusLineProvider {

    public static final int TANK_CAPACITY = 1_000_000;

    public static final String BRICK = "chimney_brick";
    public static final String INDUSTRIAL = "chimney_industrial";

    protected abstract boolean capturesSoot();

    /** Particle height above the master (old RenderChimney* plume positions). */
    protected abstract int plumeHeight();

    /** Old {@code ParticleCoolingTower} variant: brick or industrial base scale. */
    protected abstract SimpleParticleType plumeParticle();

    /** Total received smoke → fly ash; industrial also produces soot. */
    private void onSmokeReceived(int amount) {
        onTicks = 20;
        ashTick += amount;
        if (capturesSoot()) sootTick += amount;
        dirty = true;
    }

    private final class ChimneyTank extends HbmFluidTank {
        private ChimneyTank(Fluid type) {
            super(type, TANK_CAPACITY, 2, Mode.INPUT);
        }

        @Override
        public int fillInternal(FluidStack resource, FluidAction action) {
            int filled = super.fillInternal(resource, action);
            // Never count a SIMULATE probe (fluid-net discovery fills with SIMULATE all the time).
            if (filled > 0 && action.execute()) {
                onSmokeReceived(filled);
                // Old TileEntityChimneyBase: received mB / 100 becomes pollution.
                if (this == smoke) smokePollution += filled;
                else if (this == leaded) leadedPollution += filled;
                else if (this == poison) poisonPollution += filled;
            }
            return filled;
        }
    }

    protected final HbmFluidTank smoke =
        new ChimneyTank(ResourceFluids.byId("smoke"));
    protected final HbmFluidTank leaded =
        new ChimneyTank(ResourceFluids.byId("smoke_leaded"));
    protected final HbmFluidTank poison =
        new ChimneyTank(ResourceFluids.byId("smoke_poison"));

    private final IFluidHandler handler =
        FluidHandlers.of(List.of(smoke, leaded, poison));

    private long ashTick;
    private long sootTick;
    private long smokePollution;
    private long leadedPollution;
    private long poisonPollution;
    private int onTicks;
    private boolean dirty;

    public HbmFluidTank smokeTank() {
        return smoke;
    }

    public HbmFluidTank leadedTank() {
        return leaded;
    }

    public HbmFluidTank poisonTank() {
        return poison;
    }

    public long ashTick() {
        return ashTick;
    }

    public long sootTick() {
        return sootTick;
    }

    public boolean isOn() {
        return onTicks > 0;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        if (ashTick > 0 || sootTick > 0) {
            BlockPos below = be.getBlockPos().below();
            if (level.getBlockEntity(below) instanceof MachineBlockEntity belowBe
                && belowBe.behavior() instanceof AshpitBehavior ashpit) {
                if (ashTick > 0) ashpit.addAsh(AshpitBehavior.AshType.FLY, (int) Math.min(Integer.MAX_VALUE, ashTick));
                if (sootTick > 0) ashpit.addAsh(AshpitBehavior.AshType.SOOT, (int) Math.min(Integer.MAX_VALUE, sootTick));
            }
            ashTick = 0;
            sootTick = 0;
            dirty = true;
        }

        if (smokePollution > 0 || leadedPollution > 0 || poisonPollution > 0) {
            BlockPos pos = be.getBlockPos();
            if (smokePollution > 0) {
                PollutionSystem.add(level, pos, PollutionType.SOOT, smokePollution / 100.0F);
            }
            if (leadedPollution > 0) {
                PollutionSystem.add(level, pos, PollutionType.HEAVYMETAL,
                    leadedPollution / 100.0F);
            }
            if (poisonPollution > 0) {
                PollutionSystem.add(level, pos, PollutionType.POISON, poisonPollution / 100.0F);
            }
            smokePollution = 0;
            leadedPollution = 0;
            poisonPollution = 0;
        }

        if (onTicks > 0) {
            onTicks--;
            if (level instanceof ServerLevel server && level.getGameTime() % 2L == 0L) {
                BlockPos pos = be.getBlockPos();
                // Old chimney spawned exactly one growing plume particle per 2 ticks.
                server.sendParticles(plumeParticle(),
                    pos.getX() + 0.5D, pos.getY() + plumeHeight(), pos.getZ() + 0.5D,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            dirty = true;
        }
    }

    // --- ports ---------------------------------------------------------------------------------

    @Override
    public @Nullable IFluidHandler fluidHandler() {
        return handler;
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return handler;
    }

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.INPUT;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return List.of(ResourceFluids.byId("smoke"), ResourceFluids.byId("smoke_leaded"),
            ResourceFluids.byId("smoke_poison"));
    }

    @Override
    public IItemHandler itemHandler() {
        return null;
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(5);
        lines.add("§7Smoke: §f" + smoke.getAmount() + " / " + TANK_CAPACITY + " mB");
        lines.add("§7Leaded: §f" + leaded.getAmount() + " / " + TANK_CAPACITY + " mB");
        lines.add("§7Poison: §f" + poison.getAmount() + " / " + TANK_CAPACITY + " mB");
        lines.add("§7State: " + (onTicks > 0 ? "§aVenting" : "§8Idle"));
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(onTicks > 0 ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        smoke.writeTo(tag, "smoke");
        leaded.writeTo(tag, "leaded");
        poison.writeTo(tag, "poison");
        tag.putLong("ashTick", ashTick);
        tag.putLong("sootTick", sootTick);
        tag.putInt("onTicks", onTicks);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        smoke.readFrom(tag, "smoke");
        leaded.readFrom(tag, "leaded");
        poison.readFrom(tag, "poison");
        ashTick = Math.max(0L, tag.getLong("ashTick"));
        sootTick = Math.max(0L, tag.getLong("sootTick"));
        onTicks = Math.max(0, tag.getInt("onTicks"));
    }
}
