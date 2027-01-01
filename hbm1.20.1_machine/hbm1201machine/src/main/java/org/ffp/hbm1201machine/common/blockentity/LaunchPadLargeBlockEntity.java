package org.ffp.hbm1201machine.common.blockentity;

import com.fireflytech.core.common.network.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.item.ItemMissile;
import org.ffp.hbm1201machine.common.menu.LaunchPadMenu;
import org.ffp.hbm1201machine.common.network.LaunchPadLargePacket;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityLaunchPadLarge}: the 9x9 erector pad. Unlike the silo pad it has no fixed
 * loading delay; a lift raises the missile onto the erector arm, the arm folds down onto the
 * pad, and only then is the missile launchable.
 *
 * <p>State machine transcribed from 1.0.27: the erector must first return to 90 degrees and the
 * lift to 1 (both folded up) before the arm can rotate to 0 and the lift to 0; the missile is
 * deployed once the lift bottoms out and {@code erected} is set three ticks later. Two old
 * {@code erector == 1F} checks were typos for {@code lift == 1F} and are corrected here.</p>
 */
public class LaunchPadLargeBlockEntity extends LaunchPadBlockEntity {

    public static final float ERECTOR_SPEED = 1.5F;
    public static final float LIFT_SPEED = 0.025F;
    private static final int PHASE_DELAY = 20;

    private int formFactor = -1;
    /** Missile is deployed on the pad and may launch. */
    private boolean erected;
    /** Missile can be lifted; false while the erector is still out of its rest pose. */
    private boolean readyToLoad;
    /** Set when the lift bottoms out so {@code erected} waits for the next delay window. */
    private boolean scheduleErect;
    private float lift = 1.0F;
    private float erector = 90.0F;
    private float prevLift = 1.0F;
    private float prevErector = 90.0F;
    private boolean liftMoving;
    private boolean erectorMoving;

    private boolean prevRedstonePowered;
    private boolean redstoneInitialized;

    // Last values pushed to tracking clients; avoids duplicate packets while idle.
    private int sentFormFactor = Integer.MIN_VALUE;
    private boolean sentErected;
    private boolean sentReadyToLoad;
    private int sentState = -1;

    /** Client side of the packet clock: no packet for a tick means the pose has settled. */
    private long lastPacketGameTime = Long.MIN_VALUE;

