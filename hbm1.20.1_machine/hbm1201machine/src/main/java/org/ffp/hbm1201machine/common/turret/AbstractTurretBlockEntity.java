package org.ffp.hbm1201machine.common.turret;

import com.fireflytech.core.api.radar.IRadarTurretReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.entity.EntityMissilePrebuilt;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.ror.IRORInfo;
import org.ffp.hbm1201machine.common.ror.IRORInteractive;
import org.ffp.hbm1201machine.common.ror.IRORValueProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shared turret behaviour ported from the old {@code TileEntityTurretBaseNT}: FE buffer, nine
 * ammunition slots, the four target toggles, target acquisition with line of sight, yaw/pitch
 * tracking and the firing gate. Subclasses only supply numbers (range, speeds, damage, shot cost)
 * and the muzzle effects.
 *
 * <p>Unlike the old 2x2 dummyable turret base, every ported turret is a single block; the yaw
 * origin is the block centre and the pivot is {@link #turretPos()}.
 */
public abstract class AbstractTurretBlockEntity extends BlockEntity
    implements IRadarTurretReceiver, MenuProvider, IRORInteractive, IRORValueProvider {

    public static final int AMMO_SLOTS = 9;
    /** Old {@code ContainerTurretBase}: slot 0 AI chip, 1..9 ammo, 10 battery. */
    public static final int SLOT_CHIP = 0;
    public static final int SLOT_AMMO_START = 1;
    public static final int SLOT_BATTERY = 10;
    public static final int ITEM_SLOTS = 11;

    /** EnergyStorage caps every receive() at maxReceive; loading needs a direct setter. */
    protected static final class Buffer extends EnergyStorage {
        Buffer(int capacity, int maxReceive) {
            super(capacity, maxReceive, 0, 0);
        }

        public void setStored(int value) {
            this.energy = Mth.clamp(value, 0, this.capacity);
        }

        public void consume(int amount) {
            this.energy = Math.max(0, this.energy - amount);
        }

        public void charge(int amount) {
            this.energy = Mth.clamp(this.energy + amount, 0, this.capacity);
        }
    }

    private final Buffer energy;
    private final int receive;
    private final LazyOptional<IEnergyStorage> energyCap;
    protected final ItemStackHandler items = new ItemStackHandler(ITEM_SLOTS) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == SLOT_CHIP) return ModItems.isTurretChip(stack);
            if (slot == SLOT_BATTERY) return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            return isAmmo(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> ammoCap = LazyOptional.of(() -> this.items);

    @Nullable
    protected Entity target;
    protected int targetTimeout;
    protected int cooldown;
    protected int searchTimer;
    protected int syncTimer;
    protected int statusTimer;
    /** Old {@code isOn}: ROR {@code setactive}, default on. Inactive turrets do not fire/drain. */
    protected boolean active = true;
    protected boolean targetPlayers;
    protected boolean targetAnimals;
    protected boolean targetMobs = true;
    protected boolean targetMachines = true;

    public float yaw;
    public float prevYaw;
    public float pitch;
    public float prevPitch;

    protected AbstractTurretBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                        int energyCapacity, int energyReceive) {
        super(type, pos, state);
        this.energy = new Buffer(energyCapacity, energyReceive);
        this.receive = energyReceive;
        this.energyCap = LazyOptional.of(() -> this.energy);
        this.yaw = state.getValue(AbstractTurretBlock.FACING).toYRot();
        this.prevYaw = this.yaw;
    }

    // ------------------------------------------------------------------ subclass stats

    /** Whether {@code stack} is a round this turret can load. */
    public abstract boolean isAmmo(ItemStack stack);

    /** Damage of one round of {@code stack} at the muzzle. */
    public abstract float damageOf(ItemStack stack);

    /** FE spent per shot; zero for turrets that pay by the tick instead. */
    protected int energyPerShot() {
        return 0;
    }

    /** Idle FE drain while powered; the old Chekhov paid 100/tick, the Sentry 5/tick. */
    protected int energyPerTick() {
        return 0;
    }

    /** Detector range in blocks; targets beyond this are dropped. */
    protected abstract double range();

    /** Ticks between shots once aligned. */
    protected abstract int fireDelay();

    /** Muzzle offset from the pivot along the aim direction. */
    protected abstract double barrelLength();

    protected int detectorInterval() {
        return 10;
    }

    /** Old {@code getDecetorGrace}: targets closer than this are ignored (long-range guns). */
    protected double detectorGrace() {
        return 0.0D;
    }

    protected float yawSpeed() {
        return 4.5F;
    }

    protected float pitchSpeed() {
        return 3.0F;
    }

    protected float accuracy() {
        return 15.0F;
    }

    protected float minPitch() {
        return -30.0F;
    }

    protected float maxPitch() {
        return 45.0F;
    }

    /** Called every tick while a target is tracked (barrel spin, charge-up, ...). */
    protected void onAiming() {
    }

    /** Called after a round has been fired; {@code tip} is the muzzle position. */
    protected void onShot(Vec3 tip) {
    }

    /** Client-side tick hook for render animations. */
    protected void clientTick() {
    }

    /** Extra server-side tick logic (magazine reloads, charge-up timers). */
    protected void serverTickExtra() {
    }

    /** Extra NBT written after the base state; overrides must call {@code super}. */
    protected void saveExtra(CompoundTag tag) {
    }

    /** Extra NBT read after the base state; overrides must call {@code super}. */
    protected void loadExtra(CompoundTag tag) {
    }

    /** Client hook after a full BE sync (used by the Sentry's barrel retract flags). */
    protected void clientSync(CompoundTag tag) {
    }

    /** Translation key for the GUI title. */
    protected abstract String containerKey();

    /** Toggle a targeting flag (0 players, 1 animals, 2 mobs, 3 machines), 4 cycles the mode. */
    public abstract void handleButton(int id);

    /** Number of firing modes shown as a fifth GUI toggle; 0 hides the button. */
    public int modeCount() {
        return 0;
    }

    /** Current mode index for the GUI tint. */
    public int mode() {
        return 0;
    }

    /** Translation key of the current mode, shown as the fifth toggle's tooltip. */
    public String modeKey() {
        return "tooltip.hbm1201machine.turret.mode." + mode();
    }

    public abstract AbstractContainerMenu createMenu(int id, Inventory inventory, Player player);

    // ------------------------------------------------------------------ radar

    @Override
    public boolean sendCommandEntity(Entity entity) {
        if (this.level == null || entity == null || entity.level() != this.level) return false;
        this.target = entity;
        this.targetTimeout = 80;
        return true;
    }

    @Override
    public boolean sendCommandPosition(int x, int y, int z) {
        return false;
    }

    public boolean hasTarget() {
        return this.target != null && this.target.isAlive();
    }

    public Entity targetEntity() {
        return this.target;
    }

    // ------------------------------------------------------------------ tick

    public void tick() {
        if (this.level == null) return;
        if (this.level.isClientSide) {
            clientTick();
            return;
        }

        if (this.cooldown > 0) this.cooldown--;
        if (this.targetTimeout > 0) this.targetTimeout--;

        int oldEnergy = this.energy.getEnergyStored();
        int oldAmmo = ammoCount();
        float oldYaw = this.yaw;
        float oldPitch = this.pitch;

        if (!this.active) {
            // Old isOn() == false: no target, no firing, no idle drain.
            this.target = null;
        } else {
            if (this.target != null) {
                if (!validTarget(this.target)) {
                    this.target = null;
                } else if (this.targetTimeout <= 0) {
                    // Re-verify line of sight once per second. The old code dropped the target
                    // when the timer ran out and paid a full detector sweep to get it back.
                    if (hasLineOfSight(this.target.getEyePosition())) {
                        this.targetTimeout = 20;
                    } else {
                        this.target = null;
                    }
                }
            }
            if (this.target == null && --this.searchTimer <= 0) {
                this.searchTimer = detectorInterval();
                this.target = seekTarget();
                if (this.target != null) this.targetTimeout = 20;
            }

            if (this.target != null) {
                Vec3 aim = this.target.getEyePosition();
                aimTarget(aim);
                if (aligned(aim) && this.cooldown <= 0 && hasPower() && readyToFire()) {
                    shoot(aim);
                }
                onAiming();
            }

            // Turrets pay an idle drain while powered (old Sentry: 5 FE/tick).
            if (energyPerTick() > 0) {
                this.energy.consume(energyPerTick());
            }
        }
        chargeFromBattery();
        if (this.active) {
            serverTickExtra();
        }

        if (++this.syncTimer >= 2) {
            this.syncTimer = 0;
            if (oldYaw != this.yaw || oldPitch != this.pitch
                || oldEnergy != this.energy.getEnergyStored() || oldAmmo != ammoCount()) {
                sync();
            }
        }
        // Energy arrives through the capability outside this tick, so a periodic status sync is
        // needed for the GUI even when nothing changed during this tick.
        if (++this.statusTimer >= 20) {
            this.statusTimer = 0;
            sync();
        }
    }

    protected boolean hasPower() {
        return this.energy.getEnergyStored() >= Math.max(energyPerTick(), energyPerShot());
    }

    /** Old battery slot 10: keeps the buffer topped up from an energy-capable item. */
    private void chargeFromBattery() {
        ItemStack battery = this.items.getStackInSlot(SLOT_BATTERY);
        if (battery.isEmpty()) return;
        int room = energyCapacity() - this.energy.getEnergyStored();
        if (room <= 0) return;
        int draw = Math.min(energyReceive(), room);
        battery.getCapability(ForgeCapabilities.ENERGY).ifPresent(storage -> {
            int got = storage.extractEnergy(draw, false);
            if (got > 0) {
                this.energy.charge(got);
                this.setChanged();
            }
        });
    }

    protected boolean validTarget(Entity entity) {
        Vec3 pivot = turretPos();
        double distanceSq = entity.distanceToSqr(pivot);
        return entity.isAlive() && entity.level() == this.level
            && distanceSq <= range() * range()
            && distanceSq >= detectorGrace() * detectorGrace();
    }

    /** LOS checks per sweep; a wall of targets would otherwise pay one long ray cast each. */
    private static final int MAX_LOS_CHECKS = 8;

    @Nullable
    protected Entity seekTarget() {
        Vec3 pivot = turretPos();
        double rangeSq = range() * range();
        List<String> allowed = whitelist();
        List<Entity> candidates = new java.util.ArrayList<>();
        if (range() > 64.0D && this.level instanceof ServerLevel server) {
            // A 250-block box covers 32,768 chunk sections and the Arty paid that sweep every
            // detector interval. Iterating the loaded entity list instead costs one pass over
            // the entities that actually exist.
            for (Entity candidate : server.getAllEntities()) {
                if (candidate.level() == this.level && candidate.distanceToSqr(pivot) <= rangeSq
                    && acceptableTarget(candidate, allowed)) {
                    candidates.add(candidate);
                }
            }
        } else {
            AABB box = new AABB(this.worldPosition).inflate(range() + 2.0D);
            for (Entity candidate : this.level.getEntitiesOfClass(Entity.class, box)) {
                if (candidate.distanceToSqr(pivot) <= rangeSq
                    && acceptableTarget(candidate, allowed)) {
                    candidates.add(candidate);
                }
            }
        }
        candidates.sort((a, b) -> Double.compare(a.distanceToSqr(pivot), b.distanceToSqr(pivot)));
        int checks = 0;
        for (Entity candidate : candidates) {
            if (++checks > MAX_LOS_CHECKS) break;
            if (hasLineOfSight(candidate.getEyePosition())) return candidate;
        }
        return null;
    }

    /** Old {@code entityAcceptableTarget}: category flags decide whether an entity is fair game. */
    protected boolean acceptableTarget(Entity entity) {
        return acceptableTarget(entity, whitelist());
    }

    private boolean acceptableTarget(Entity entity, @Nullable List<String> allowed) {
        if (!entity.isAlive()) return false;
        double grace = detectorGrace();
        if (grace > 0.0D && entity.distanceToSqr(turretPos()) < grace * grace) return false;
        // The AI chip whitelists player names and custom-named entities.
        if (allowed != null && !allowed.isEmpty()) {
            String name = null;
            if (entity instanceof Player player) {
                name = player.getGameProfile().getName();
            } else if (entity instanceof net.minecraft.world.entity.LivingEntity living
                && living.hasCustomName()) {
                name = living.getCustomName().getString();
            }
            if (name != null && allowed.contains(name)) return false;
        }
        if (entity instanceof Player player) {
            return this.targetPlayers && !player.isCreative() && !player.isSpectator();
        }
        if (entity instanceof Monster) return this.targetMobs;
        if (entity instanceof Animal) return this.targetAnimals;
        if (entity instanceof Mob) return this.targetMobs;
        if (entity instanceof EntityMissilePrebuilt) return this.targetMachines;
        return false;
    }

    protected boolean hasLineOfSight(Vec3 aim) {
        Vec3 from = turretPos();
        BlockHitResult hit = this.level.clip(new ClipContext(from, aim,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
        return hit.getType() == HitResult.Type.MISS
            || hit.getLocation().distanceToSqr(from) >= aim.distanceToSqr(from) - 0.5D;
    }

    protected void aimTarget(Vec3 aim) {
        Vec3 from = turretPos();
        double dx = aim.x - from.x;
        double dy = aim.y - from.y;
        double dz = aim.z - from.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float desiredYaw = (float) (Math.toDegrees(Math.atan2(-dz, dx)) + 90.0D);
        float desiredPitch = (float) Math.toDegrees(Math.atan2(dy, horizontal));
        desiredPitch = Mth.clamp(desiredPitch, minPitch(), maxPitch());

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
        this.pitch = Mth.clamp(this.pitch, minPitch(), maxPitch());
    }

    protected boolean aligned(Vec3 aim) {
        Vec3 from = turretPos();
        double dx = aim.x - from.x;
        double dy = aim.y - from.y;
        double dz = aim.z - from.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float desiredYaw = (float) (Math.toDegrees(Math.atan2(-dz, dx)) + 90.0D);
        float desiredPitch = (float) Math.toDegrees(Math.atan2(dy, horizontal));
        return Math.abs(Mth.wrapDegrees(desiredYaw - this.yaw)) <= accuracy()
            && Math.abs(desiredPitch - this.pitch) <= accuracy();
    }

    protected Vec3 turretPos() {
        return new Vec3(this.worldPosition.getX() + 0.5D,
            this.worldPosition.getY() + 1.5D, this.worldPosition.getZ() + 0.5D);
    }

    protected Vec3 aimDirection() {
        double yawRad = Math.toRadians(this.yaw - 90.0D);
        double pitchRad = Math.toRadians(this.pitch);
        double horizontal = Math.cos(pitchRad);
        return new Vec3(horizontal * Math.cos(yawRad), Math.sin(pitchRad),
            -horizontal * Math.sin(yawRad));
    }

    protected int firstAmmoSlot() {
        for (int i = SLOT_AMMO_START; i < SLOT_AMMO_START + AMMO_SLOTS; i++) {
            if (!this.items.getStackInSlot(i).isEmpty()) return i;
        }
        return -1;
    }

    /** Whether the turret has something to fire (an ammo round by default). */
    protected boolean readyToFire() {
        return firstAmmoSlot() >= 0;
    }

    /**
     * Spends one shot's worth of fuel and returns the damage, or a negative value to abort.
     * The default consumes one ammo item; fluid turrets (Fritz) drain their tank instead.
     */
    protected float consumeShot() {
        int slot = firstAmmoSlot();
        if (slot < 0) return -1.0F;
        ItemStack round = this.items.getStackInSlot(slot);
        float damage = damageOf(round);
        this.items.extractItem(slot, 1, false);
        return damage;
    }

    /** Consumes a shot, applies damage down the barrel and calls {@link #onShot}. */
    protected void shoot(Vec3 aim) {
        float damage = consumeShot();
        if (damage < 0.0F) return;
        this.cooldown = Math.max(1, fireDelay());
        this.energy.consume(energyPerShot());
        this.setChanged();

        Vec3 from = turretPos();
        Vec3 tip = from.add(aimDirection().scale(barrelLength()));
        Vec3 direction = aim.subtract(tip);
        double distance = direction.length();
        if (distance > 1.0E-4D) {
            direction = direction.scale(1.0D / distance);
            Vec3 end = tip.add(direction.scale(distance + 1.0D));
            BlockHitResult hit = this.level.clip(new ClipContext(tip, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
            boolean clear = hit.getType() == HitResult.Type.MISS
                || hit.getLocation().distanceToSqr(tip) >= distance * distance;
            if (clear && this.target != null && damage > 0.0F) {
                // Old turrets fire bullet entities that ignore the 10-tick hurt cooldown; without
                // this a continuous weapon like the Fritz deals one tenth of its damage.
                this.target.invulnerableTime = 0;
                this.target.hurt(this.level.damageSources().generic(), damage);
            }
        }
        onShot(tip);
    }

    public void sync() {
        if (!(this.level instanceof ServerLevel server)) return;
        ClientboundBlockEntityDataPacket packet = ClientboundBlockEntityDataPacket.create(this);
        double x = this.worldPosition.getX() + 0.5D;
        double y = this.worldPosition.getY() + 0.5D;
        double z = this.worldPosition.getZ() + 0.5D;
        for (ServerPlayer player : server.players()) {
            if (player.distanceToSqr(x, y, z) < 128.0D * 128.0D) {
                player.connection.send(packet);
            }
        }
    }

    // ------------------------------------------------------------------ items/energy

    public IItemHandler ammoHandler() {
        return this.items;
    }

    public ItemStack insertAmmo(ItemStack held) {
        ItemStack remainder = held;
        for (int i = SLOT_AMMO_START; i < SLOT_AMMO_START + AMMO_SLOTS && !remainder.isEmpty(); i++) {
            remainder = this.items.insertItem(i, remainder, false);
        }
        this.setChanged();
        return remainder;
    }

    public int ammoCount() {
        int count = 0;
        for (int i = SLOT_AMMO_START; i < SLOT_AMMO_START + AMMO_SLOTS; i++) {
            count += this.items.getStackInSlot(i).getCount();
        }
        return count;
    }

    /** Names on the AI chip, or {@code null} when no chip is installed. */
    @Nullable
    public java.util.List<String> whitelist() {
        ItemStack chip = this.items.getStackInSlot(SLOT_CHIP);
        if (!ModItems.isTurretChip(chip)) return null;
        return org.ffp.hbm1201machine.common.item.ItemTurretChip.getNames(chip);
    }

    public int energy() {
        return this.energy.getEnergyStored();
    }

    public int energyCapacity() {
        return this.energy.getMaxEnergyStored();
    }

    public int energyReceive() {
        return this.receive;
    }

    public int flags() {
        return (this.targetPlayers ? 1 : 0)
            | (this.targetAnimals ? 2 : 0)
            | (this.targetMobs ? 4 : 0)
            | (this.targetMachines ? 8 : 0);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(containerKey());
    }

    // ------------------------------------------------------------------ ROR

    @Override
    public String[] getFunctionInfo() {
        String fun = IRORInfo.PREFIX_FUNCTION;
        String sep = IRORInteractive.NAME_SEPARATOR;
        String val = IRORInfo.PREFIX_VALUE;
        return new String[] {
            fun + "setactive" + sep + "active (0 or 1)",
            fun + "targetplayers" + sep + "enabled (0 or 1)",
            fun + "targetanimals" + sep + "enabled (0 or 1)",
            fun + "targetmobs" + sep + "enabled (0 or 1)",
            fun + "targetmachines" + sep + "enabled (0 or 1)",
            fun + "addwhitelist" + sep + "name",
            fun + "removewhitelist" + sep + "name",
            val + "active",
            val + "energy",
            val + "ammo",
            val + "target",
            val + "yaw",
            val + "pitch",
            val + "mode"
        };
    }

    /**
     * Read-only ROR values for gauges. The old turret base only exposed functions; these values
     * are an extension that keeps the same {@code VAL:} protocol.
     */
    @Override
    public @Nullable String provideRORValue(String name) {
        String val = IRORInfo.PREFIX_VALUE;
        if ((val + "active").equals(name)) return this.active ? "1" : "0";
        if ((val + "energy").equals(name)) return Integer.toString(this.energy.getEnergyStored());
        if ((val + "ammo").equals(name)) return Integer.toString(ammoCount());
        if ((val + "target").equals(name)) return this.target != null ? "1" : "0";
        if ((val + "yaw").equals(name)) return Integer.toString(Math.round(this.yaw));
        if ((val + "pitch").equals(name)) return Integer.toString(Math.round(this.pitch));
        if ((val + "mode").equals(name)) return Integer.toString(mode());
        return null;
    }

    /** Old {@code TileEntityTurretBaseNT.runRORFunction}: every function takes one parameter. */
    @Override
    public @Nullable String runRORFunction(String name, String[] params) {
        if (params.length == 0) return null;
        String fun = IRORInfo.PREFIX_FUNCTION;
        if ((fun + "setactive").equals(name)) {
            this.active = IRORInteractive.parseInt(params[0], 0, 1) == 1;
        } else if ((fun + "targetplayers").equals(name)) {
            this.targetPlayers = IRORInteractive.parseInt(params[0], 0, 1) == 1;
        } else if ((fun + "targetanimals").equals(name)) {
            this.targetAnimals = IRORInteractive.parseInt(params[0], 0, 1) == 1;
        } else if ((fun + "targetmobs").equals(name)) {
            this.targetMobs = IRORInteractive.parseInt(params[0], 0, 1) == 1;
        } else if ((fun + "targetmachines").equals(name)) {
            this.targetMachines = IRORInteractive.parseInt(params[0], 0, 1) == 1;
        } else if ((fun + "addwhitelist").equals(name)) {
            editWhitelist(params[0], true);
        } else if ((fun + "removewhitelist").equals(name)) {
            editWhitelist(params[0], false);
        } else {
            return null;
        }
        this.setChanged();
        sync();
        return null;
    }

    private void editWhitelist(String name, boolean add) {
        ItemStack chip = this.items.getStackInSlot(SLOT_CHIP);
        if (!ModItems.isTurretChip(chip)) return;
        if (add) {
            org.ffp.hbm1201machine.common.item.ItemTurretChip.addName(chip, name);
        } else {
            org.ffp.hbm1201machine.common.item.ItemTurretChip.removeName(chip, name);
        }
        this.items.setStackInSlot(SLOT_CHIP, chip);
    }

    /** Dev-only probe text. */
    public String debug() {
        return "target=" + (this.target == null ? "null"
                : this.target.getType() + "@" + this.target.blockPosition().toShortString())
            + " energy=" + this.energy.getEnergyStored()
            + " ammo=" + ammoCount()
            + " yaw=" + this.yaw + " pitch=" + this.pitch
            + " search=" + this.searchTimer + " active=" + this.active;
    }

    public void dropContents() {
        if (this.level == null) return;
        for (int i = 0; i < this.items.getSlots(); i++) {
            ItemStack stack = this.items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Block.popResource(this.level, this.worldPosition, stack);
                this.items.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY) return this.energyCap.cast();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return this.ammoCap.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.energyCap.invalidate();
        this.ammoCap.invalidate();
    }

    // ------------------------------------------------------------------ sync/nbt

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag);
        return tag;
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("ammo", this.items.serializeNBT());
        tag.putInt("energy", this.energy.getEnergyStored());
        tag.putFloat("yaw", this.yaw);
        tag.putFloat("pitch", this.pitch);
        tag.putBoolean("active", this.active);
        tag.putBoolean("targetPlayers", this.targetPlayers);
        tag.putBoolean("targetAnimals", this.targetAnimals);
        tag.putBoolean("targetMobs", this.targetMobs);
        tag.putBoolean("targetMachines", this.targetMachines);
        saveExtra(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        // Read into the fixed 11-slot handler; ItemStackHandler.deserializeNBT would shrink it.
        // Older saves (and /data merge on the old layout) used a 1- or 9-slot tag whose index 0
        // was the first ammo slot; those are shifted by one to make room for the AI chip.
        for (int i = 0; i < this.items.getSlots(); i++) {
            this.items.setStackInSlot(i, ItemStack.EMPTY);
        }
        if (tag.contains("ammo")) {
            CompoundTag inventory = tag.getCompound("ammo");
            int storedSize = inventory.getInt("Size");
            int shift = storedSize > 0 && storedSize < ITEM_SLOTS ? 1 : 0;
            net.minecraft.nbt.ListTag entries = inventory
                .getList("Items", CompoundTag.TAG_COMPOUND);
            for (int i = 0; i < entries.size(); i++) {
                CompoundTag entry = entries.getCompound(i);
                int slot = (entry.getByte("Slot") & 0xFF) + shift;
                if (slot < this.items.getSlots()) {
                    this.items.setStackInSlot(slot, ItemStack.of(entry));
                }
            }
        }
        this.energy.setStored(tag.getInt("energy"));
        this.prevYaw = this.yaw;
        this.prevPitch = this.pitch;
        this.yaw = tag.getFloat("yaw");
        this.pitch = tag.getFloat("pitch");
        this.active = !tag.contains("active") || tag.getBoolean("active");
        this.targetPlayers = tag.getBoolean("targetPlayers");
        this.targetAnimals = tag.getBoolean("targetAnimals");
        this.targetMobs = !tag.contains("targetMobs") || tag.getBoolean("targetMobs");
        this.targetMachines = tag.getBoolean("targetMachines");
        loadExtra(tag);
        if (this.level != null && this.level.isClientSide) {
            clientSync(tag);
        }
    }
}
