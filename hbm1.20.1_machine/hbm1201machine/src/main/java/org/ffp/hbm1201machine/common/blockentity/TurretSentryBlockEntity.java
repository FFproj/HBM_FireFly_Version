package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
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
import org.ffp.hbm1201machine.common.menu.TurretSentryMenu;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityTurretSentry}: the 1x1 twin-barrel 9mm turret. Reference numbers: 1,000 FE
 * buffer, 5 FE/tick idle drain, 24-block detector range, 20 deg depression/elevation, 15 deg
 * firing tolerance, 1.25-block barrel and one 10-tick burst alternating between the two barrels.
 */
public class TurretSentryBlockEntity extends AbstractTurretBlockEntity {

    public static final int ENERGY_CAPACITY = 1_000;
    public static final int ENERGY_RECEIVE = 1_000;
    public static final int ENERGY_PER_TICK = 5;
    public static final double RANGE = 24.0D;
    public static final float MIN_PITCH = -20.0F;
    public static final float MAX_PITCH = 20.0F;
    public static final int FIRE_DELAY = 10;
    private static final double BARREL_LENGTH = 1.25D;
    private static final double PIVOT_Y = 1.25D;

    public double barrelLeftPos;
    public double lastBarrelLeftPos;
    public double barrelRightPos;
    public double lastBarrelRightPos;
    private boolean retractingLeft;
    private boolean retractingRight;
    private int shotLeftSeq;
    private int shotRightSeq;
    private int clientLeftSeq;
    private int clientRightSeq;
    private boolean shotSide;

    public TurretSentryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_SENTRY.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
    }

    // ------------------------------------------------------------------ stats

    @Override
    public boolean isAmmo(ItemStack stack) {
        return ModItems.is9mmAmmo(stack);
    }

    @Override
    public float damageOf(ItemStack stack) {
        return ModItems.ammo9mmDamage(stack);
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

    // ------------------------------------------------------------------ behaviour

    @Nullable
    @Override
    protected Entity seekTarget() {
        Entity found = super.seekTarget();
        if (found != null && this.level instanceof ServerLevel server) {
            server.playSound(null, found.blockPosition(), ModSounds.TURRET_SENTRY_LOCKON.get(),
                SoundSource.BLOCKS, 2.0F, 1.5F);
        }
        return found;
    }

    @Override
    protected void onShot(Vec3 tip) {
        // Alternate barrels like the old renderer's didJustShootLeft/Right animation.
        Vec3 dir = aimDirection();
        Vec3 right = new Vec3(-dir.z, 0.0D, dir.x);
        if (right.lengthSqr() > 1.0E-6D) right = right.normalize();
        Vec3 side = right.scale(0.125D * (this.shotSide ? 1.0D : -1.0D));
        if (this.shotSide) {
            this.shotLeftSeq++;
        } else {
            this.shotRightSeq++;
        }
        this.shotSide = !this.shotSide;

        if (this.level instanceof ServerLevel server) {
            server.sendParticles(ModParticles.SOYUZ_FLAME.get(), tip.x + side.x, tip.y,
                tip.z + side.z, 3, 0.04D, 0.04D, 0.04D, 0.02D);
            server.playSound(null, this.worldPosition, ModSounds.TURRET_SENTRY_FIRE.get(),
                SoundSource.BLOCKS, 2.0F, 1.0F);
        }
        sync();
    }

    @Override
    protected void clientTick() {
        this.lastBarrelLeftPos = this.barrelLeftPos;
        this.lastBarrelRightPos = this.barrelRightPos;

        // Old RenderTurretSentry: retract at 0.5/tick, return at 0.25/tick.
        if (this.retractingLeft) {
            this.barrelLeftPos += 0.5D;
            if (this.barrelLeftPos >= 1.0D) {
                this.barrelLeftPos = 1.0D;
                this.retractingLeft = false;
            }
        } else if (this.barrelLeftPos > 0.0D) {
            this.barrelLeftPos = Math.max(0.0D, this.barrelLeftPos - 0.25D);
        }

        if (this.retractingRight) {
            this.barrelRightPos += 0.5D;
            if (this.barrelRightPos >= 1.0D) {
                this.barrelRightPos = 1.0D;
                this.retractingRight = false;
            }
        } else if (this.barrelRightPos > 0.0D) {
            this.barrelRightPos = Math.max(0.0D, this.barrelRightPos - 0.25D);
        }
    }

    @Override
    protected void clientSync(CompoundTag tag) {
        // Monotonic shot counters survive repeated packet serialisation (unlike a one-shot
        // boolean that would be cleared for every player after the first write).
        int left = tag.getInt("shotLeftSeq");
        if (left != this.clientLeftSeq) {
            this.clientLeftSeq = left;
            this.retractingLeft = true;
        }
        int right = tag.getInt("shotRightSeq");
        if (right != this.clientRightSeq) {
            this.clientRightSeq = right;
            this.retractingRight = true;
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
        return "container.hbm1201machine.turret_sentry";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretSentryMenu(id, inventory, this);
    }

    // ------------------------------------------------------------------ nbt

    @Override
    protected void saveExtra(CompoundTag tag) {
        tag.putInt("shotLeftSeq", this.shotLeftSeq);
        tag.putInt("shotRightSeq", this.shotRightSeq);
    }

    @Override
    protected void loadExtra(CompoundTag tag) {
        // Nothing persisted beyond the base state; barrel animation is client-only.
    }

    /** Kept for the dev probe symmetry. */
    public static double pivotY() {
        return PIVOT_Y;
    }
}
