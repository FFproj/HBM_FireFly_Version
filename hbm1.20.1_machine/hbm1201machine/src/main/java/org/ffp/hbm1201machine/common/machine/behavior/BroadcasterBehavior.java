package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.machine.ModDamage;

import java.util.List;

/**
 * Old {@code TileEntityBroadcaster} (Corrupted Broadcaster), kept faithful including its danger:
 * <ul>
 *   <li>every tick, living entities within 25 blocks get 300 ticks of nausea (only when the
 *       current effect has less than 100 ticks left);</li>
 *   <li>entities within 15 blocks take {@code (15 - distance) / 15 * 10} {@code broadcast}
 *       damage per tick — players included, 10 HP/tick at the centre, no off switch, no FE;</li>
 *   <li>the old client-side 25-block {@code broadcast1/2/3} loop is approximated by a server
 *       sound every 40 ticks (the 1.20 volume also sets the audible radius, so 1.5 ≈ 24 blocks
 *       replaces the old volume 25 + range 25 pair).</li>
 * </ul>
 */
public final class BroadcasterBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "broadcaster_pc";
    public static final double NAUSEA_RANGE = 25.0D;
    public static final double DAMAGE_RANGE = 15.0D;
    /** Old loop keep-alive interval. */
    private static final int SOUND_INTERVAL = 40;

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        if (level == null || level.isClientSide) return;

        // Old AudioWrapper looped one of the three variants per block; keep the variant stable
        // per position and stagger the machines so they do not pulse in sync.
        if (level.getGameTime() % SOUND_INTERVAL == Math.floorMod(pos.asLong(), (long) SOUND_INTERVAL)) {
            SoundEvent sound = switch (Math.floorMod(pos.hashCode(), 3)) {
                case 0 -> ModSounds.BROADCAST_1.get();
                case 1 -> ModSounds.BROADCAST_2.get();
                default -> ModSounds.BROADCAST_3.get();
            };
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.5F, 1.0F);
        }

        Vec3 centre = Vec3.atCenterOf(pos);
        AABB area = new AABB(centre, centre).inflate(NAUSEA_RANGE);
        for (Entity entity : level.getEntities(null, area)) {
            if (!(entity instanceof LivingEntity living)) continue;
            double distance = living.position().distanceTo(centre);
            if (distance <= NAUSEA_RANGE) {
                MobEffectInstance confusion = living.getEffect(MobEffects.CONFUSION);
                if (confusion == null || confusion.getDuration() < 100) {
                    living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
                }
            }
            if (distance <= DAMAGE_RANGE) {
                float damage = (float) ((DAMAGE_RANGE - distance) / DAMAGE_RANGE * 10.0D);
                ModDamage.hurt(living, ModDamage.BROADCAST, damage);
            }
        }
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        return List.of(Component.translatable(
            "status.hbm1201machine.broadcaster_pc.danger").getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(MachineStatus.WORKING,
            Component.translatable("status.hbm1201machine.broadcaster_pc.danger"));
    }
}
