package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Automatic saw, ported from {@code TileEntityMachineAutosaw}.
 *
 * <ul>
 *   <li>consumes 1 mB of an accepted fuel every 20 ticks (wood oil, ethanol, fish oil, heavy oil,
 *       coal creosote); no fluid = off;</li>
 *   <li>while on: the arm sweeps 1 deg/tick looking for wood/leaves/plants within 2..9 blocks,
 *       extends (2 deg/tick, pitch up to 80) to cut the sector, retracts (2 deg/tick);</li>
 *   <li>trees are felled as one connected trunk (18-connectivity BFS) and saplings replanted at
 *       trunk bases inside the working area;</li>
 *   <li>entities at the arm tip take 100 damage (old {@code ModDamageSource.turbofan});</li>
 *   <li>sneak + empty hand toggles the machine (old screwdriver toggle).</li>
 * </ul>
 */
public final class AutosawBehavior implements MachineBehavior, MachineRenderStateSource {

    public static final String MACHINE = "machine_autosaw";

    private static final int MIN_DIST = 2;
    private static final int MAX_DIST = 9;
    private static final int FELL_HORIZONTAL_RANGE = 10;
    private static final int FELL_BFS_RADIUS = MAX_DIST + FELL_HORIZONTAL_RANGE;
    private static final int FELL_VERTICAL_RANGE = 32;
    private static final int FELL_MAX_BASE_DEPTH = FELL_VERTICAL_RANGE / 2;

    private static final int[][] EIGHTEEN_DIRS = {
        {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1},
        {1, 1, 0}, {1, -1, 0}, {-1, 1, 0}, {-1, -1, 0},
        {1, 0, 1}, {1, 0, -1}, {-1, 0, 1}, {-1, 0, -1},
        {0, 1, 1}, {0, 1, -1}, {0, -1, 1}, {0, -1, -1}
    };

    /** Old {@code acceptedFuels}; resolved lazily so registries are available. */
    private static final String[] FUEL_IDS = {
        "woodoil", "ethanol", "fishoil", "heavyoil", "coalcreosote"
    };

    private final HbmFluidTank tank = new HbmFluidTank(null, 100, 0, HbmFluidTank.Mode.INPUT);

    private boolean on;
    private boolean suspended;
    private int forceSkip;
    private int state; // 0 searching, 1 extending, 2 retracting
    private int yaw;
    private int pitch;
    private int tickCounter;
    private boolean dirty;

    // ---------------- fuel ----------------

