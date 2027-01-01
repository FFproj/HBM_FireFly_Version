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
import org.ffp.hbm1201machine.common.entity.EntityArtilleryRocket;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.TurretHimarsMenu;
import org.ffp.hbm1201machine.common.turret.AbstractArtilleryTurretBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityTurretHIMARS}: the 4x4 rocket artillery turret. Reference numbers: 1M FE,
 * 100 FE/tick, 5000-block detector with no line-of-sight test, 250-block grace, 1/0.5 deg per tick
 * traverse, fixed 45 degree launch angle, one rocket every 40 ticks. Pods hold six 227 mm rockets
 * or one 610 mm rocket and are loaded through the crane animation.
 */
public class TurretHimarsBlockEntity extends AbstractArtilleryTurretBlockEntity {

    public static final int MODE_AUTO = 0;
    public static final int MODE_MANUAL = 1;
    public static final int ENERGY_CAPACITY = 1_000_000;
    public static final int ENERGY_RECEIVE = 10_000;
    public static final int ENERGY_PER_TICK = 100;
    public static final double RANGE = 5000.0D;
    public static final int FIRE_DELAY = 40;
    public static final float LAUNCH_PITCH = 45.0F;
    private static final double BARREL_LENGTH = 0.5D;
    private static final double HEIGHT_OFFSET = 5.0D;
    private static final float CRANE_STEP = 0.0125F;

    public int typeLoaded = -1;
    public int ammo;
    public float crane;
    public float prevCrane;
    public int mode = MODE_AUTO;

    @Nullable
    private Vec3 lastAimPoint;

