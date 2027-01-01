package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.rbmk.RbmkColumn;
import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import com.fireflytech.core.api.rbmk.RbmkEvents;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkRules;
import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * R3 meltdown aftermath: remove the reactor columns, spawn scrap, explode, and release radiation
 * and pollution. Listens on the RBMK bus for {@link RbmkEvents.MeltdownApplied}, which the core
 * posts only after the cancelable pre-event and the per-column callbacks have completed.
 */
public final class RbmkMeltdownHandler {

    private RbmkMeltdownHandler() {}

    public static void onMeltdown(RbmkEvents.MeltdownApplied event) {
        RbmkReactorView view = event.view();
        if (!(view.level() instanceof ServerLevel level)) return;

        List<RbmkColumn> columns = new ArrayList<>(view.columns());
        if (columns.isEmpty()) return;

        BlockPos min = view.min();
        BlockPos max = view.max();
        BlockPos center = new BlockPos((min.getX() + max.getX()) / 2,
            (min.getY() + max.getY()) / 2, (min.getZ() + max.getZ()) / 2);
        int radius = Math.max(4, Math.min(14, 4 + columns.size() / 6));
        RbmkRules rules = RbmkRules.get(level);

        // Remove the structure first and leave a little scrap; the explosion then carves the area.
        for (RbmkColumn column : columns) {
            BlockPos pos = column.pos();
            spawnScrap(level, pos, column.kind(), rules.permaScrap());
            level.removeBlock(pos, false);
        }

        level.explode(null, center.getX() + 0.5D, center.getY() + 0.5D,
            center.getZ() + 0.5D, radius, true, net.minecraft.world.level.Level
                .ExplosionInteraction.TNT);
        if (rules.meltdownOverpressure()) {
            // Old pipe overpressure: a second, wider blast and a steam burst.
            level.explode(null, center.getX() + 0.5D, center.getY() + 0.5D,
                center.getZ() + 0.5D, radius + 2, true, net.minecraft.world.level.Level
                    .ExplosionInteraction.TNT);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D,
                120, radius, 3.0D, radius, 0.08D);
        }
        level.playSound(null, center,
            org.ffp.hbm1201machine.common.init.ModSounds.RBMK_EXPLOSION.get(),
            SoundSource.BLOCKS, 4.0F, 0.8F + level.random.nextFloat() * 0.2F);

        // Old standardMelt: each XZ stack keeps `reduce` bottom layers (edge distance + 1),
        // the top kept layer burns, fuel becomes corium and DRX fuel becomes digamma.
        Block corium = ForgeRegistries.BLOCKS.getValue(
            new net.minecraft.resources.ResourceLocation("hbm1201nuclear", "block_corium"));
        Map<Long, List<RbmkColumn>> stacks = new java.util.HashMap<>();
        for (RbmkColumn column : columns) {
            long key = ((long) column.pos().getX() << 32) ^ (column.pos().getZ() & 0xFFFFFFFFL);
            stacks.computeIfAbsent(key, ignored -> new ArrayList<>()).add(column);
        }
        for (List<RbmkColumn> stack : stacks.values()) {
            stack.sort(java.util.Comparator.comparingInt(column -> column.pos().getY()));
            BlockPos first = stack.get(0).pos();
            int edge = Math.min(Math.min(first.getX() - min.getX(), max.getX() - first.getX()),
                Math.min(first.getZ() - min.getZ(), max.getZ() - first.getZ()));
            int reduce = Math.max(1, Math.min(stack.size(), edge + 1));
            for (int i = 0; i < reduce; i++) {
                RbmkColumn column = stack.get(i);
                BlockPos pos = column.pos();
                if (!level.getBlockState(pos).isAir()) continue;
                boolean digamma = column instanceof RbmkFuelRodBlockEntity fuel
                    && fuel.fuel() != null && fuel.fuel().id().getPath().contains("drx");
                BlockState debris;
                if (digamma) {
                    debris = org.ffp.hbm1201machine.common.init.ModBlocks.PRIBRIS_DIGAMMA.get()
                        .defaultBlockState();
                } else if (i == reduce - 1 && reduce > 1) {
                    debris = org.ffp.hbm1201machine.common.init.ModBlocks.PRIBRIS_BURNING.get()
                        .defaultBlockState();
                } else if (i == 0 && column instanceof RbmkFuelRodBlockEntity && corium != null) {
                    debris = corium.defaultBlockState();
                } else {
                    debris = org.ffp.hbm1201machine.common.init.ModBlocks.PRIBRIS.get()
                        .defaultBlockState();
                }
                level.setBlockAndUpdate(pos, debris);
            }
        }

        double radiation = 250.0D + columns.size() * 25.0D;
        RadiationSystem.pulseArea(level, center, radiation, radius * 3.0D);

        // Old digamma spear: drop the lance over the crater; its own tick pulses the digamma.
        boolean digammaBurst = columns.stream().anyMatch(column ->
            column instanceof RbmkFuelRodBlockEntity fuel && fuel.fuel() != null
                && fuel.fuel().id().getPath().contains("drx"));
        if (digammaBurst) {
            level.addFreshEntity(new org.ffp.hbm1201machine.common.entity.DigammaSpearEntity(
                level, center.getX() + 0.5D, center.getY() + 100.0D, center.getZ() + 0.5D));
            depositDigammaAsh(level, center, radius);
        }
        PollutionSystem.add(level, center, PollutionType.SOOT, 400.0F + columns.size() * 20.0F);
        PollutionSystem.add(level, center, PollutionType.FALLOUT,
            300.0F + columns.size() * 30.0F);
        PollutionSystem.add(level, center, PollutionType.HEAVYMETAL,
            150.0F + columns.size() * 10.0F);
    }

    /**
     * 1089/1090: old {@code ExplosionNT} with {@code DIGAMMA} replaced normal cubes with
     * {@code ash_digamma}. A digamma (DRX) meltdown leaves a 25% ash blanket on exposed crater
     * surfaces, which is the port's survival source for ash_digamma.
     */
    private static void depositDigammaAsh(ServerLevel level, BlockPos center, int radius) {
        Block ash = ForgeRegistries.BLOCKS.getValue(
            new ResourceLocation("hbm1201resource", "ash_digamma"));
        if (ash == null) return;
        int r = Math.min(24, radius + 6);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                if (level.random.nextFloat() > 0.25F) continue;
                for (int dy = 6; dy >= -8; dy--) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;
                    if (!state.isSolidRender(level, pos)) break;
                    BlockPos above = pos.above();
                    BlockState aboveState = level.getBlockState(above);
                    if (aboveState.isAir() || aboveState.canBeReplaced()) {
                        level.setBlockAndUpdate(above, ash.defaultBlockState());
                    }
                    break;
                }
            }
        }
    }

    private static void spawnScrap(ServerLevel level, BlockPos pos, RbmkColumnKind kind,
                                   boolean permaScrap) {
        String path = switch (kind) {
            case MODERATOR, BLANK -> "ingot_graphite";
            case FUEL, BOILER, COOLER, HEAT_EXCHANGER -> "steel_ingot";
            default -> "ingot_lead";
        };
        Item item = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation("hbm1201resource", path));
        if (item == null) return;
        int count = kind == RbmkColumnKind.MODERATOR ? 2 : 1;
        net.minecraft.world.entity.item.ItemEntity scrap =
            new net.minecraft.world.entity.item.ItemEntity(level,
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                new ItemStack(item, count));
        scrap.setDefaultPickUpDelay();
        if (permaScrap) scrap.setUnlimitedLifetime();
        level.addFreshEntity(scrap);
    }
}