    @Nullable
    private static Fluid fuel(int index) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", FUEL_IDS[index]));
    }

    private static List<Fluid> fuels() {
        java.util.ArrayList<Fluid> list = new java.util.ArrayList<>(FUEL_IDS.length);
        for (int i = 0; i < FUEL_IDS.length; i++) {
            Fluid fluid = fuel(i);
            if (fluid != null) list.add(fluid);
        }
        return list;
    }

    private static boolean isAccepted(@Nullable Fluid fluid) {
        if (fluid == null) return false;
        for (int i = 0; i < FUEL_IDS.length; i++) {
            if (fluid == fuel(i)) return true;
        }
        return false;
    }

    @Override
    public List<Fluid> fluidTypes() {
        return fuels();
    }

    @Override
    public IFluidHandler fluidHandler() {
        return tank;
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return tank;
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
        MachineHost be, BlockPos offset, @Nullable Direction side) {
        return com.fireflytech.core.api.fluid.FluidPortRole.INPUT;
    }

    @Override
    public boolean onFluidIdentifier(MachineHost be, ItemStack identifier, Player player) {
        if (!(identifier.getItem() instanceof FluidIdentifierItem item)) return false;
        Fluid selected = item.selectedFluid(identifier);
        if (selected == null) return false;
        if (!isAccepted(selected)) {
            player.displayClientMessage(
                net.minecraft.network.chat.Component.translatable("message.hbm1201machine.autosaw.bad_fuel"), true);
            return true;
        }
        tank.setAmount(0);
        tank.setFluid(selected);
        dirty = true;
        player.displayClientMessage(
            net.minecraft.network.chat.Component.translatable("message.hbm1201machine.identifier.set",
                new FluidStack(selected, 1).getDisplayName()), true);
        return true;
    }

    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return false;
        ItemStack held = player.getItemInHand(hand);
        // Old screwdriver toggle; sneak + empty hand stays as the item-free path.
        if (!held.isEmpty() || !player.isShiftKeyDown()) return false;
        return toggleSuspended(be, player, level);
    }

    /** Stage-1 tool entry point: the old screwdriver toggle. */
    @Override
    public boolean onToolUse(MachineHost be, Player player, InteractionHand hand,
                             com.fireflytech.core.api.machine.MachineToolType tool, Direction side) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return false;
        if (tool != com.fireflytech.core.api.machine.MachineToolType.SCREWDRIVER) return false;
        return toggleSuspended(be, player, level);
    }

    private boolean toggleSuspended(MachineHost be, Player player, Level level) {
        suspended = !suspended;
        if (suspended) on = false;
        dirty = true;
        be.setChanged();
        level.playSound(null, be.getBlockPos(), SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5F,
            suspended ? 0.8F : 1.2F);
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
            suspended ? "message.hbm1201machine.autosaw.suspended"
                : "message.hbm1201machine.autosaw.resumed"), true);
        return true;
    }

    // ---------------- tick ----------------

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        if (++tickCounter % 20 == 0) {
            if (!suspended && tank.getAmount() > 0 && isAccepted(tank.getFluid())) {
                tank.drainInternal(1, IFluidHandler.FluidAction.EXECUTE);
                on = true;
            } else {
                on = false;
            }
        }
        if (suspended) on = false;
        if (!on) {
            if (dirty) {
                be.setChanged();
                dirty = false;
            }
            return;
        }

        BlockPos pos = be.getBlockPos();
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;

        // Arm tip, exactly the old renderer/entity-damage chain.
        Vec3 pivot = new Vec3(x, y + 1.75, z);
        Vec3 upperArm = new Vec3(0, 0, -4).xRot((float) Math.toRadians(80 - pitch))
            .yRot((float) -Math.toRadians(yaw));
        Vec3 lowerArm = new Vec3(0, 0, -4).xRot((float) -Math.toRadians(80 - pitch))
            .yRot((float) -Math.toRadians(yaw));
        Vec3 armTip = new Vec3(0, 0, -2).yRot((float) -Math.toRadians(yaw));

        double cX = pivot.x + upperArm.x + lowerArm.x + armTip.x;
        double cY = pivot.y;
        double cZ = pivot.z + upperArm.z + lowerArm.z + armTip.z;

        AABB damageBox = new AABB(cX - 1, cY - 0.25, cZ - 1, cX + 1, cY + 0.25, cZ + 1);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, damageBox)) {
            if (!entity.isAlive()) continue;
            if (entity.hurt(level.damageSources().generic(), 100.0F)) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.PLAYERS, 2.0F,
                    0.95F + level.random.nextFloat() * 0.2F);
            }
        }

        if (state == 0) {
            yaw = (yaw + 1) % 360;
            if (forceSkip > 0) {
                forceSkip--;
            } else if (findSectorTarget(level, pos, x, y, z)) {
                state = 1;
            }
        }

        int hitY = (int) Math.floor(cY);
        int hitX0 = (int) Math.floor(cX - 0.5);
        int hitZ0 = (int) Math.floor(cZ - 0.5);
        int hitX1 = (int) Math.floor(cX + 0.5);
        int hitZ1 = (int) Math.floor(cZ + 0.5);

        tryInteract(level, pos, hitX0, hitY, hitZ0);
        tryInteract(level, pos, hitX1, hitY, hitZ0);
        tryInteract(level, pos, hitX0, hitY, hitZ1);
        tryInteract(level, pos, hitX1, hitY, hitZ1);

        if (state == 1) {
            pitch += 2;
            if (pitch >= 80) {
                pitch = 80;
                state = 2;
            }
        }
        if (state == 2) {
            pitch -= 2;
            if (pitch <= 0) {
                pitch = 0;
                state = 0;
            }
        }

        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /** Scans the current 5-degree sector for a cuttable block inside the working ring. */
    private boolean findSectorTarget(Level level, BlockPos origin, double x, double y, double z) {
        double yawRad = Math.toRadians((yaw + 270) % 360);
        for (int dx = -MAX_DIST; dx <= MAX_DIST; dx++) {
            for (int dz = -MAX_DIST; dz <= MAX_DIST; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq <= MIN_DIST * MIN_DIST || distSq > MAX_DIST * MAX_DIST) continue;

                double angle = Math.atan2(dz, dx);
                double rel = Math.abs(angle - yawRad);
                rel = Math.abs((rel + Math.PI) % (2 * Math.PI) - Math.PI);
                if (rel > Math.toRadians(5)) continue;

                BlockPos target = origin.offset(dx, 1, dz);
                BlockState state0 = level.getBlockState(target);
                if (!isCuttable(state0)) continue;
                return true;
            }
        }
        return false;
    }

    private static boolean isCuttable(BlockState state) {
        if (state.isAir()) return false;
        if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) return true;
        if (state.is(BlockTags.SAPLINGS) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS)) {
            return true;
        }
        // Old HBM cut anything with Material.PLANT (grass, flowers, crops, modded plants).
        return state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    private static boolean isWood(BlockState state) {
        return state.is(BlockTags.LOGS);
    }

    /** Leaves and small plants are deleted; wood triggers a tree felling. */
    private void tryInteract(Level level, BlockPos origin, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        BlockState blockState = level.getBlockState(pos);
        if (blockState.isAir()) return;

        if (isWood(blockState)) {
            fellTree(level, origin, pos);
            if (this.state == 1) this.state = 2;
        } else if (isCuttable(blockState)) {
            cutCrop(level, pos);
        }

        // Hitting a wall ends the extension and skips a few sweep steps.
        if (this.state == 1 && level.getBlockState(pos).isRedstoneConductor(level, pos)) {
            this.state = 2;
            forceSkip = 5;
        }
    }

    private static void cutCrop(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        level.levelEvent(2001, pos, Block.getId(state));
        level.destroyBlock(pos, true);
    }

    /**
     * Ported {@code fellTree}: collect trunk bases in the working ring, BFS 18-connectivity from
     * all trunks, then cut the blocks owned by the hit trunk and replant vanilla saplings.
     */
    private void fellTree(Level level, BlockPos origin, BlockPos hit) {
        int sawY = hit.getY();
        BlockPos hitCol = new BlockPos(hit.getX(), -1, hit.getZ());

        Map<BlockPos, BlockPos> trunks = new HashMap<>();
        for (int dx = -MAX_DIST; dx <= MAX_DIST; dx++) {
            for (int dz = -MAX_DIST; dz <= MAX_DIST; dz++) {
                if (dx * dx + dz * dz > MAX_DIST * MAX_DIST) continue;
                BlockPos column = new BlockPos(origin.getX() + dx, sawY, origin.getZ() + dz);
                if (!isWood(level.getBlockState(column))) continue;

                int baseY = sawY;
                while (sawY - baseY < FELL_MAX_BASE_DEPTH
                    && isWood(level.getBlockState(column.atY(baseY - 1)))) {
                    baseY--;
                }
                if (!canSupportSapling(level, column.atY(baseY - 1))) continue;
                trunks.put(new BlockPos(column.getX(), -1, column.getZ()), column.atY(baseY));
            }
        }
        if (!trunks.containsKey(hitCol)) {
            int baseY = hit.getY();
            while (sawY - baseY < FELL_MAX_BASE_DEPTH
                && isWood(level.getBlockState(hit.atY(baseY - 1)))) {
                baseY--;
            }
            trunks.put(hitCol, hit.atY(baseY));
        }

        Map<BlockPos, BlockPos> owner = new HashMap<>();
        ArrayDeque<BlockPos[]> queue = new ArrayDeque<>();
        for (Map.Entry<BlockPos, BlockPos> trunk : trunks.entrySet()) {
            queue.addFirst(new BlockPos[]{trunk.getValue(), trunk.getKey()});
        }

        int minY = Math.max(level.getMinBuildHeight(), sawY - FELL_MAX_BASE_DEPTH);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, sawY + FELL_VERTICAL_RANGE);

        while (!queue.isEmpty()) {
            BlockPos[] pair = queue.pollFirst();
            BlockPos current = pair[0];
            BlockPos column = pair[1];
            if (owner.containsKey(current)) continue;
            owner.put(current, column);

            for (int[] dir : EIGHTEEN_DIRS) {
                BlockPos neighbor = current.offset(dir[0], dir[1], dir[2]);
                int ndx = neighbor.getX() - origin.getX();
                int ndz = neighbor.getZ() - origin.getZ();
                if (ndx * ndx + ndz * ndz > FELL_BFS_RADIUS * FELL_BFS_RADIUS) continue;
                if (neighbor.getY() < minY || neighbor.getY() > maxY) continue;
                if (owner.containsKey(neighbor)) continue;

                BlockState state = level.getBlockState(neighbor);
                if (!isWood(state) && !state.is(BlockTags.LEAVES)) continue;

                boolean horizontal = dir[0] != 0 || dir[2] != 0;
                BlockPos[] entry = new BlockPos[]{neighbor, column};
                if (horizontal) queue.addLast(entry);
                else queue.addFirst(entry);
            }
        }

        for (Map.Entry<BlockPos, BlockPos> entry : owner.entrySet()) {
            if (!entry.getValue().equals(hitCol)) continue;
            BlockPos pos = entry.getKey();
            BlockState state = level.getBlockState(pos);
            boolean replant = isWood(state) && isWithinWorkingArea(origin, pos)
                && canSupportSapling(level, pos.below());
            level.destroyBlock(pos, true);
            if (replant) {
                level.setBlockAndUpdate(pos, saplingFor(state));
            }
        }
    }

    private static boolean isWithinWorkingArea(BlockPos origin, BlockPos pos) {
        int dx = pos.getX() - origin.getX();
        int dz = pos.getZ() - origin.getZ();
        int distSq = dx * dx + dz * dz;
        return distSq > MIN_DIST * MIN_DIST && distSq <= MAX_DIST * MAX_DIST;
    }

    private static boolean canSupportSapling(Level level, BlockPos pos) {
        BlockState support = level.getBlockState(pos);
        return support.is(BlockTags.DIRT) || support.is(Blocks.GRASS_BLOCK) || support.is(Blocks.PODZOL)
            || support.is(Blocks.MYCELIUM) || support.is(Blocks.FARMLAND);
    }

    /** Vanilla log -> sapling; modded logs fall back to oak so trees keep regrowing. */
    private static BlockState saplingFor(BlockState log) {
        Block block = log.getBlock();
        if (block == Blocks.BIRCH_LOG) return Blocks.BIRCH_SAPLING.defaultBlockState();
        if (block == Blocks.SPRUCE_LOG) return Blocks.SPRUCE_SAPLING.defaultBlockState();
        if (block == Blocks.JUNGLE_LOG) return Blocks.JUNGLE_SAPLING.defaultBlockState();
        if (block == Blocks.ACACIA_LOG) return Blocks.ACACIA_SAPLING.defaultBlockState();
        if (block == Blocks.DARK_OAK_LOG) return Blocks.DARK_OAK_SAPLING.defaultBlockState();
        return Blocks.OAK_SAPLING.defaultBlockState();
    }

    // ---------------- render state ----------------

    @Override
    public boolean renderWorking() {
        return on;
    }

    @Override
    public int renderProgress() {
        return state;
    }

    @Override
    public int renderDuration() {
        return 2;
    }

    @Override
    public int renderSpeed() {
        return pitch;
    }

    @Override
    public int[] renderAux() {
        return new int[]{yaw, pitch, on ? 1 : 0, suspended ? 1 : 0};
    }

    // ---------------- persistence ----------------

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tank.writeTo(tag, "tank");
        tag.putBoolean("on", on);
        tag.putBoolean("suspended", suspended);
        tag.putInt("skip", forceSkip);
        tag.putInt("yaw", yaw);
        tag.putInt("pitch", pitch);
        tag.putInt("state", state);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        tank.readFrom(tag, "tank");
        on = tag.getBoolean("on");
        suspended = tag.getBoolean("suspended");
        forceSkip = tag.getInt("skip");
        yaw = Math.floorMod(tag.getInt("yaw"), 360);
        pitch = Math.max(0, Math.min(80, tag.getInt("pitch")));
        state = Math.max(0, Math.min(2, tag.getInt("state")));
    }
}
