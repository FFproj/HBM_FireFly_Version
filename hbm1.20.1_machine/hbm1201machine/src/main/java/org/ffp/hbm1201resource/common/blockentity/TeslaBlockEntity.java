package org.ffp.hbm1201resource.common.blockentity;

import com.fireflytech.core.api.energy.EnergyStorage64;
import com.fireflytech.core.common.blockentity.EnergyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201resource.common.init.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 1090: old {@code TileEntityTesla}. A 100,000 FE receiver that, every tick it holds at least
 * 5,000 FE, spends 5,000 FE on an arc at everything living within 10 blocks: creepers are
 * charged, ocelots are ignored, obstruction blocks the arc, and other targets take
 * {@code clamp(maxHealth * 0.5, 3, 20) / found.size()} electricity damage. A meteor battery
 * directly underneath keeps it full for free (old {@code meteor_battery} shortcut).
 *
 * <p>1093 adds the client arc targets list (synced through the block-entity update tag) for the
 * OBJ coil renderer. Still not ported: the {@code weapon.tesla} sound (vanilla lightning impact
 * stands in), Tesla-crab healing and Faraday-suit immunity (the port has no armor-mod layer yet).
 * The damage type is {@code hbm1201machine:electricity} with the CE
 * bypasses-armor/effects/no-knockback tags.</p>
 */
public class TeslaBlockEntity extends EnergyBlockEntity {

    public static final long MAX_POWER = 100_000L;
    public static final long ZAP_COST = 5_000L;
    public static final double RANGE = 10.0D;
    public static final double ARC_HEIGHT = 1.75D;

    private static final ResourceKey<DamageType> ELECTRICITY = ResourceKey.create(
        Registries.DAMAGE_TYPE, new ResourceLocation(Hbm1201machine.MODID, "electricity"));

    private final EnergyStorage64 buffer;
    /** Absolute beam endpoints from the last discharge; synced for the arc renderer. */
    private List<Vec3> targets = List.of();

    public TeslaBlockEntity(BlockPos pos, BlockState state) {
        this(createBuffer(), pos, state);
    }

    private static EnergyStorage64 createBuffer() {
        return new EnergyStorage64(MAX_POWER, MAX_POWER, 0L);
    }

    private TeslaBlockEntity(EnergyStorage64 buffer, BlockPos pos, BlockState state) {
        super(ModBlockEntities.TESLA.get(), pos, state, buffer);
        this.buffer = buffer;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  TeslaBlockEntity tesla) {
        if (!(level instanceof ServerLevel server)) return;

        boolean changed = false;
        if (isMeteorBatteryBelow(server, pos)) {
            long missing = MAX_POWER - tesla.buffer.getEnergyStoredLong();
            if (missing > 0) {
                tesla.buffer.addEnergyInternal(missing);
                changed = true;
            }
        }

        List<Vec3> nextTargets = List.of();
        if (tesla.buffer.getEnergyStoredLong() >= ZAP_COST) {
            tesla.buffer.consumeEnergyInternal(ZAP_COST);
            nextTargets = zap(server, pos.getX() + 0.5D, pos.getY() + ARC_HEIGHT,
                pos.getZ() + 0.5D, RANGE, null);
            changed = true;
        }
        if (!nextTargets.equals(tesla.targets)) {
            tesla.targets = List.copyOf(nextTargets);
            server.sendBlockUpdated(pos, state, state, 3);
        }

        if (changed) tesla.setChanged();
    }

