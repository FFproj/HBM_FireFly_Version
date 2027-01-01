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
import org.ffp.hbm1201machine.common.entity.EntityTurretShell;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.TurretJeremyMenu;
import org.ffp.hbm1201machine.common.turret.AbstractTurretBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityTurretJeremy}: the 2x2 240mm artillery turret. Reference numbers: 10,000 FE,
 * 100 FE/tick, 80-block detector, 45 deg depression / 30 deg elevation, 4.25-block barrel, a shell
 * every 40 ticks and a 20-tick breech reload. Shells: stock/explosive 10-block blast, APFSDS
 * penetrating (no blast), W9 small nuclear blast (smooth damage, radiation, muke cloud).
 */
public class TurretJeremyBlockEntity extends AbstractTurretBlockEntity {

    public static final int ENERGY_CAPACITY = 10_000;
    public static final int ENERGY_RECEIVE = 1_000;
    public static final int ENERGY_PER_TICK = 100;
    public static final double RANGE = 80.0D;
    public static final float MIN_PITCH = -45.0F;
    public static final float MAX_PITCH = 30.0F;
    public static final int FIRE_DELAY = 40;
    private static final double BARREL_LENGTH = 4.25D;
    private static final int RELOAD_TIME = 20;

    private int reload;
    @Nullable
    private ItemStack lastShell;

    public TurretJeremyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TURRET_JEREMY.get(), pos, state, ENERGY_CAPACITY, ENERGY_RECEIVE);
    }

    // ------------------------------------------------------------------ stats

    @Override
    public boolean isAmmo(ItemStack stack) {
        return ModItems.isShellAmmo(stack);
    }

    @Override
    public float damageOf(ItemStack stack) {
        return ModItems.shellDamage(stack);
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

    @Override
    protected float consumeShot() {
        int slot = firstAmmoSlot();
        if (slot < 0) return -1.0F;
        this.lastShell = this.items.getStackInSlot(slot).copy();
        this.items.extractItem(slot, 1, false);
        this.setChanged();
        // The shell entity applies the damage and the explosion itself.
        return 0.0F;
    }

    @Override
    protected void onShot(Vec3 tip) {
        if (!(this.level instanceof ServerLevel server) || this.lastShell == null) return;
        EntityTurretShell shell = ModEntities.TURRET_SHELL.get().create(server);
        if (shell != null) {
            shell.setPos(tip.x, tip.y, tip.z);
            shell.setup(null, aimDirection(), ModItems.shellDamage(this.lastShell),
                ModItems.shellRadius(this.lastShell), 4.0D,
                ModItems.shellBreaksBlocks(this.lastShell));
            if (ModItems.shellIsNuke(this.lastShell)) {
                shell.setNuke(true);
            }
            server.addFreshEntity(shell);
        }
        // Old CasingEjector: Jeremy ejects its 240mm bottleneck case after each shot.
        server.sendParticles(ModParticles.TURRET_CASING_240.get(), tip.x, tip.y, tip.z,
            1, 0.06D, 0.1D, 0.06D, 0.04D);
        server.playSound(null, this.worldPosition, ModSounds.TURRET_JEREMY_FIRE.get(),
            SoundSource.BLOCKS, 4.0F, 1.0F);
        this.reload = RELOAD_TIME;
        this.lastShell = null;
    }

    @Override
    protected void serverTickExtra() {
        if (this.reload > 0) {
            this.reload--;
            if (this.reload == 1 && this.level instanceof ServerLevel server) {
                server.playSound(null, this.worldPosition, ModSounds.TURRET_JEREMY_RELOAD.get(),
                    SoundSource.BLOCKS, 2.0F, 1.0F);
            }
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
        return "container.hbm1201machine.turret_jeremy";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.level != null && !this.level.isClientSide) sync();
        return new TurretJeremyMenu(id, inventory, this);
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
        tag.putInt("reload", this.reload);
    }

    @Override
    protected void loadExtra(CompoundTag tag) {
        this.reload = tag.getInt("reload");
    }
}
