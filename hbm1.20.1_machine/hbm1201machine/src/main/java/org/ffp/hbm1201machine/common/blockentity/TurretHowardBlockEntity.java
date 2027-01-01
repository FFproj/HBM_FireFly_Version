package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.TurretHowardMenu;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityTurretHoward}: the 2x2 CIWS anti-air gun. Reference numbers: 50,000 FE,
 * 500 FE/tick, 250-block detector, +-12 deg/t yaw and 8 deg/t pitch, 90 deg elevation, 3.25-block
 * barrel, one 30mm round every 2 ticks from a 100-round belt (one ammo item = one belt). Each round
 * has the old 50% CIWS hit chance and deals 2-3 damage.
 */
public class TurretHowardBlockEntity extends AbstractTurretBlockEntity {

    public static final int ENERGY_CAPACITY = 50_000;
    public static final int ENERGY_RECEIVE = 1_000;
    public static final int ENERGY_PER_TICK = 500;
    public static final double RANGE = 250.0D;
    public static final float MIN_PITCH = -50.0F;
    public static final float MAX_PITCH = 90.0F;
    public static final int FIRE_DELAY = 2;
    public static final int BELT = 100;
    public static final int HIT_CHANCE = 50;
    private static final double BARREL_LENGTH = 3.25D;
    private static final double HEIGHT_OFFSET = 2.25D;

    public int loaded;
    public float spin;
    public float prevSpin;

    public TurretHowardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_HOWARD.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
    }

    // ------------------------------------------------------------------ stats

    @Override
    public boolean isAmmo(ItemStack stack) {
        return ModItems.isDgkAmmo(stack);
    }

    @Override
    public float damageOf(ItemStack stack) {
        return 2.0F;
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
        return 12.0F;
    }

    @Override
    protected float pitchSpeed() {
        return 8.0F;
    }

    @Override
    protected float minPitch() {
        return MIN_PITCH;
    }

    @Override
    protected float maxPitch() {
        return MAX_PITCH;
    }

    // ------------------------------------------------------------------ belt

    @Override
    protected boolean readyToFire() {
        return this.loaded > 0;
    }

    @Override
    protected float consumeShot() {
        if (this.loaded <= 0) return -1.0F;
        this.loaded--;
        // CIWS rounds roll the old 50% hit chance inside onShot.
        return 0.0F;
    }

    @Override
    protected void serverTickExtra() {
        if (this.loaded <= 0 && this.firstAmmoSlot() >= 0) {
            int slot = firstAmmoSlot();
            this.items.extractItem(slot, 1, false);
            this.loaded = BELT;
            this.setChanged();
            if (this.level instanceof ServerLevel server) {
                server.playSound(null, this.worldPosition,
                    ModSounds.TURRET_HOWARD_RELOAD.get(), SoundSource.BLOCKS, 4.0F, 1.0F);
            }
            sync();
        }
    }

    @Override
    protected void onAiming() {
        this.spin = Mth.wrapDegrees(this.spin + 45.0F);
    }

    @Override
    protected void onShot(Vec3 tip) {
        if (!(this.level instanceof ServerLevel server)) return;
        server.sendParticles(ModParticles.SOYUZ_FLAME.get(), tip.x, tip.y, tip.z,
            2, 0.05D, 0.05D, 0.05D, 0.02D);
        server.playSound(null, this.worldPosition, ModSounds.TURRET_HOWARD_FIRE.get(),
            SoundSource.BLOCKS, 4.0F, 0.9F + this.level.random.nextFloat() * 0.3F);

        if (this.level.random.nextInt(100) + 1 <= HIT_CHANCE && this.target != null) {
            this.target.invulnerableTime = 0;
            this.target.hurt(this.level.damageSources().generic(),
                2.0F + this.level.random.nextInt(2));
        }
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
        return "container.hbm1201machine.turret_howard";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretHowardMenu(id, inventory, this);
    }

    // ------------------------------------------------------------------ 2x2 pivot

    @Override
    protected Vec3 turretPos() {
        return new Vec3(this.worldPosition.getX() + 1.0D,
            this.worldPosition.getY() + HEIGHT_OFFSET, this.worldPosition.getZ() + 1.0D);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(3.0D);
    }

    // ------------------------------------------------------------------ nbt

    @Override
    protected void saveExtra(CompoundTag tag) {
        tag.putInt("loaded", this.loaded);
        tag.putFloat("spin", this.spin);
    }

    @Override
    protected void loadExtra(CompoundTag tag) {
        this.loaded = tag.getInt("loaded");
        this.prevSpin = this.spin;
        this.spin = tag.getFloat("spin");
    }
}
