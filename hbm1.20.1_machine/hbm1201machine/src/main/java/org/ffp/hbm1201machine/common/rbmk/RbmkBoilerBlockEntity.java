package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkRules;
import com.fireflytech.core.api.rbmk.RbmkTickContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.ffp.hbm1201machine.common.menu.RbmkBoilerMenu;
import org.ffp.hbm1201machine.common.ror.IRORInfo;
import org.ffp.hbm1201machine.common.ror.IRORValueProvider;
import org.jetbrains.annotations.Nullable;

/**
 * RBMK boiler: consumes its own column heat and water, produces steam for the existing turbine.
 * 10,000 mB feed / 1,000,000 mB steam, heat floor depends on the compressor stage. The console
 * compressor cycles normal/hot/superhot/ultrahot steam like the old boiler.
 */
public class RbmkBoilerBlockEntity extends RbmkFluidColumnBlockEntity
    implements MenuProvider, IRORValueProvider {

    public static final int WATER_CAPACITY = 10_000;
    public static final int STEAM_CAPACITY = 1_000_000;
    public static final int COMPRESSION_LEVELS = 4;
    /** Old {@code getHeatFromSteam}: minimum column heat for each compressor stage. */
    private static final double[] COMPRESSION_HEAT = {100.0D, 300.0D, 450.0D, 600.0D};
    /** Old {@code getFactorFromSteam}: mB water per 100 mB produced steam. */
    private static final double[] COMPRESSION_FACTOR = {1.0D, 10.0D, 100.0D, 1_000.0D};
    private static final String[] COMPRESSION_FLUIDS =
        {"steam", "hotsteam", "superhotsteam", "ultrahotsteam"};

    private int compression;
    /** Water consumed on the last tick; old {@code TileEntityRBMKBoiler#consumption}. */
    private int consumption;
    /** Game time before which the old steam-vent sound may play again (old {@code ventDelay}). */
    private long nextVentSound;

    public RbmkBoilerBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    protected HbmFluidTank createFeedTank() {
        return new HbmFluidTank(Fluids.WATER, WATER_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    }

    @Override
    protected HbmFluidTank createProductTank() {
        // Generic so the console compressor can change the steam stage without replacing the tank.
        HbmFluidTank tank = new HbmFluidTank(null, STEAM_CAPACITY, 3,
            HbmFluidTank.Mode.OUTPUT);
        tank.setFluid(RbmkFluids.of("steam"));
        return tank;
    }

    public int compression() {
        return compression;
    }

    /** Old {@code cycleCompressor}: only allowed while the boiler is cold and the feed is empty. */
    public void cycleCompressor() {
        if (heat > 50.0D && feed.getAmount() > 0) return;
        int next = (compression + 1) % COMPRESSION_LEVELS;
        Fluid fluid = RbmkFluids.of(COMPRESSION_FLUIDS[next]);
        if (fluid == null) return;
        if (next == 0) {
            product.setAmount((int) Math.min((long) product.getAmount() * 1_000L,
                product.getCapacity()));
        } else {
            product.setAmount(product.getAmount() / 10);
        }
        compression = next;
        product.setFluid(fluid);
        setChanged();
    }

    @Override
    public void onReactorTick(RbmkReactorView view, RbmkTickContext context) {
        super.onReactorTick(view, context);
        if (level == null || level.isClientSide) return;

        consumption = 0;
        RbmkRules rules = context.rules();
        double heatPerWater = rules.boilerHeatConsumption();
        int stage = Math.max(0, Math.min(COMPRESSION_LEVELS - 1, compression));
        double heatCap = COMPRESSION_HEAT[stage];
        if (heatPerWater <= 0.0D || heat <= heatCap) return;

        double factor = COMPRESSION_FACTOR[stage];
        int water = feed.getAmount();
        double availableHeat = (heat - heatCap) / heatPerWater;
        int waterUsed;
        int steamProduced;

        if (stage == 3) {
            // Old ULTRAHOTSTEAM branch: derive the steam volume first, then the required water.
            steamProduced = (int) Math.floor(availableHeat * 100.0D / factor);
            waterUsed = (int) Math.floor(steamProduced / 100.0D * factor);
            if (feed.getAmount() < waterUsed) {
                steamProduced = (int) Math.floor(feed.getAmount() * 100.0D / factor);
                waterUsed = (int) Math.floor(steamProduced / 100.0D * factor);
            }
        } else {
            waterUsed = (int) Math.floor(Math.min(availableHeat, water));
            steamProduced = (int) Math.floor(waterUsed * 100.0D / factor);
        }

        int space = product.getCapacity() - product.getAmount();
        if (steamProduced > space) {
            steamProduced = space;
            waterUsed = Math.min(waterUsed,
                (int) Math.floor(steamProduced * factor / 100.0D));
            // Old vent branch: the steam tank is full and the boiler hisses once every
            // 20..30 ticks instead of every tick.
            if (level.getGameTime() >= nextVentSound) {
                level.playSound(null, worldPosition,
                    org.ffp.hbm1201machine.common.init.ModSounds.STEAM_ENGINE.get(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 2.0F,
                    1.0F + level.random.nextFloat() * 0.25F);
                nextVentSound = level.getGameTime() + 20L + level.random.nextInt(10);
            }
        }
        if (waterUsed <= 0 || steamProduced <= 0) return;

        feed.setAmount(water - waterUsed);
        product.addInternal(steamProduced);
        double heatCost = waterUsed * heatPerWater;
        consumption = waterUsed;
        heat -= heatCost;
        if (heat < 20.0D) heat = 20.0D;
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            // Old boiler vent: steam, plus flame/smoke at the hotter compressor stages.
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                worldPosition.getX() + 0.5D, worldPosition.getY() + 1.05D,
                worldPosition.getZ() + 0.5D, 1, 0.15D, 0.05D, 0.15D, 0.01D);
            if (stage >= 2 && level.random.nextInt(4) == 0) {
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.1D,
                    worldPosition.getZ() + 0.5D, 1, 0.1D, 0.02D, 0.1D, 0.005D);
            } else if (level.random.nextInt(8) == 0) {
                server.sendParticles(
                    net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.1D,
                    worldPosition.getZ() + 0.5D, 1, 0.1D, 0.05D, 0.1D, 0.01D);
            }
        }
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("rbmkCompression", compression);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        compression = Math.max(0, Math.min(COMPRESSION_LEVELS - 1,
            tag.getInt("rbmkCompression")));
    }

    // --- ROR values (old TileEntityRBMKBoiler) -------------------------------------------------

    @Override
    public String[] getFunctionInfo() {
        return new String[] {
            IRORInfo.PREFIX_VALUE + "feed",
            IRORInfo.PREFIX_VALUE + "steam",
            IRORInfo.PREFIX_VALUE + "consumption"
        };
    }

    @Override
    public @Nullable String provideRORValue(String name) {
        if ((IRORInfo.PREFIX_VALUE + "feed").equals(name)) {
            return Integer.toString(feed.getAmount());
        }
        if ((IRORInfo.PREFIX_VALUE + "steam").equals(name)) {
            return Integer.toString(product.getAmount());
        }
        if ((IRORInfo.PREFIX_VALUE + "consumption").equals(name)) {
            return Integer.toString(consumption);
        }
        return null;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_boiler");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkBoilerMenu(id, inventory, this);
    }
}
