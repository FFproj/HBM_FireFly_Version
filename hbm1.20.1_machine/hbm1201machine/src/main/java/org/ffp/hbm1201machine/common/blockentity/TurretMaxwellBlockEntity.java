package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.TurretMaxwellMenu;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModEffects;
import org.ffp.hbm1201resource.common.item.LegacyUpgradeItem;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityTurretMaxwell}: the 2x2 microwave emitter. A 10M FE buffer feeds a
 * continuous beam (10,000 FE/t base, 100,000 FE per damage tick). Machine upgrades in the ammo
 * slots tune it: speed/red +0.25 damage each, effect/green +3 range, power/blue -3,000 FE/t,
 * afterburn/pink sets the target alight. 5G marks players with the death effect (manly model),
 * Screm replaces the kill sound with the old scream.
 */
public class TurretMaxwellBlockEntity extends AbstractTurretBlockEntity {

    public static final int ENERGY_CAPACITY = 10_000_000;
    public static final int ENERGY_RECEIVE = 1_000_000;
    public static final double RANGE = 64.0D;
    public static final float MIN_PITCH = -35.0F;
    public static final float MAX_PITCH = 40.0F;
    public static final int FIRE_DELAY = 1;
    private static final double BARREL_LENGTH = 2.125D;
    private static final double HEIGHT_OFFSET = 2.0D;

    private int red;
    private int green;
    private int blue;
    private int black;
    private int pink;
    private boolean fiveG;
    private boolean screm;
    private int checkTimer;

    /** Client beam counter and the distance to the last beam target. */
    public int beam;
    public double lastDist;

    public TurretMaxwellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_MAXWELL.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
    }

    // ------------------------------------------------------------------ upgrades

    private static boolean isUpgrade(ItemStack stack) {
        return stack.getItem() instanceof LegacyUpgradeItem upgrade
            && switch (upgrade.upgradeType()) {
                case "SPEED", "EFFECT", "POWER", "AFTERBURN", "OVERDRIVE", "5G", "SCREM" -> true;
                default -> false;
            };
    }

    @Override
    public boolean isAmmo(ItemStack stack) {
        return isUpgrade(stack);
    }

    @Override
    public float damageOf(ItemStack stack) {
        return 0.0F;
    }

    @Override
    protected boolean readyToFire() {
        return true;
    }

    private void scanUpgrades() {
        this.red = 0;
        this.green = 0;
        this.blue = 0;
        this.black = 0;
        this.pink = 0;
        this.fiveG = false;
        this.screm = false;
        for (int i = SLOT_AMMO_START; i < SLOT_AMMO_START + AMMO_SLOTS; i++) {
            ItemStack stack = this.items.getStackInSlot(i);
            if (!(stack.getItem() instanceof LegacyUpgradeItem upgrade)) continue;
            int tier = upgrade.tier();
            switch (upgrade.upgradeType()) {
                case "SPEED" -> this.red += tier;
                case "EFFECT" -> this.green += tier;
                case "POWER" -> this.blue += tier;
                case "AFTERBURN" -> this.pink += tier;
                case "OVERDRIVE" -> this.black += tier;
                case "5G" -> this.fiveG = true;
                case "SCREM" -> this.screm = true;
                default -> {
                }
            }
        }
    }

    // ------------------------------------------------------------------ stats

    private int baseConsumption() {
        return this.fiveG ? 10 : Math.max(1, 10_000 - this.blue * 300);
    }

    private int demand() {
        return baseConsumption() * 10;
    }

    @Override
    protected int energyPerShot() {
        return demand();
    }

    @Override
    protected double range() {
        return RANGE + this.green * 3.0D;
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
        return 2.0F;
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
    protected float consumeShot() {
        if (this.target == null) return -1.0F;
        if (this.fiveG && this.target instanceof Player player) {
            // Old 5G branch: no damage, only a 30 minute HbmPotion.death marker, which the client
            // uses to swap the player model for the "manly" one.
            ModEffects.giveDeath(player, 30 * 60 * 20);
            return 0.0F;
        }
        return (this.black * 10 + this.red + 1.0F) * 0.25F;
    }

    @Override
    protected void onShot(Vec3 tip) {
        if (!(this.level instanceof ServerLevel server) || this.target == null) return;
        if (this.pink > 0) this.target.setSecondsOnFire(this.pink * 3);
        this.beam = 5;
        Vec3 pivot = turretPos();
        this.lastDist = Math.sqrt(this.target.distanceToSqr(pivot));
        if (!this.target.isAlive() && this.target instanceof net.minecraft.world.entity.LivingEntity) {
            // Old giblet branch: Screm plays the volume-20 scream, otherwise the zombie woodbreak.
            if (this.screm) {
                server.playSound(null, this.target.blockPosition(), ModSounds.SCREM.get(),
                    SoundSource.BLOCKS, 20.0F, 1.0F);
            } else {
                server.playSound(null, this.target.blockPosition(),
                    SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR,
                    SoundSource.BLOCKS, 2.0F, 0.95F + server.random.nextFloat() * 0.2F);
            }
        }
    }

    @Override
    protected void serverTickExtra() {
        if (--this.checkTimer <= 0) {
            this.checkTimer = 20;
            scanUpgrades();
        }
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
        return "container.hbm1201machine.turret_maxwell";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretMaxwellMenu(id, inventory, this);
    }

    @Override
    protected Vec3 turretPos() {
        return new Vec3(this.worldPosition.getX() + 1.0D,
            this.worldPosition.getY() + HEIGHT_OFFSET, this.worldPosition.getZ() + 1.0D);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(3.0D);
    }

    @Override
    protected void saveExtra(CompoundTag tag) {
        tag.putInt("beam", this.beam);
        tag.putDouble("lastDist", this.lastDist);
    }

    @Override
    protected void loadExtra(CompoundTag tag) {
        this.beam = tag.getInt("beam");
        this.lastDist = tag.getDouble("lastDist");
    }
}