    public TurretHimarsBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_HIMARS.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
        this.targetMachines = false;
    }

    // ------------------------------------------------------------------ stats

    @Override
    public boolean isAmmo(ItemStack stack) {
        return ModItems.isHimarsAmmo(stack);
    }

    @Override
    public float damageOf(ItemStack stack) {
        return 0.0F;
    }

    @Override
    protected int energyPerTick() {
        return ENERGY_PER_TICK;
    }

    @Override
    protected double range() {
        return RANGE;
    }

    @Override
    protected int fireDelay() {
        return FIRE_DELAY;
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
        return 5.0F;
    }

    @Override
    protected float minPitch() {
        return 0.0F;
    }

    @Override
    protected float maxPitch() {
        return 90.0F;
    }

    @Override
    protected boolean doLOSCheck() {
        return false;
    }

    // ------------------------------------------------------------------ pods

    public boolean hasLoadedPod() {
        return this.typeLoaded >= 0 && this.ammo > 0;
    }

    @Override
    protected boolean readyToFire() {
        return hasLoadedPod() && this.crane <= 0.0F;
    }

    /** True while the turret may point at a target: pod loaded, crane stowed. */
    private boolean armed() {
        return hasLoadedPod() && this.crane <= 0.0F;
    }

    @Override
    protected boolean manualMode() {
        return this.mode == MODE_MANUAL;
    }

    /** An aim point exists as an entity target or, in manual mode, as the queue head. */
    private boolean hasAimPoint() {
        return this.target != null || (manualMode() && queuedPoint() != null);
    }

    @Override
    public int modeCount() {
        return 2;
    }

    @Override
    public int mode() {
        return this.mode;
    }

    @Override
    public String modeKey() {
        return "tooltip.hbm1201machine.turret_himars.mode." + this.mode;
    }

    public void setMode(int mode) {
        this.mode = Mth.clamp(mode, MODE_AUTO, MODE_MANUAL);
        this.target = null;
        this.lastAimPoint = null;
        clearQueue();
        this.setChanged();
        sync();
    }

    @Nullable
    @Override
    protected net.minecraft.world.entity.Entity seekTarget() {
        return manualMode() ? null : super.seekTarget();
    }

    @Override
    protected float consumeShot() {
        if (this.ammo <= 0) return -1.0F;
        this.ammo--;
        this.setChanged();
        return 0.0F;
    }

    private void loadPod() {
        int slot = firstAmmoSlot();
        if (slot < 0) return;
        ItemStack stack = this.items.getStackInSlot(slot);
        int type = ModItems.himarsType(stack);
        if (type < 0) return;
        this.typeLoaded = type;
        this.ammo = ModItems.himarsAmount(type);
        this.items.extractItem(slot, 1, false);
        this.setChanged();
        sync();
    }

    // ------------------------------------------------------------------ aiming

    private float desiredYaw(Vec3 aim) {
        Vec3 from = turretPos();
        double dx = aim.x - from.x;
        double dz = aim.z - from.z;
        return (float) (Math.toDegrees(Math.atan2(-dz, dx)) + 90.0D);
    }

    @Override
    protected void aimTarget(Vec3 aim) {
        float targetYaw = desiredYaw(aim);
        float targetPitch = armed() && hasAimPoint() ? LAUNCH_PITCH : 0.0F;
        float yawDelta = Mth.wrapDegrees(targetYaw - this.yaw);
        if (Math.abs(yawDelta) <= yawSpeed()) {
            this.yaw = targetYaw;
        } else {
            this.yaw += Math.signum(yawDelta) * yawSpeed();
        }
        this.yaw = Mth.wrapDegrees(this.yaw);
        turnPitchTo(targetPitch);
    }

    @Override
    protected boolean aligned(Vec3 aim) {
        float targetPitch = armed() && hasAimPoint() ? LAUNCH_PITCH : 0.0F;
        return Math.abs(Mth.wrapDegrees(desiredYaw(aim) - this.yaw)) <= accuracy()
            && Math.abs(targetPitch - this.pitch) <= accuracy();
    }

    private void turnPitchTo(float desired) {
        float delta = desired - this.pitch;
        if (Math.abs(delta) <= pitchSpeed()) {
            this.pitch = desired;
        } else {
            this.pitch += Math.signum(delta) * pitchSpeed();
        }
        this.pitch = Mth.clamp(this.pitch, minPitch(), maxPitch());
    }

    @Override
    protected void serverTickExtra() {
        boolean loaded = hasLoadedPod();
        if (!loaded || this.crane > 0.0F) {
            if (this.target == null) {
                turnPitchTo(0.0F);
            }
            if (Math.abs(this.pitch) <= accuracy()) {
                if (loaded) {
                    this.crane = Math.max(0.0F, this.crane - CRANE_STEP);
                } else {
                    this.crane = Math.min(1.0F, this.crane + CRANE_STEP);
                    if (this.crane >= 1.0F) {
                        loadPod();
                    }
                }
            }
        }

        if (manualMode()) {
            this.target = null;
            Vec3 point = queuedPoint();
            if (point != null) {
                aimTarget(point);
                if (aligned(point) && this.cooldown <= 0 && hasPower() && readyToFire()) {
                    shoot(point);
                    popQueuedPoint();
                }
            }
        } else {
            clearQueue();
        }
    }

    // ------------------------------------------------------------------ firing

    @Override
    protected void shoot(Vec3 aim) {
        this.lastAimPoint = aim;
        super.shoot(aim);
    }

    @Override
    protected void onShot(Vec3 tip) {
        if (!(this.level instanceof ServerLevel server)) return;
        Vec3 aim = this.target != null
            ? new Vec3(this.target.getX(), this.target.getY() + this.target.getBbHeight() * 0.5D,
                this.target.getZ())
            : this.lastAimPoint != null ? this.lastAimPoint
                : tip.add(aimDirection().scale(20.0D));
        EntityArtilleryRocket rocket = ModEntities.ARTILLERY_ROCKET.get().create(server);
        if (rocket != null) {
            rocket.setPos(tip.x, tip.y, tip.z);
            rocket.setup(aimDirection(), aim, Math.max(0, this.typeLoaded));
            server.addFreshEntity(rocket);
        }
        server.playSound(null, this.worldPosition, ModSounds.WEAPON_ROCKET_FLAME.get(),
            SoundSource.BLOCKS, 6.0F, 1.0F);
        sync();
    }

    // ------------------------------------------------------------------ plumbing

    @Override
    public void handleButton(int id) {
        if (id == 4) {
            setMode(this.mode == MODE_AUTO ? MODE_MANUAL : MODE_AUTO);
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
        return "container.hbm1201machine.turret_himars";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretHimarsMenu(id, inventory, this);
    }

    @Override
    protected Vec3 turretPos() {
        return new Vec3(this.worldPosition.getX() + 2.0D,
            this.worldPosition.getY() + HEIGHT_OFFSET, this.worldPosition.getZ() + 2.0D);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(6.0D);
    }

    @Override
    public String[] getFunctionInfo() {
        String[] base = super.getFunctionInfo();
        String[] all = java.util.Arrays.copyOf(base, base.length + 3);
        all[base.length] = org.ffp.hbm1201machine.common.ror.IRORInfo.PREFIX_FUNCTION
            + "setmanual" + org.ffp.hbm1201machine.common.ror.IRORInteractive.NAME_SEPARATOR
            + "enabled (0 or 1)";
        all[base.length + 1] = org.ffp.hbm1201machine.common.ror.IRORInfo.PREFIX_VALUE
            + "rockets";
        all[base.length + 2] = org.ffp.hbm1201machine.common.ror.IRORInfo.PREFIX_VALUE + "pod";
        return all;
    }

    @Override
    public @Nullable String provideRORValue(String name) {
        String val = org.ffp.hbm1201machine.common.ror.IRORInfo.PREFIX_VALUE;
        if ((val + "rockets").equals(name)) return Integer.toString(this.ammo);
        if ((val + "pod").equals(name)) return Integer.toString(this.typeLoaded);
        return super.provideRORValue(name);
    }

    @Override
    public String runRORFunction(String name, String[] params) {
        super.runRORFunction(name, params);
        if ((org.ffp.hbm1201machine.common.ror.IRORInfo.PREFIX_FUNCTION + "setmanual")
            .equals(name) && params.length == 1) {
            int manual = org.ffp.hbm1201machine.common.ror.IRORInteractive.parseInt(
                params[0], 0, 1);
            setMode(manual == 1 ? MODE_MANUAL : MODE_AUTO);
        }
        return null;
    }

    @Override
    protected void saveExtra(CompoundTag tag) {
        tag.putInt("typeLoaded", this.typeLoaded);
        // Not "ammo": the base class already stores the item handler under that key.
        tag.putInt("rockets", this.ammo);
        tag.putFloat("crane", this.crane);
        tag.putInt("mode", this.mode);
    }

    @Override
    protected void loadExtra(CompoundTag tag) {
        this.prevCrane = this.crane;
        this.typeLoaded = tag.contains("typeLoaded") ? tag.getInt("typeLoaded") : -1;
        this.ammo = tag.getInt("rockets");
        this.crane = tag.getFloat("crane");
        this.mode = tag.getInt("mode");
    }
}
