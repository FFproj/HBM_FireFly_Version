package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.TurretTauonMenu;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityTurretTauon}: a 2x2 uranium tau accelerator. Reference numbers: 100,000 FE,
 * 1,000 FE/tick, 128-block detector, 9 deg/tick yaw and 6 deg/tick pitch, 35 deg elevation and
 * depression, 1.9375-block barrel, one 30-damage hit every 5 ticks with a 0..33% roll, plus the
 * short amber beam the old renderer drew toward the target.
 */
public class TurretTauonBlockEntity extends AbstractTurretBlockEntity {

    public static final int ENERGY_CAPACITY = 100_000;
    public static final int ENERGY_RECEIVE = 1_000;
    public static final int ENERGY_PER_TICK = 1_000;
    public static final double RANGE = 128.0D;
    public static final float MIN_PITCH = -35.0F;
    public static final float MAX_PITCH = 35.0F;
    public static final int FIRE_DELAY = 5;
    private static final double BARREL_LENGTH = 1.9375D;
    private static final float BASE_DAMAGE = 30.0F;

    public float spin;
    public float prevSpin;
    /** Ticks the client keeps drawing the beam after a shot (old {@code beam = 3}). */
    public int beam;
    /** Distance the beam reached on the last shot, synced to the client. */
    public double lastDist;

    public TurretTauonBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_TAUON.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
        this.targetMachines = false;
    }

    @Override
    public boolean isAmmo(ItemStack stack) {
        return ModItems.isTauAmmo(stack);
    }

    @Override
    public float damageOf(ItemStack stack) {
        return ModItems.tauDamage(stack);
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
        return 9.0F;
    }

    @Override
    protected float pitchSpeed() {
        return 6.0F;
    }

    @Override
    protected float accuracy() {
        return 5.0F;
    }

    @Override
    protected float minPitch() {
        return MIN_PITCH;
    }

    @Override
    protected float maxPitch() {
        return MAX_PITCH;
    }

    @Override
    protected void onAiming() {
        this.spin = Mth.wrapDegrees(this.spin + 45.0F);
    }

    @Override
    protected float consumeShot() {
        int slot = firstAmmoSlot();
        if (slot < 0) return -1.0F;
        this.items.extractItem(slot, 1, false);
        this.setChanged();
        // Old turret: getBaseDamage() * (1 + rand.nextFloat() / 3F).
        float roll = this.level == null ? 0.0F : this.level.random.nextFloat();
        return BASE_DAMAGE * (1.0F + roll / 3.0F);
    }

    @Override
    protected void onShot(Vec3 tip) {
        if (!(this.level instanceof ServerLevel server)) return;
        // Old hit packet used a "tau" particle with count 5; electric sparks stand in for it.
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, tip.x, tip.y, tip.z,
            5, 0.05D, 0.05D, 0.05D, 0.02D);
        server.playSound(null, this.worldPosition, ModSounds.TURRET_TAUON_FIRE.get(),
            SoundSource.BLOCKS, 4.0F, 0.9F + server.random.nextFloat() * 0.3F);
        this.beam = 3;
        this.lastDist = this.target == null ? 0.0D
            : Math.sqrt(this.target.distanceToSqr(turretPos()));
        sync();
    }

    @Override
    protected void clientTick() {
        if (this.beam > 0) this.beam--;
    }

    @Override
    public void handleButton(int id) {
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
        return "container.hbm1201machine.turret_tauon";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretTauonMenu(id, inventory, this);
    }

    @Override
    protected Vec3 turretPos() {
        return new Vec3(this.worldPosition.getX() + 1.0D, this.worldPosition.getY() + 1.5D,
            this.worldPosition.getZ() + 1.0D);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(2.5D);
    }

    @Override
    protected void saveExtra(CompoundTag tag) {
        tag.putFloat("spin", this.spin);
        tag.putInt("beam", this.beam);
        tag.putDouble("lastDist", this.lastDist);
    }

    @Override
    protected void loadExtra(CompoundTag tag) {
        this.prevSpin = this.spin;
        this.spin = tag.getFloat("spin");
        this.beam = tag.getInt("beam");
        this.lastDist = tag.getDouble("lastDist");
    }
}
