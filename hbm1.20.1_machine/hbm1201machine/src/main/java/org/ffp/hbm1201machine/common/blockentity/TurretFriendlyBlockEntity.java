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
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.TurretFriendlyMenu;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityTurretFriendly}: a Chekhov-family 2x2 machine gun firing 5.56mm. Reference:
 * 10,000 FE, 45 deg elevation, 32-block range, 3.5-block barrel, 15 deg tolerance, 5-tick delay.
 */
public class TurretFriendlyBlockEntity extends AbstractTurretBlockEntity {

    public static final int ENERGY_CAPACITY = 10_000;
    public static final int ENERGY_RECEIVE = 1_000;
    public static final int ENERGY_PER_SHOT = 200;
    public static final double RANGE = 32.0D * 1.1D;
    public static final float MIN_PITCH = -30.0F;
    public static final float MAX_PITCH = 45.0F;
    public static final int FIRE_DELAY = 5;
    private static final double BARREL_LENGTH = 2.0D;

    public float spin;
    public float prevSpin;

    public TurretFriendlyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_FRIENDLY.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
        this.targetMachines = false;
    }

    @Override
    public boolean isAmmo(ItemStack stack) {
        return ModItems.is556Ammo(stack);
    }

    @Override
    public float damageOf(ItemStack stack) {
        return ModItems.ammo556Damage(stack);
    }

    @Override
    protected int energyPerShot() {
        return ENERGY_PER_SHOT;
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

    @Override
    protected void onAiming() {
        this.spin = Mth.wrapDegrees(this.spin + 12.0F);
    }

    @Override
    protected void onShot(Vec3 tip) {
        if (this.level instanceof ServerLevel server) {
            server.sendParticles(ModParticles.SOYUZ_FLAME.get(), tip.x, tip.y, tip.z,
                2, 0.05D, 0.05D, 0.05D, 0.02D);
            server.playSound(null, this.worldPosition, ModSounds.TURRET_CHEKHOV_FIRE.get(),
                SoundSource.BLOCKS, 2.0F, 1.2F);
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
        return "container.hbm1201machine.turret_friendly";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretFriendlyMenu(id, inventory, this);
    }

    @Override
    protected Vec3 turretPos() {
        return new Vec3(this.worldPosition.getX() + 1.0D, this.worldPosition.getY() + 1.5D,
            this.worldPosition.getZ() + 1.0D);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(2.0D);
    }

    @Override
    protected void saveExtra(CompoundTag tag) {
        tag.putFloat("spin", this.spin);
    }

    @Override
    protected void loadExtra(CompoundTag tag) {
        this.prevSpin = this.spin;
        this.spin = tag.getFloat("spin");
    }
}