    public LaunchPadLargeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAUNCH_PAD_LARGE.get(), pos, state);
        this.delay = PHASE_DELAY;
    }

    @Override
    public float getLaunchOffset() {
        return 2.0F;
    }

    /** Old {@code isReadyForLaunch()}: the missile must sit deployed on the pad. */
    @Override
    public boolean isReadyForLaunch() {
        return erected && readyToLoad;
    }

    @Override
    protected void tickPadState() {
        if (level == null || level.isClientSide) return;
        prevLift = lift;
        prevErector = erector;

        ItemMissile missile = loadedMissile();
        boolean valid = isMissileValid();
        float erectorSpeed = ERECTOR_SPEED;
        float liftSpeed = LIFT_SPEED;

        if (valid) {
            formFactor = missile.formFactor.ordinal();
            if (missile.formFactor == ItemMissile.MissileFormFactor.ATLAS
                || missile.formFactor == ItemMissile.MissileFormFactor.HUGE) {
                erectorSpeed /= 2.0F;
                liftSpeed /= 2.0F;
            }
            if (erector == 90.0F && lift == 1.0F) {
                readyToLoad = true;
            }
        } else {
            formFactor = -1;
            readyToLoad = false;
            erected = false;
            delay = PHASE_DELAY;
        }

        // Loading animates regardless of the buffer; the 75k charge still gates canLaunch().
        // 1.0.27 froze the whole machine below 75k FE, which read as "the pad does nothing"
        // after inserting a missile when the player had only connected fuel.
        {
            if (delay > 0) {
                delay--;
                if (delay < 10 && scheduleErect) {
                    erected = true;
                    scheduleErect = false;
                }
                if (!valid || !readyToLoad) {
                    // Fold the arm back up, then raise the lift to its loading position.
                    if (erector < 90.0F) {
                        erector = Math.min(erector + erectorSpeed, 90.0F);
                        if (erector == 90.0F) delay = PHASE_DELAY;
                    } else if (lift < 1.0F) {
                        lift = Math.min(lift + liftSpeed, 1.0F);
                        if (lift == 1.0F) {
                            readyToLoad = true;
                            delay = PHASE_DELAY;
                        }
                    }
                }
            } else if (!erected && readyToLoad) {
                state = STATE_LOADING;
                // Rotate the arm down first, then lower the missile onto the pad.
                if (erector != 0.0F) {
                    erector = Math.max(erector - erectorSpeed, 0.0F);
                    if (erector == 0.0F) delay = PHASE_DELAY;
                } else if (lift > 0.0F) {
                    lift = Math.max(lift - liftSpeed, 0.0F);
                    if (lift == 0.0F) {
                        scheduleErect = true;
                        delay = PHASE_DELAY;
                    }
                }
            } else {
                // Either still deployed, or no missile to lift: return to the rest pose.
                if (erector < 90.0F) {
                    erector = Math.min(erector + erectorSpeed, 90.0F);
                    if (erector == 90.0F) delay = PHASE_DELAY;
                } else if (lift < 1.0F) {
                    lift = Math.min(lift + liftSpeed, 1.0F);
                    if (lift == 1.0F) {
                        readyToLoad = true;
                        delay = PHASE_DELAY;
                    }
                }
            }
        }

        if (!hasFuel() || !isMissileValid()) state = STATE_MISSING;
        if (erected && canLaunch()) state = STATE_READY;

        tickMovement();
        syncAnimation();
    }

    private void tickMovement() {
        boolean wasLiftMoving = liftMoving;
        boolean wasErectorMoving = erectorMoving;
        liftMoving = prevLift != lift;
        erectorMoving = prevErector != erector;

        if (wasLiftMoving && !liftMoving) {
            level.playSound(null, worldPosition, ModSounds.WGH_STOP.get(), SoundSource.BLOCKS,
                2.0F, 1.0F);
        } else if (!wasLiftMoving && liftMoving) {
            level.playSound(null, worldPosition, ModSounds.WGH_START.get(), SoundSource.BLOCKS,
                2.0F, 1.0F);
        }
        if (wasErectorMoving && !erectorMoving) {
            level.playSound(null, worldPosition, ModSounds.GARAGE_STOP.get(),
                SoundSource.BLOCKS, 2.0F, 1.0F);
        } else if (!wasErectorMoving && erectorMoving) {
            level.playSound(null, worldPosition, ModSounds.GARAGE_MOVE.get(),
                SoundSource.BLOCKS, 2.0F, 1.0F);
        }
    }

    /** Pushes the erector pose while it moves; one heartbeat per second otherwise. */
    private void syncAnimation() {
        if (!(level instanceof ServerLevel server)) return;
        boolean moving = liftMoving || erectorMoving;
        boolean changed = sentFormFactor != formFactor || sentErected != erected
            || sentReadyToLoad != readyToLoad || sentState != state;
        if (!moving && !changed && level.getGameTime() % 20L != 0L) return;
        Network.sendToTracking(server, worldPosition,
            new LaunchPadLargePacket(worldPosition, formFactor, lift, erector, erected,
                readyToLoad, state));
        sentFormFactor = formFactor;
        sentErected = erected;
        sentReadyToLoad = readyToLoad;
        sentState = state;
        // The pose lives in NBT; keep the chunk dirty while it changes so a shutdown
        // mid-animation does not persist a stale arm angle.
        setChanged();
    }

    /** Client half of {@link LaunchPadLargePacket}. */
    public void applyAnimation(int formFactor, float lift, float erector, boolean erected,
                               boolean readyToLoad, int state) {
        this.prevLift = this.lift;
        this.prevErector = this.erector;
        this.formFactor = formFactor;
        this.lift = lift;
        this.erector = erector;
        this.erected = erected;
        this.readyToLoad = readyToLoad;
        this.state = state;
        if (level != null) this.lastPacketGameTime = level.getGameTime();
    }

    public int formFactor() {
        return formFactor;
    }

    public float lift() {
        return lift;
    }

    public float erector() {
        return erector;
    }

    public float interpolatedLift(float partialTick) {
        if (level != null && level.getGameTime() - lastPacketGameTime > 1L) return lift;
        return prevLift + (lift - prevLift) * partialTick;
    }

    public float interpolatedErector(float partialTick) {
        if (level != null && level.getGameTime() - lastPacketGameTime > 1L) return erector;
        return prevErector + (erector - prevErector) * partialTick;
    }

    public boolean isErected() {
        return erected;
    }

    public boolean isReadyToLoad() {
        return readyToLoad;
    }

    /** Old large pad: every component cell counts for power, and only the rising edge fires. */
    @Override
    protected void tickRedstone(Level level) {
        if (level.isClientSide) return;
        boolean powered = false;
        for (int dx = -4; dx <= 4 && !powered; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (level.hasNeighborSignal(worldPosition.offset(dx, 0, dz))) {
                    powered = true;
                    break;
                }
            }
        }
        if (!redstoneInitialized) {
            redstoneInitialized = true;
            prevRedstonePowered = powered;
            return;
        }
        if (powered && !prevRedstonePowered) {
            launchFromDesignatorCode();
        }
        prevRedstonePowered = powered;
    }

    /** Old {@code finalizeLaunch} reset the erector; the next tick starts the retract cycle. */
    @Override
    protected void onLaunched() {
        erected = false;
        readyToLoad = false;
        delay = PHASE_DELAY;
        state = STATE_LOADING;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(
            worldPosition.getX() - 6.0D, worldPosition.getY() - 1.0D,
            worldPosition.getZ() - 6.0D,
            worldPosition.getX() + 7.0D, worldPosition.getY() + 20.0D,
            worldPosition.getZ() + 7.0D);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.launch_pad_large");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new LaunchPadMenu(id, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("largeFormFactor", formFactor);
        tag.putBoolean("largeErected", erected);
        tag.putBoolean("largeReadyToLoad", readyToLoad);
        tag.putBoolean("largeScheduleErect", scheduleErect);
        tag.putFloat("largeLift", lift);
        tag.putFloat("largeErector", erector);
        tag.putBoolean("largePrevRedstone", prevRedstonePowered);
        tag.putBoolean("largeRedstoneInit", redstoneInitialized);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        formFactor = tag.getInt("largeFormFactor");
        erected = tag.getBoolean("largeErected");
        readyToLoad = tag.getBoolean("largeReadyToLoad");
        scheduleErect = tag.getBoolean("largeScheduleErect");
        lift = tag.contains("largeLift") ? tag.getFloat("largeLift") : 1.0F;
        erector = tag.contains("largeErector") ? tag.getFloat("largeErector") : 90.0F;
        prevLift = lift;
        prevErector = erector;
        prevRedstonePowered = tag.getBoolean("largePrevRedstone");
        redstoneInitialized = tag.getBoolean("largeRedstoneInit");
    }
}
