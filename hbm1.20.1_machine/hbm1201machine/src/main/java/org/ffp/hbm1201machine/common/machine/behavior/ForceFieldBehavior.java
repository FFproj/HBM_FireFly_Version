package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.menu.ForceFieldMenu;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code TileEntityForceField} (CMD-309):
 * <ul>
 *   <li>1M FE buffer; while on it drains {@code 1000 + radiusStacks*500 + healthStacks*250} FE/t
 *       and maintains a spherical field of {@code 16 + radiusStacks*16} blocks and
 *       {@code 100 + healthStacks*50} HP;</li>
 *   <li>entities (except players) that cross the field boundary are pushed back; the impact
 *       removes {@code mass * speed * 50} field HP and plays the spark sound;</li>
 *   <li>field HP regenerates when the 100 + radius tick cooldown has elapsed; at 0 HP the field
 *       collapses and the machine cools down;</li>
 *   <li>the top ring spins and the field sphere is drawn client-side (see
 *       {@code ForceFieldOverlayRenderer}).</li>
 * </ul>
 * Old config values (baseRadius 16, radUpgrade 16, shUpgrade 50, baseCon 1000, radCon 500,
 * shCon 250, maxPower 1M) are kept as constants.
 */
public final class ForceFieldBehavior implements MachineBehavior, MachineRenderStateSource,
    StatusLineProvider {

    public static final String MACHINE = "machine_forcefield";
    public static final int SLOT_COUNT = 3;
    public static final int BATTERY = 0;
    public static final int RADIUS_UPGRADE = 1;
    public static final int HEALTH_UPGRADE = 2;

    public static final long CAPACITY = 1_000_000L;
    public static final int BASE_RADIUS = 16;
    public static final int RADIUS_PER_UPGRADE = 16;
    public static final int BASE_HEALTH = 100;
    public static final int HEALTH_PER_UPGRADE = 50;
    public static final int BASE_CONSUMPTION = 1_000;
    public static final int RADIUS_CONSUMPTION = 500;
    public static final int HEALTH_CONSUMPTION = 250;
    /** Old fields were config-driven; the port keeps the defaults. */
    public static final double COOLDOWN_MODIFIER = 1.0D;
    public static final double HEALTH_REGEN_MODIFIER = 1.0D;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case BATTERY -> stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
                case RADIUS_UPGRADE -> isUpgrade(stack, "upgrade_radius");
                case HEALTH_UPGRADE -> isUpgrade(stack, "upgrade_health");
                default -> false;
            };
        }
    };

    private int health = BASE_HEALTH;
    private int maxHealth = BASE_HEALTH;
    private int cooldown;
    private int blink;
    private float radius = BASE_RADIUS;
    private boolean on;
    private int color = 0x00FF00;
    private int consumption = BASE_CONSUMPTION;
    private int syncTicks;

    private final List<Entity> outside = new ArrayList<>();
    private final List<Entity> inside = new ArrayList<>();

    private static boolean isUpgrade(ItemStack stack, String id) {
        var item = ModItems.LEGACY_UPGRADE_ITEMS.get(id);
        return item != null && stack.is(item.get());
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        int radiusStacks = countUpgrades(RADIUS_UPGRADE);
        int healthStacks = countUpgrades(HEALTH_UPGRADE);
        radius = BASE_RADIUS + radiusStacks * RADIUS_PER_UPGRADE;
        maxHealth = BASE_HEALTH + healthStacks * HEALTH_PER_UPGRADE;
        consumption = BASE_CONSUMPTION + radiusStacks * RADIUS_CONSUMPTION
            + healthStacks * HEALTH_CONSUMPTION;

        // Old Library.chargeTEFromItems: the battery slot tops the buffer up each tick.
        ItemStack battery = inventory.getStackInSlot(BATTERY);
        if (!battery.isEmpty()) {
            battery.getCapability(ForgeCapabilities.ENERGY).ifPresent(energy -> {
                int stored = energy.getEnergyStored();
                int room = (int) Math.min(Integer.MAX_VALUE, CAPACITY - be.getEnergyStoredLong());
                int moved = Math.min(stored, Math.min(room, 10_000));
                if (moved > 0 && energy.extractEnergy(moved, true) == moved) {
                    energy.extractEnergy(moved, false);
                    be.receiveEnergyLong(moved);
                }
            });
        }

        if (blink > 0) {
            blink--;
            color = 0xFF0000;
        } else {
            color = 0x00FF00;
        }

        if (cooldown > 0) {
            cooldown--;
        } else if (health < maxHealth) {
            health = Math.min(maxHealth,
                health + (int) ((maxHealth / 100) * HEALTH_REGEN_MODIFIER));
        }

        if (on && cooldown == 0 && health > 0 && be.getEnergyStoredLong() >= consumption) {
            doField(be, level);
            be.extractEnergyLong(consumption);
        } else {
            outside.clear();
            inside.clear();
        }

        if (++syncTicks >= 5) {
            syncTicks = 0;
            var state = level.getBlockState(be.getBlockPos());
            level.sendBlockUpdated(be.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
    }

    private int countUpgrades(int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        return stack.isEmpty() ? 0 : stack.getCount();
    }

    private void doField(MachineHost be, Level level) {
        List<Entity> oldOutside = new ArrayList<>(outside);
        List<Entity> oldInside = new ArrayList<>(inside);
        outside.clear();
        inside.clear();

        BlockPos pos = be.getBlockPos();
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 0.5D;
        double cz = pos.getZ() + 0.5D;
        double reach = radius + 25.0D;
        AABB area = new AABB(cx - reach, cy - reach, cz - reach, cx + reach, cy + reach,
            cz + reach);

        for (Entity entity : level.getEntities(null, area)) {
            if (entity instanceof Player) continue;
            double dx = cx - entity.getX();
            double dy = cy - entity.getY();
            double dz = cz - entity.getZ();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            boolean out = distance > radius;

            if (!oldOutside.contains(entity) && !oldInside.contains(entity)) {
                (out ? outside : inside).add(entity);
                continue;
            }
            if (oldOutside.contains(entity) && !out) {
                push(be, level, entity, dx, dy, dz, radius + 1.0D, false);
                outside.add(entity);
            } else if (oldInside.contains(entity) && out) {
                push(be, level, entity, dx, dy, dz, radius - 1.0D, true);
                inside.add(entity);
            } else {
                (out ? outside : inside).add(entity);
            }
        }
    }

    private void push(MachineHost be, Level level, Entity entity, double dx, double dy, double dz,
                      double distance, boolean pushedInside) {
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-6D) return;
        // Outward unit vector (dx/dy/dz point from the entity to the field centre).
        double nx = -dx / length;
        double ny = -dy / length;
        double nz = -dz / length;
        BlockPos pos = be.getBlockPos();
        entity.setPos(pos.getX() + 0.5D + nx * distance,
            pos.getY() + 0.5D + ny * distance,
            pos.getZ() + 0.5D + nz * distance);

        Vec3 motion = entity.getDeltaMovement();
        double speed = Math.sqrt(motion.x * motion.x + motion.y * motion.y
            + motion.z * motion.z);
        if (speed < 1.0E-6D) {
            speed = Math.sqrt((entity.getX() - entity.xOld) * (entity.getX() - entity.xOld)
                + (entity.getY() - entity.yOld) * (entity.getY() - entity.yOld)
                + (entity.getZ() - entity.zOld) * (entity.getZ() - entity.zOld));
        }
        double sign = pushedInside ? -1.0D : 1.0D;
        entity.setDeltaMovement(nx * speed * sign, ny * speed * sign, nz * speed * sign);

        double mass = entity.getBbHeight() * entity.getBbWidth() * entity.getBbWidth();
        damage((int) (mass * speed * 50));
        level.playSound(null, entity.blockPosition(), ModSounds.WEAPON_SPARK_SHOOT.get(),
            SoundSource.PLAYERS, 2.5F, 1.0F);
    }

    private void damage(int amount) {
        health -= amount;
        if (amount >= maxHealth / 250) blink = 5;
        if (health <= 0) {
            health = 0;
            cooldown = (int) (100 + radius * COOLDOWN_MODIFIER);
        }
    }

    // ------------------------------------------------------------------ menu

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new ForceFieldMenu(windowId, inventory, be, this);
    }

    // ------------------------------------------------------------------ state

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tag.putInt("health", health);
        tag.putInt("maxHealth", maxHealth);
        tag.putInt("cooldown", cooldown);
        tag.putInt("blink", blink);
        tag.putFloat("radius", radius);
        tag.putBoolean("isOn", on);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
        if (inventory.getSlots() != SLOT_COUNT) inventory.setSize(SLOT_COUNT);
        health = tag.getInt("health");
        maxHealth = tag.contains("maxHealth") ? tag.getInt("maxHealth") : BASE_HEALTH;
        cooldown = tag.getInt("cooldown");
        blink = tag.getInt("blink");
        radius = tag.contains("radius") ? tag.getFloat("radius") : BASE_RADIUS;
        on = tag.getBoolean("isOn");
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int health() { return health; }
    public int maxHealth() { return maxHealth; }
    public int cooldown() { return cooldown; }
    public int blink() { return blink; }
    public float radius() { return radius; }
    public boolean on() { return on; }
    public int color() { return color; }
    public int consumption() { return consumption; }

    public void setOn(boolean on) {
        this.on = on;
    }

    public boolean fieldActive(MachineHost be) {
        return on && cooldown == 0 && health > 0
            && be.getEnergyStoredLong() >= consumption;
    }

    @Override
    public boolean renderWorking() {
        return on && cooldown == 0 && health > 0;
    }

    @Override
    public int renderProgress() { return 0; }

    @Override
    public int renderDuration() { return 0; }

    @Override
    public int[] renderAux() {
        return new int[]{blink, health, maxHealth};
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable("status.hbm1201machine.machine_forcefield.line",
            host.getEnergyStoredLong(), CAPACITY, health, maxHealth,
            on ? "ON" : "OFF", (int) radius).getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(on ? MachineStatus.WORKING : MachineStatus.IDLE,
            Component.translatable("status.hbm1201machine.machine_forcefield.name"));
    }
}
