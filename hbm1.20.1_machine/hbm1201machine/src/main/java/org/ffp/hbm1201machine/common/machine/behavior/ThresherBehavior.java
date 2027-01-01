package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.MelonBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PumpkinBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Thresher, ported from {@code TileEntityMachineThresher}.
 *
 * <ul>
 *   <li>one 100 mB fuel tank; accepted fuels are the old autosaw list
 *       (wood oil / ethanol / fish oil / heavy oil / coal creosote);</li>
 *   <li>1 mB per second while running; no FE;</li>
 *   <li>the arm sweeps a 7-wide line in front of the block, between roughly 4 and 11 blocks
 *       away, harvesting mature crops (and replanting them), tall plants, sugar cane, cactus,
 *       melons and pumpkins;</li>
 *   <li>living entities at the arm tip take 100 damage, like the old turbofan hitbox.</li>
 * </ul>
 *
 * <p>The old dummyable is folded into one block; the whole 12-block OBJ is rendered from the
 * master, and the arm rotation animation (angle/wheel) is not rendered yet.
 */
public final class ThresherBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_thresher";

    public static final int TANK_CAPACITY = 100;
    private static final String[] FUEL_IDS = {
        "woodoil", "ethanol", "fishoil", "heavyoil", "coalcreosote"
    };

    private static final float MAX_ANGLE = 82.5F;
    private static final float ANGLE_STEP = MAX_ANGLE / 60F;
    private static final int MIN_DELAY = 200;
    private static final int DELAY_SPREAD = 100;

    private final HbmFluidTank tank =
        new HbmFluidTank(null, TANK_CAPACITY, 0, HbmFluidTank.Mode.INPUT);
    private final Tanks tanks = new Tanks();

    private boolean on;
    private boolean suspended;
    private int delay;
    private int state; // 0 waiting, 1 extending, 2 retracting
    private float angle;
    private boolean dirty;

    public HbmFluidTank tank() { return tank; }
    public boolean isOn() { return on; }
    public float angle() { return angle; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        if (!suspended && level.getGameTime() % 20 == 0) {
            if (tank.getAmount() > 0 && isAccepted(tank.getFluid())) {
                tank.setAmount(tank.getAmount() - 1);
                on = true;
            } else {
                on = false;
            }
            dirty = true;
        }

        if (!on || suspended) return;

        if (state == 0) {
            delay--;
            if (delay <= 0) state = 1;
        }
        if (state == 1) {
            angle += ANGLE_STEP;
            if (angle >= MAX_ANGLE) {
                angle = MAX_ANGLE;
                state = 2;
            }
        } else if (state == 2) {
            angle -= ANGLE_STEP;
            if (angle <= 0F) {
                angle = 0F;
                state = 0;
                delay = MIN_DELAY + level.random.nextInt(DELAY_SPREAD);
            }
        }

        if (angle != 0F) cutSweep(level, be);
    }

    private void cutSweep(Level level, MachineHost be) {
        BlockPos origin = be.getBlockPos();
        BlockState originState = level.getBlockState(origin);
        if (!originState.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return;
        Direction facing = originState.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Direction dir = facing.getOpposite();
        Direction rot = dir.getClockWise();

        double rad = Math.toRadians(MAX_ANGLE - angle);
        double endX = origin.getX() + 0.5D - dir.getStepX() + (-dir.getStepX()) * (8.0D * Math.cos(rad) + 2.0D);
        double endZ = origin.getZ() + 0.5D - dir.getStepZ() + (-dir.getStepZ()) * (8.0D * Math.cos(rad) + 2.0D);
        int y = origin.getY();

        for (int i = -3; i <= 3; i++) {
            int hitX = (int) Math.floor(endX + rot.getStepX() * i);
            int hitZ = (int) Math.floor(endZ + rot.getStepZ() * i);
            cutAt(level, new BlockPos(hitX, y, hitZ));
        }

        double widthX = Math.abs(rot.getStepX() * 4.5D) + Math.abs(dir.getStepX() * 0.5D);
        double widthZ = Math.abs(rot.getStepZ() * 4.5D) + Math.abs(dir.getStepZ() * 0.5D);
        AABB box = new AABB(endX - 0.5D, y + 0.5D - 0.5D, endZ - 0.5D,
            endX + 0.5D, y + 1.5D, endZ + 0.5D).inflate(widthX, 0.5D, widthZ);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
            entity.hurt(level.damageSources().generic(), 100.0F);
        }
    }

    private void cutAt(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        Block block = state.getBlock();

        if (block instanceof DoublePlantBlock || block instanceof TallGrassBlock) {
            BlockPos lower = state.hasProperty(DoublePlantBlock.HALF)
                && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER
                ? pos.below() : pos;
            harvest(level, lower, false);
            BlockPos upper = lower.above();
            if (level.getBlockState(upper).is(block)) {
                harvest(level, upper, false);
            }
            return;
        }

        if (block instanceof SugarCaneBlock || block instanceof CactusBlock) {
            int top = 0;
            while (top < 2 && level.getBlockState(pos.above(top + 1)).is(block)) top++;
            for (int i = top; i >= 0; i--) harvest(level, pos.above(i), false);
            return;
        }

        if (block instanceof MelonBlock || block instanceof PumpkinBlock) {
            harvest(level, pos, false);
            return;
        }

        if (block instanceof CropBlock crop) {
            int age = state.getValue(CropBlock.AGE);
            if (age < crop.getMaxAge()) return;
            harvest(level, pos, true);
            return;
        }

        if (block instanceof NetherWartBlock) {
            if (state.getValue(NetherWartBlock.AGE) < 3) return;
            harvest(level, pos, true);
        }
    }

    /** Breaks the block, drops its loot, and optionally replants crops at age 0. */
    private void harvest(Level level, BlockPos pos, boolean replant) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        List<ItemStack> drops = Block.getDrops(state, (ServerLevel) level, pos,
            level.getBlockEntity(pos));
        Block block = state.getBlock();
        level.removeBlock(pos, false);
        for (ItemStack drop : drops) Block.popResource(level, pos, drop);

        if (!replant) return;
        BlockState young = null;
        if (block instanceof CropBlock crop) {
            young = crop.getStateForAge(0);
        } else if (block instanceof NetherWartBlock) {
            young = Blocks.NETHER_WART.defaultBlockState();
        }
        if (young != null && young.canSurvive(level, pos)) {
            level.setBlock(pos, young, 3);
        }
    }

    @Nullable
    private static Fluid fuel(int index) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", FUEL_IDS[index]));
    }

    private static boolean isAccepted(@Nullable Fluid fluid) {
        if (fluid == null) return false;
        for (int i = 0; i < FUEL_IDS.length; i++) {
            if (fluid == fuel(i)) return true;
        }
        return false;
    }

    @Override
    public IFluidHandler fluidHandler() { return tanks; }

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.INPUT;
    }

    @Override
    public List<Fluid> fluidTypes() {
        List<Fluid> types = new java.util.ArrayList<>(FUEL_IDS.length);
        for (int i = 0; i < FUEL_IDS.length; i++) {
            Fluid fluid = fuel(i);
            if (fluid != null) types.add(fluid);
        }
        return types;
    }

    @Override
    public boolean hasMenu() { return false; }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Fuel: §f" + tank.getAmount() + " / " + TANK_CAPACITY + " mB",
            "§7State: " + (on ? "§aThreshing" : "§8Idle")
                + (suspended ? " §c(suspended)" : ""));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(on ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tank.writeTo(tag, "tank");
        tag.putBoolean("on", on);
        tag.putBoolean("suspended", suspended);
        tag.putInt("delay", delay);
        tag.putInt("state", state);
        tag.putFloat("angle", angle);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        tank.readFrom(tag, "tank");
        on = tag.getBoolean("on");
        suspended = tag.getBoolean("suspended");
        delay = tag.getInt("delay");
        state = tag.getInt("state");
        angle = tag.getFloat("angle");
    }

    /** One fuel tank, fill-only; only the old autosaw fuel list is accepted. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 1; }
        @Override public @NotNull FluidStack getFluidInTank(int tankIndex) {
            return tank.getFluidStack();
        }
        @Override public int getTankCapacity(int tankIndex) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int tankIndex, @NotNull FluidStack stack) {
            return isAccepted(stack.getFluid());
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (!isAccepted(resource.getFluid())) return 0;
            return tank.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public String name() { return "thresher"; }
    }
}
