package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.block.PestControlBlock;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201machine.common.machine.ModDamage;
import org.ffp.hbm1201resource.common.init.ModItems;

import java.util.List;

/**
 * Old {@code TileEntityRadiobox} + {@code Radiobox} (Rosenberg Pest Control Box):
 * <ul>
 *   <li>500,000 FE buffer; while switched on it drains 25,000 FE/t and deals 20
 *       {@code enervation} damage to every {@link Enemy} within 15 blocks (old {@code IMob});
 *       without enough energy the tick does nothing;</li>
 *   <li>right-click toggles the box (old metadata 2..5 off / 6..9 on) and plays
 *       {@code reactorStart} at pitch 1.0 (on) / 0.85 (off);</li>
 *   <li>a {@code battery_spark} in hand is consumed once to enable infinite mode
 *       ({@code upgradePlug}); breaking an infinite box returns the spark.</li>
 * </ul>
 * Old {@code EntityFBI}/{@code EntityFBIDrone} exclusions have no port counterpart.
 */
public final class PestControlBehavior implements MachineBehavior, MachineRenderStateSource,
    StatusLineProvider {

    public static final String MACHINE = "radiobox";
    /** Old {@code maxPower}. */
    public static final long CAPACITY = 500_000L;
    /** Old {@code power -= 25000}. */
    public static final long DRAIN = 25_000L;
    public static final double RANGE = 15.0D;
    public static final float DAMAGE = 20.0F;

    private boolean infinite;
    /** Cached {@code active} state for the render-state packet (serverTick runs first). */
    private boolean active;

    @Override
    public void onLoad(MachineHost be) {
        active = isActive(be);
    }

    @Override
    public void serverTick(MachineHost be) {
        active = isActive(be);
        if (!active) return;
        if (!infinite) {
            if (be.getEnergyStoredLong() < DRAIN) return;
            be.extractEnergyLong(DRAIN);
        }
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        // Old getEntitiesWithinAABB built the box from the block corner, not the centre.
        AABB area = new AABB(pos.getX() - RANGE, pos.getY() - RANGE, pos.getZ() - RANGE,
            pos.getX() + RANGE, pos.getY() + RANGE, pos.getZ() + RANGE);
        for (Entity entity : level.getEntities(null, area)) {
            if (entity instanceof Enemy) {
                ModDamage.hurt(entity, ModDamage.ENERVATION, DAMAGE);
            }
        }
    }

    @Override
    public boolean onUse(MachineHost be, Player player, InteractionHand hand, Direction side) {
        if (player.isShiftKeyDown()) return false;
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        ItemStack held = player.getItemInHand(hand);
        Item spark = ModItems.LEGACY_M5_ITEMS.get("battery_spark").get();
        if (!infinite && held.is(spark)) {
            held.shrink(1); // old Radiobox decrements the held stack in every game mode
            infinite = true;
            be.setChanged();
            level.playSound(null, pos, ModSounds.UPGRADE_PLUG.get(), SoundSource.PLAYERS,
                1.5F, 1.0F);
            return true;
        }
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(PestControlBlock.ACTIVE)) {
            boolean next = !state.getValue(PestControlBlock.ACTIVE);
            level.setBlock(pos, state.setValue(PestControlBlock.ACTIVE, next), Block.UPDATE_ALL);
            active = next;
            // Old playSoundEffect used the block corner; 1.20 does not expose that variant.
            level.playSound(null, pos, ModSounds.REACTOR_START.get(), SoundSource.BLOCKS,
                1.0F, next ? 1.0F : 0.85F);
        }
        return true;
    }

    public boolean infinite() {
        return infinite;
    }

    private static boolean isActive(MachineHost be) {
        BlockState state = be.getLevel().getBlockState(be.getBlockPos());
        return state.hasProperty(PestControlBlock.ACTIVE)
            && state.getValue(PestControlBlock.ACTIVE);
    }

    @Override
    public void save(net.minecraft.nbt.CompoundTag tag, MachineHost be) {
        tag.putBoolean("infinite", infinite);
    }

    @Override
    public void load(net.minecraft.nbt.CompoundTag tag, MachineHost be) {
        infinite = tag.getBoolean("infinite");
    }

    @Override
    public boolean renderWorking() {
        return active;
    }

    @Override
    public int renderProgress() {
        return 0;
    }

    @Override
    public int renderDuration() {
        return 0;
    }

    @Override
    public List<String> statusLines(MachineHost host) {
        String key;
        if (!isActive(host)) key = "status.hbm1201machine.radiobox.off";
        else if (infinite) key = "status.hbm1201machine.radiobox.infinite";
        else if (host.getEnergyStoredLong() < DRAIN) key = "status.hbm1201machine.radiobox.no_power";
        else key = "status.hbm1201machine.radiobox.on";
        return List.of(Component.translatable(key).getString());
    }

    @Override
    public MachineStatusLine statusLine(MachineHost host) {
        return new MachineStatusLine(isActive(host) ? MachineStatus.WORKING : MachineStatus.IDLE,
            Component.translatable("status.hbm1201machine.radiobox.name"));
    }
}
