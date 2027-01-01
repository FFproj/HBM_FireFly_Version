package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.entity.EntityTurretShell;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.TurretArtyMenu;
import org.ffp.hbm1201machine.common.turret.AbstractArtilleryTurretBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityTurretArty}. Reference numbers: 100,000 FE, 100 FE/tick, 1 deg/tick yaw and
 * 0.5 deg/tick pitch, 9-block barrel, pitch -30..90. Two modes:
 *
 * <ul>
 *   <li>ARTILLERY (default): 3000-block detector, 250-block grace, no line-of-sight test, 50
 *       blocks/tick high-arc shells, one shot every 300 ticks;</li>
 *   <li>CANNON: 250-block detector, 32-block grace, line of sight required, 20 blocks/tick flat
 *       shells, one shot every 40 ticks.</li>
 * </ul>
 *
 * Both modes use the old ballistic pitch solve with the barrel-tip compensation from
 * {@code alignTurret}.
 */
public class TurretArtyBlockEntity extends AbstractArtilleryTurretBlockEntity {

    public static final int MODE_ARTILLERY = 0;
    public static final int MODE_CANNON = 1;
    public static final int MODE_MANUAL = 2;
    public static final int ENERGY_CAPACITY = 100_000;
    public static final int ENERGY_RECEIVE = 1_000;
    public static final int ENERGY_PER_TICK = 100;
    public static final float MIN_PITCH = -30.0F;
    public static final float MAX_PITCH = 90.0F;
    private static final double BARREL_LENGTH = 9.0D;
    private static final double HEIGHT_OFFSET = 3.0D;
    private static final double CANNON_SPEED = 20.0D;
    private static final double ARTILLERY_SPEED = 50.0D;
    /** Old {@code EntityArtilleryShell.getGravityVelocity}. */
    private static final double GRAVITY = 9.81D * 0.05D;

    public int mode = MODE_ARTILLERY;

    @Nullable
    private ItemStack lastShell;

