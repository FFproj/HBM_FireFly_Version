package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.entity.EntityTurretRocket;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.TurretRichardMenu;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityTurretRichard}: the 2x2 rocket turret. Reference numbers: 10,000 FE,
 * 100 FE/tick, 64-block detector, +-25 deg swivel, 1.25-block barrel, 10-tick launch delay and a
 * 17-rocket magazine that reloads for 100 ticks. Rockets are old {@code EntityBulletBaseMK4}
 * configs with a 30 base damage and a 3.5-5 block explosion.
 */
public class TurretRichardBlockEntity extends AbstractTurretBlockEntity {

    public static final int ENERGY_CAPACITY = 10_000;
    public static final int ENERGY_RECEIVE = 1_000;
    public static final int ENERGY_PER_TICK = 100;
    public static final double RANGE = 64.0D;
    public static final float MIN_PITCH = -25.0F;
    public static final float MAX_PITCH = 25.0F;
    public static final int FIRE_DELAY = 10;
    public static final int MAGAZINE = 17;
    public static final int RELOAD_TIME = 100;
    private static final double BARREL_LENGTH = 1.25D;

    public int loaded;
    private int reload;
    @Nullable
    private ItemStack lastRocket;

    public TurretRichardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_RICHARD.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
    }

    // ------------------------------------------------------------------ stats

    @Override
    public boolean isAmmo(ItemStack stack) {
        return ModItems.isRocketAmmo(stack);
    }

    @Override
    public float damageOf(ItemStack stack) {
        return ModItems.rocketDamage(stack);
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
    protected float accuracy() {
        return 15.0F;
    }

    @Override
    protected float minPitch() {
        return MIN_PITCH;
    }

    @Override
    protected float maxPitch() {
        return MAX_PITCH;
    }

    // ------------------------------------------------------------------ magazine

    @Override
    protected boolean readyToFire() {
        return this.loaded > 0 && this.firstAmmoSlot() >= 0;
    }

    @Override
    protected float consumeShot() {
        int slot = firstAmmoSlot();
        if (slot < 0) return -1.0F;
        ItemStack round = this.items.getStackInSlot(slot).copy();
        this.items.extractItem(slot, 1, false);
        this.lastRocket = round;
        if (this.loaded > 0) this.loaded--;
        this.setChanged();
        // The rocket entity applies the damage and the explosion itself.
        return 0.0F;
    }

    @Override
    protected void onShot(Vec3 tip) {
        if (!(this.level instanceof ServerLevel server) || this.lastRocket == null) return;
        EntityTurretRocket rocket = ModEntities.TURRET_ROCKET.get().create(server);
        if (rocket != null) {
            rocket.setPos(tip.x, tip.y, tip.z);
            rocket.setup(null, aimDirection(), ModItems.rocketDamage(this.lastRocket),
                ModItems.rocketRadius(this.lastRocket), ModItems.rocketIgnites(this.lastRocket));
            server.addFreshEntity(rocket);
        }
        server.playSound(null, this.worldPosition, ModSounds.TURRET_RICHARD_FIRE.get(),
            SoundSource.BLOCKS, 2.0F, 1.0F);
        this.lastRocket = null;
    }

    @Override
    protected void serverTickExtra() {
        if (this.reload > 0) {
            if (--this.reload == 0) {
                this.loaded = MAGAZINE;
                sync();
            }
        } else if (this.loaded <= 0 && this.firstAmmoSlot() >= 0) {
            this.reload = RELOAD_TIME;
            sync();
        }
        if (this.firstAmmoSlot() < 0) {
            this.loaded = 0;
            this.reload = 0;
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
        return "container.hbm1201machine.turret_richard";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretRichardMenu(id, inventory, this);
    }

    // ------------------------------------------------------------------ 2x2 pivot

    @Override
    protected Vec3 turretPos() {
        return new Vec3(this.worldPosition.getX() + 1.0D, this.worldPosition.getY() + 1.5D,
            this.worldPosition.getZ() + 1.0D);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(2.0D);
    }

    // ------------------------------------------------------------------ nbt

    @Override
    protected void saveExtra(CompoundTag tag) {
        tag.putInt("loaded", this.loaded);
        tag.putInt("reload", this.reload);
    }

    @Override
    protected void loadExtra(CompoundTag tag) {
        this.loaded = tag.getInt("loaded");
        this.reload = tag.getInt("reload");
    }
}