    /** Absolute beam endpoint list from the last discharge (client renderer input). */
    public List<Vec3> targets() {
        return targets;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeTargets(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readTargets(tag);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<
        net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    private void writeTargets(CompoundTag tag) {
        if (targets.isEmpty()) {
            tag.remove("arcTargets");
            return;
        }
        ListTag list = new ListTag();
        for (Vec3 target : targets) {
            CompoundTag entry = new CompoundTag();
            entry.putDouble("x", target.x);
            entry.putDouble("y", target.y);
            entry.putDouble("z", target.z);
            list.add(entry);
        }
        tag.put("arcTargets", list);
    }

    private void readTargets(CompoundTag tag) {
        ListTag list = tag.getList("arcTargets", 10);
        if (list.isEmpty()) {
            targets = List.of();
            return;
        }
        List<Vec3> read = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            read.add(new Vec3(entry.getDouble("x"), entry.getDouble("y"), entry.getDouble("z")));
        }
        targets = List.copyOf(read);
    }

    private static boolean isMeteorBatteryBelow(ServerLevel level, BlockPos pos) {
        var key = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos.below()).getBlock());
        return key != null && key.getNamespace().equals("hbm1201machine")
            && key.getPath().equals("meteor_battery");
    }

    /**
     * 1090/1094: CE {@code TeslaZap.zap} shared by the coil and the back-mounted Tesla mod.
     * Returns the beam endpoints; {@code sourceEntity} is never hit.
     */
    public static List<Vec3> zap(ServerLevel level, double x, double y, double z, double range,
                                 @Nullable Entity sourceEntity) {
        AABB box = new AABB(x - range, y - range, z - range, x + range, y + range, z + range);
        List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, box);
        if (found.isEmpty()) return List.of();

        DamageSource source = new DamageSource(level.registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ELECTRICITY));
        Vec3 origin = new Vec3(x, y, z);
        List<Vec3> beams = new ArrayList<>();

        for (LivingEntity target : found) {
            if (!target.isAlive() || target.isSpectator() || target instanceof Ocelot
                || target == sourceEntity) {
                continue;
            }
            double targetY = target.getY() + target.getBbHeight() / 2.0D;
            double distance = Math.sqrt(Math.pow(target.getX() - x, 2)
                + Math.pow(targetY - y, 2) + Math.pow(target.getZ() - z, 2));
            if (distance > range) continue;
            Vec3 endpoint = new Vec3(target.getX(), targetY, target.getZ());
            if (isObstructed(level, origin, endpoint)) {
                continue;
            }
            beams.add(endpoint);

            if (target instanceof Creeper creeper) {
                chargeCreeper(level, creeper);
                sparks(level, origin, target.getX(), targetY, target.getZ());
                continue;
            }
            if (target instanceof Player player && checkForFaraday(player)) {
                continue; // 1094: full metal/hazmat/cladded armor is a Faraday cage.
            }

            float amount = Mth.clamp(target.getMaxHealth() * 0.5F, 3.0F, 20.0F)
                / Math.max(1, found.size());
            boolean hurt = target.hurt(source, amount);
            if (hurt) {
                level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    ModSounds.WEAPON_TESLA.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            sparks(level, origin, target.getX(), targetY, target.getZ());
        }
        return beams;
    }

    /** Old 1.7 {@code ArmorUtil.checkForFaraday}: all four armor pieces conductive. */
    public static boolean checkForFaraday(Player player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!isFaradayArmor(player.getItemBySlot(slot))) return false;
        }
        return true;
    }

    /** Old {@code ArmorUtil.isFaradayArmor}: metal/hazmat name substring or cladding > 0. */
    public static boolean isFaradayArmor(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id != null) {
            String path = id.getPath().toLowerCase(Locale.ROOT);
            for (String metal : FARADAY_METALS) {
                if (path.contains(metal)) return true;
            }
        }
        return com.fireflytech.core.api.hazard.HazmatRegistry.getCladding(stack) > 0.0D;
    }

    private static final String[] FARADAY_METALS = {
        "chainmail", "iron", "silver", "gold", "platinum", "tin", "lead", "liquidator",
        "schrabidium", "euphemium", "steel", "cmb", "titanium", "alloy", "copper", "bronze",
        "electrum", "t45", "t51", "bj", "starmetal", "hazmat", "rubber", "hev", "ajr", "rpa",
        "spacesuit"
    };

    /**
     * 1.20.1 Creeper has no public powered setter; vanilla lightning sets the flag through
     * {@link Creeper#thunderHit(ServerLevel, LightningBolt)}. Use that public path with a
     * transient bolt entity (not spawned) so the creeper becomes charged exactly as CE did.
     */
    private static void chargeCreeper(ServerLevel level, Creeper creeper) {
        net.minecraft.world.entity.LightningBolt bolt =
            net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(creeper.getX(), creeper.getY(), creeper.getZ());
        creeper.thunderHit(level, bolt);
    }

    private static boolean isObstructed(ServerLevel level, Vec3 from, Vec3 to) {
        // Old 2-arg rayTraceBlocks used OUTLINE shapes, so torches and dust also block the arc.
        return level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE, null)).getType() != HitResult.Type.MISS;
    }

    private static void sparks(ServerLevel level, Vec3 from, double tx, double ty, double tz) {
        for (int i = 1; i <= 6; i++) {
            double t = i / 7.0D;
            double px = from.x + (tx - from.x) * t;
            double py = from.y + (ty - from.y) * t;
            double pz = from.z + (tz - from.z) * t;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 1, 0.08D, 0.08D, 0.08D, 0.02D);
        }
    }
}