    public TurretArtyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_ARTY.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
    }

    @Override
    public boolean isAmmo(ItemStack stack) {
        return ModItems.isArtyAmmo(stack);
    }

    @Override
    public float damageOf(ItemStack stack) {
        return ModItems.artyDamage(stack);
    }

    @Override
    protected int energyPerTick() {
        return ENERGY_PER_TICK;
    }

    @Override
    protected double range() {
        return this.mode == MODE_CANNON ? 250.0D : 3000.0D;
    }

    @Override
    protected int detectorInterval() {
        return this.mode == MODE_CANNON ? 20 : 200;
    }

    @Override
    protected double detectorGrace() {
        return this.mode == MODE_CANNON ? 32.0D : 250.0D;
    }

    @Override
    protected boolean doLOSCheck() {
        return this.mode == MODE_CANNON;
    }

    @Override
    protected int fireDelay() {
        // Old: delay = mode == ARTILLERY ? 300 : 40, so manual fires on the cannon cadence.
        return this.mode == MODE_ARTILLERY ? 300 : 40;
    }

    @Override
    protected boolean manualMode() {
        return this.mode == MODE_MANUAL;
    }

    @Override
    protected double barrelLength() {
        return BARREL_LENGTH;
    }

    @Override
    protected float yawSpeed() {
        return 1.0F;
    }

    @Override
    protected float pitchSpeed() {
        return 0.5F;
    }

    @Override
    protected float accuracy() {
        return 1.0F;
    }

    @Override
    protected float minPitch() {
        return MIN_PITCH;
    }

    @Override
    protected float maxPitch() {
        return MAX_PITCH;
    }

    // ------------------------------------------------------------------ modes

    @Override
    public int modeCount() {
        return 3;
    }

    @Override
    public int mode() {
        return this.mode;
    }

    @Override
    public String modeKey() {
        return "tooltip.hbm1201machine.turret_arty.mode." + this.mode;
    }

    public void setMode(int mode) {
        this.mode = Mth.clamp(mode, MODE_ARTILLERY, MODE_MANUAL);
        // Old handleButtonPacket(5): drop the target and the queued coordinates.
        this.target = null;
        clearQueue();
        this.setChanged();
        sync();
    }

    @Nullable
    @Override
    protected net.minecraft.world.entity.Entity seekTarget() {
        return manualMode() ? null : super.seekTarget();
    }

    /** Old manual mode: aim at the queue head, fire once, then pop it. */
    @Override
    protected void serverTickExtra() {
        if (!manualMode()) {
            clearQueue();
            return;
        }
        this.target = null;
        Vec3 point = queuedPoint();
        if (point == null) return;
        aimTarget(point);
        if (aligned(point) && this.cooldown <= 0 && hasPower() && readyToFire()) {
            shoot(point);
            popQueuedPoint();
        }
    }

    // ------------------------------------------------------------------ aiming

    private double launchSpeed() {
        return this.mode == MODE_CANNON ? CANNON_SPEED : ARTILLERY_SPEED;
    }

    /**
     * Old {@code alignTurret}: solve the pitch for the barrel-tip origin, using the low arc for
     * the cannon and the high arc for artillery (upperLower = +1).
     */
    private float ballisticPitch(Vec3 aim) {
        Vec3 origin = turretPos().add(aimDirection().scale(barrelLength()));
        double dx = aim.x - origin.x;
        double dy = aim.y - origin.y;
        double dz = aim.z - origin.z;
        double x = Math.sqrt(dx * dx + dz * dz);
        if (x < 0.1D) return 45.0F;
        double v0 = launchSpeed();
        double v02 = v0 * v0;
        double inner = v02 * v02 - GRAVITY * (GRAVITY * x * x + 2.0D * dy * v02);
        if (inner < 0.0D) return 45.0F;
        double sign = this.mode == MODE_CANNON ? -1.0D : 1.0D;
        double pitch = Math.toDegrees(Math.atan(
            (v02 + Math.sqrt(inner) * sign) / (GRAVITY * x)));
        return (float) Mth.clamp(pitch, MIN_PITCH, MAX_PITCH);
    }

    private float yawTo(Vec3 aim) {
        Vec3 from = turretPos();
        double dx = aim.x - from.x;
        double dz = aim.z - from.z;
        return (float) (Math.toDegrees(Math.atan2(-dz, dx)) + 90.0D);
    }

    @Override
    protected void aimTarget(Vec3 aim) {
        float desiredYaw = yawTo(aim);
        float desiredPitch = ballisticPitch(aim);
        float yawDelta = Mth.wrapDegrees(desiredYaw - this.yaw);
        if (Math.abs(yawDelta) <= yawSpeed()) {
            this.yaw = desiredYaw;
        } else {
            this.yaw += Math.signum(yawDelta) * yawSpeed();
        }
        this.yaw = Mth.wrapDegrees(this.yaw);
        float pitchDelta = desiredPitch - this.pitch;
        if (Math.abs(pitchDelta) <= pitchSpeed()) {
            this.pitch = desiredPitch;
        } else {
            this.pitch += Math.signum(pitchDelta) * pitchSpeed();
        }
        this.pitch = Mth.clamp(this.pitch, MIN_PITCH, MAX_PITCH);
    }

    @Override
    protected boolean aligned(Vec3 aim) {
        return Math.abs(Mth.wrapDegrees(yawTo(aim) - this.yaw)) <= accuracy()
            && Math.abs(ballisticPitch(aim) - this.pitch) <= accuracy();
    }

    // ------------------------------------------------------------------ firing

    @Override
    protected float consumeShot() {
        int slot = firstAmmoSlot();
        if (slot < 0) return -1.0F;
        this.lastShell = this.items.getStackInSlot(slot).copy();
        this.items.extractItem(slot, 1, false);
        this.setChanged();
        return 0.0F;
    }

    @Override
    protected void onShot(Vec3 tip) {
        if (!(this.level instanceof ServerLevel server) || this.lastShell == null) return;
        EntityTurretShell shell = ModEntities.TURRET_SHELL.get().create(server);
        if (shell != null) {
            shell.setPos(tip.x, tip.y, tip.z);
            float damage = ModItems.artyDamage(this.lastShell);
            float radius = ModItems.artyRadius(this.lastShell);
            boolean breaks = ModItems.artyBreaksBlocks(this.lastShell);
            // Both old modes fired the same gravity shell; only v0 and the pitch arc differ.
            shell.setupBallistic(null, aimDirection(), damage, radius, launchSpeed(), breaks);
            if (this.mode != MODE_CANNON) {
                // Old: proj.setWhistle(true) for every non-cannon mode.
                shell.setWhistleTarget(aimPoint(tip));
            }
            server.addFreshEntity(shell);
        }
        // Old casingDelay: one ejection effect per shot in both modes.
        server.sendParticles(org.ffp.hbm1201machine.common.init.ModParticles
                .TURRET_CASING.get(), tip.x, tip.y, tip.z, 1, 0.08D, 0.12D, 0.08D, 0.05D);
        server.playSound(null, this.worldPosition, ModSounds.TURRET_JEREMY_FIRE.get(),
            SoundSource.BLOCKS, 4.0F, 1.0F);
        this.lastShell = null;
    }

    /** Impact point for the whistle: entity target, queued coordinate or a point downrange. */
    private Vec3 aimPoint(Vec3 tip) {
        if (this.target != null) {
            return new Vec3(this.target.getX(),
                this.target.getY() + this.target.getBbHeight() * 0.5D, this.target.getZ());
        }
        Vec3 queued = queuedPoint();
        return queued != null ? queued : tip.add(aimDirection().scale(20.0D));
    }

    @Override
    public void handleButton(int id) {
        if (id == 4) {
            setMode((this.mode + 1) % 3);
            return;
        }
        switch (id) {
            case 0 -> this.targetPlayers = !this.targetPlayers;
            case 1 -> this.targetAnimals = !this.targetAnimals;
            case 2 -> this.targetMobs = !this.targetMobs;
            case 3 -> this.targetMachines = !this.targetMachines;
            default -> {
                return;
            }
        }
        this.setChanged();
        sync();
    }

    @Override
    protected String containerKey() {
        return "container.hbm1201machine.turret_arty";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretArtyMenu(id, inventory, this);
    }

    @Override
    protected Vec3 turretPos() {
        return new Vec3(this.worldPosition.getX() + 2.0D,
            this.worldPosition.getY() + HEIGHT_OFFSET, this.worldPosition.getZ() + 2.0D);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(5.0D);
    }

    @Override
    public String[] getFunctionInfo() {
        String[] base = super.getFunctionInfo();
        String[] all = java.util.Arrays.copyOf(base, base.length + 1);
        all[base.length] = org.ffp.hbm1201machine.common.ror.IRORInfo.PREFIX_FUNCTION
            + "setmode" + org.ffp.hbm1201machine.common.ror.IRORInteractive.NAME_SEPARATOR
            + "mode (0..2)";
        return all;
    }

    @Override
    public String runRORFunction(String name, String[] params) {
        super.runRORFunction(name, params);
        if ((org.ffp.hbm1201machine.common.ror.IRORInfo.PREFIX_FUNCTION + "setmode").equals(name)
            && params.length == 1) {
            setMode(org.ffp.hbm1201machine.common.ror.IRORInteractive.parseInt(params[0], 0, 2));
        }
        return null;
    }

    @Override
    protected void saveExtra(CompoundTag tag) {
        tag.putInt("mode", this.mode);
    }

    @Override
    protected void loadExtra(CompoundTag tag) {
        this.mode = tag.getInt("mode");
    }
}
