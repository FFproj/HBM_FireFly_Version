package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.TurretChekhovMenu;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Chekhov turret: the first turret slice and the reference shape for the family. Reference
 * numbers: 10,000 FE buffer, 4.5 deg/tick yaw, 3 deg/tick pitch, 15 deg firing tolerance, 45 deg
 * elevation, 32-block detector range, 2-tick shot delay. The reference feeds it .50 BMG sedna
 * configs; this port burns one .50 BMG item per shot and 200 FE.
 */
public class TurretChekhovBlockEntity extends AbstractTurretBlockEntity {

    public static final int ENERGY_CAPACITY = 10_000;
    public static final int ENERGY_RECEIVE = 1_000;
    public static final int ENERGY_PER_SHOT = 200;
    public static final double RANGE = 32.0D * 1.1D;
    public static final float YAW_SPEED = 4.5F;
    public static final float PITCH_SPEED = 3.0F;
    public static final float ACCURACY = 15.0F;
    public static final float MIN_PITCH = -30.0F;
    public static final float MAX_PITCH = 45.0F;
    public static final int FIRE_DELAY = 2;
    private static final double BARREL_LENGTH = 2.0D;

    public float spin;
    public float prevSpin;

    public TurretChekhovBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_CHEKHOV.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
        // The old Chekhov targets entities and players, not machines; keep that default.
        this.targetMachines = false;
    }

    // ------------------------------------------------------------------ stats

    @Override
    public boolean isAmmo(ItemStack stack) {
        return ModItems.isBmg50Ammo(stack);
    }

    @Override
    public float damageOf(ItemStack stack) {
        return ModItems.bmg50Damage(stack);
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
    protected float yawSpeed() {
        return YAW_SPEED;
    }

    @Override
    protected float pitchSpeed() {
        return PITCH_SPEED;
    }

    @Override
    protected float accuracy() {
        return ACCURACY;
    }

    @Override
    protected float minPitch() {
        return MIN_PITCH;
    }

    @Override
    protected float maxPitch() {
        return MAX_PITCH;
    }

    // ------------------------------------------------------------------ behaviour

    @Override
    protected void onAiming() {
        this.spin = Mth.wrapDegrees(this.spin + 12.0F);
    }

    @Override
    protected void onShot(Vec3 tip) {
        if (this.level instanceof ServerLevel server) {
            // Short muzzle sparks only. A long-lived missile contrail per shot (10 quads,
            // 60..80 ticks) piled up hundreds of overdraw-heavy particles while firing and
            // tanked the frame rate; the old turret used a brief muzzle flash.
            server.sendParticles(ModParticles.SOYUZ_FLAME.get(), tip.x, tip.y, tip.z,
                2, 0.05D, 0.05D, 0.05D, 0.02D);
            server.playSound(null, this.worldPosition, ModSounds.TURRET_CHEKHOV_FIRE.get(),
                SoundSource.BLOCKS, 2.0F, 1.0F);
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
        return "container.hbm1201machine.turret_chekhov";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        // Push the current FE/ammo/flags before the client builds the menu.
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretChekhovMenu(id, inventory, this);
    }

    // ------------------------------------------------------------------ nbt

    @Override
    protected void saveExtra(net.minecraft.nbt.CompoundTag tag) {
        tag.putFloat("spin", this.spin);
    }

    @Override
    protected void loadExtra(net.minecraft.nbt.CompoundTag tag) {
        this.prevSpin = this.spin;
        this.spin = tag.getFloat("spin");
    }

    /** Kept for the dev probe and older callers. */
    public String debug() {
        return super.debug() + " spin=" + this.spin;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(containerKey());
    }
}
