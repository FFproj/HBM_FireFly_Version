package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumn;
import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import com.fireflytech.core.api.rbmk.RbmkColumnProvider;
import com.fireflytech.core.api.rbmk.RbmkColumnRenderState;
import com.fireflytech.core.api.rbmk.RbmkFlux;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkReactors;
import com.fireflytech.core.api.rbmk.RbmkMeltdownContext;
import com.fireflytech.core.api.rbmk.RbmkReaSimBoiler;
import com.fireflytech.core.api.rbmk.RbmkRenderStateSource;
import com.fireflytech.core.api.rbmk.RbmkTickContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import org.ffp.hbm1201machine.common.entity.EntityRbmkDebris;

/**
 * Base block entity for every R1 RBMK column. It stores the quantities the core simulation owns
 * (heat and the received flux buffer), registers itself with {@link RbmkReactors}, and syncs a
 * compact update to the client for the renderer/console.
 */
public class RbmkColumnBlockEntity extends BlockEntity
    implements RbmkColumn, RbmkColumnProvider, RbmkRenderStateSource, RbmkReaSimBoiler {

    /**
     * Client model hint: only the top cell of a column stack needs the baked cap/inner geometry;
     * interior cells are hidden by the cell above and would otherwise triple the reactor's
     * static chunk mesh.
     */
    public static final ModelProperty<Boolean> TOP_MODEL =
        new ModelProperty<>();

    protected static final double MAX_COLUMN_HEAT = 100_000.0D;
    protected double heat = 20.0D;
    protected double fluxQuantity;
    protected double fluxFastRatio;
    /** Old columns are placed open ({@code LID_NONE}); a lid item closes them. */
    private boolean lid;
    private boolean glassLid;
    /** Render state changed since the last periodic update tag. */
    private boolean renderDirty = true;
    private int reasimWater;
    private int reasimSteam;

    public RbmkColumnBlockEntity(BlockPos pos, BlockState state) {
        this(org.ffp.hbm1201machine.common.init.ModBlockEntities.RBMK_COLUMN.get(), pos, state);
    }

    /**
     * Factory for the shared {@code rbmk_column} block-entity type. One type can only have one
     * constructor, so on chunk load we dispatch by the block state; without this every specialised
     * RBMK block entity (fuel/control/boiler/...) would come back as the generic base and lose its
     * inventory/tanks/flux logic after a save/reload.
     */
    public static RbmkColumnBlockEntity create(BlockPos pos, BlockState state) {
        net.minecraft.world.level.block.Block block = state.getBlock();
        if (block instanceof RbmkRodBlock) return new RbmkFuelRodBlockEntity(pos, state);
        if (block instanceof RbmkAutoControlBlock) {
            return new RbmkAutoControlRodBlockEntity(pos, state);
        }
        if (block instanceof RbmkControlBlock) return new RbmkControlRodBlockEntity(pos, state);
        if (block instanceof RbmkConsoleBlock) return new RbmkConsoleBlockEntity(pos, state);
        if (block instanceof RbmkBoilerBlock) return new RbmkBoilerBlockEntity(pos, state);
        if (block instanceof RbmkCoolerBlock) return new RbmkCoolerBlockEntity(pos, state);
        if (block instanceof RbmkHeaterBlock) return new RbmkHeaterBlockEntity(pos, state);
        if (block instanceof RbmkStorageBlock) return new RbmkStorageBlockEntity(pos, state);
        if (block instanceof RbmkOutgasserBlock) return new RbmkOutgasserBlockEntity(pos, state);
        if (block instanceof RbmkGaugeBlock) return new RbmkGaugeBlockEntity(pos, state);
        if (block instanceof RbmkIndicatorBlock) return new RbmkIndicatorBlockEntity(pos, state);
        if (block instanceof RbmkNumitronBlock) return new RbmkNumitronBlockEntity(pos, state);
        if (block instanceof RbmkGraphBlock) return new RbmkGraphBlockEntity(pos, state);
        if (block instanceof RbmkKeypadBlock) return new RbmkKeypadBlockEntity(pos, state);
        if (block instanceof RbmkLeverBlock) return new RbmkLeverBlockEntity(pos, state);
        if (block instanceof RbmkDisplayBlock) return new RbmkDisplayBlockEntity(pos, state);
        if (block instanceof RbmkTerminalBlock) return new RbmkTerminalBlockEntity(pos, state);
        if (block instanceof RbmkAutoloaderBlock) return new RbmkAutoloaderBlockEntity(pos, state);
        return new RbmkColumnBlockEntity(pos, state);
    }

    protected RbmkColumnBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public RbmkColumn rbmkColumn() {
        return this;
    }

    @Override
    public BlockPos pos() {
        return worldPosition;
    }

    @Override
    public RbmkColumnKind kind() {
        if (getBlockState().getBlock() instanceof RbmkColumnBlock column) {
            return column.kind();
        }
        return RbmkColumnKind.BLANK;
    }

    // --- lifecycle -----------------------------------------------------------------------------

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            RbmkReactors.register(serverLevel, this);
        } else if (level != null && level.isClientSide) {
            // Populate Forge's per-chunk model-data cache for the top/interior hint.
            requestModelDataUpdate();
        }
    }

    /** Client-side model data: {@code TOP_MODEL=false} means the cell above is another column. */
    @Override
    public ModelData getModelData() {
        if (level == null) return ModelData.EMPTY;
        boolean top = !(level.getBlockState(worldPosition.above()).getBlock()
            instanceof RbmkColumnBlock);
        return ModelData.builder().with(TOP_MODEL, top).build();
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel serverLevel) {
            RbmkReactors.unregister(serverLevel, worldPosition);
        }
        super.setRemoved();
    }

    // --- flux ----------------------------------------------------------------------------------

    @Override
    public boolean isFluxReceiver() {
        return true;
    }

    @Override
    public void receiveFlux(RbmkFlux flux) {
        if (flux == null || flux.isEmpty()) return;
        double fast = fluxQuantity * fluxFastRatio + flux.fast();
        fluxQuantity += flux.quantity();
        fluxFastRatio = fluxQuantity <= 0.0D ? 0.0D : fast / fluxQuantity;
    }

    @Override
    public RbmkFlux receivedFlux() {
        return new RbmkFlux(fluxQuantity, fluxFastRatio);
    }

    @Override
    public void clearFlux() {
        fluxQuantity = 0.0D;
        fluxFastRatio = 0.0D;
    }

    @Override
    public double moderatorEfficiency() {
        return kind() == RbmkColumnKind.MODERATOR ? 1.0D : 0.0D;
    }

    @Override
    public double reflectorEfficiency() {
        return kind() == RbmkColumnKind.REFLECTOR ? 1.0D : 0.0D;
    }

    @Override
    public double absorberEfficiency() {
        return kind() == RbmkColumnKind.ABSORBER ? 1.0D : 0.0D;
    }

    // --- heat ----------------------------------------------------------------------------------

    @Override
    public void addHeat(double amount) {
        if (!Double.isFinite(amount)) return;
        heat = Math.max(0.0D, Math.min(MAX_COLUMN_HEAT, heat + amount));
    }

    @Override
    public double heat() {
        return heat;
    }

    @Override
    public double maxHeat() {
        return 1_500.0D;
    }

    @Override
    public double removeHeat(double amount) {
        if (!Double.isFinite(amount) || amount <= 0.0D) return 0.0D;
        double removed = Math.min(heat, amount);
        heat -= removed;
        return removed;
    }

    // --- ReaSim boiler buffers ---------------------------------------------------------------

    @Override
    public int reasimWater() {
        return reasimWater;
    }

    @Override
    public void setReasimWater(int value) {
        reasimWater = Math.max(0, Math.min(MAX_WATER, value));
    }

    @Override
    public int reasimSteam() {
        return reasimSteam;
    }

    @Override
    public void setReasimSteam(int value) {
        reasimSteam = Math.max(0, Math.min(MAX_STEAM, value));
    }

    @Override
    public boolean hasLid() {
        return lid;
    }

    public void setLid(boolean value) {
        setLid(value, false);
    }

    public void setLid(boolean value, boolean glass) {
        boolean nextGlass = value && glass;
        if (lid == value && glassLid == nextGlass) return;
        lid = value;
        glassLid = nextGlass;
        syncNow();
    }

    public boolean hasGlassLid() {
        return glassLid;
    }

    // --- tick / sync ---------------------------------------------------------------------------

    @Override
    public void onReactorTick(RbmkReactorView view, RbmkTickContext context) {
        if (level instanceof ServerLevel serverLevel) {
            // An uncovered column leaks radiation from its flux and stored heat (old per-tick
            // ChunkRadiationManager increment for lidless RBMK parts).
            if (!lid && (fluxQuantity > 0.0D || heat > 100.0D)) {
                com.fireflytech.core.api.radiation.RadiationSystem.pulse(serverLevel,
                    worldPosition, fluxQuantity * 0.05D
                        + Math.max(0.0D, heat - 100.0D) * 0.005D);
            }
            // Periodic payloads are only needed for things that visibly move on the client:
            // control-rod heads (every twenty ticks) and the top cell of a burning channel
            // (flux glow, halved to forty ticks). Interior cells and passive columns never
            // send periodic packets; a real state change still pushes immediately via syncNow.
            boolean controlRod = this instanceof RbmkControlRodBlockEntity;
            boolean burningTop = this instanceof RbmkFuelRodBlockEntity
                && fluxQuantity > 0.0D
                && !(serverLevel.getBlockState(worldPosition.above()).getBlock()
                    instanceof RbmkColumnBlock);
            long interval = controlRod ? 20L : 40L;
            if ((controlRod || burningTop)
                && serverLevel.getGameTime() % interval == 0L
                && hasNearbyPlayer(serverLevel)) {
                serverLevel.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                renderDirty = false;
            }
        }
    }

    protected boolean hasNearbyPlayer(ServerLevel level) {
        double x = worldPosition.getX() + 0.5D;
        double y = worldPosition.getY() + 0.5D;
        double z = worldPosition.getZ() + 0.5D;
        for (var player : level.players()) {
            if (player.distanceToSqr(x, y, z) <= 64.0D * 64.0D) return true;
        }
        return false;
    }

    protected void syncNow() {
        renderDirty = true;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Marks render-relevant state for the next periodic update (no immediate packet). */
    protected void markRenderDirty() {
        renderDirty = true;
    }

    // --- persistence / client ------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("rbmkHeat", heat);
        tag.putDouble("rbmkFlux", fluxQuantity);
        tag.putDouble("rbmkFast", fluxFastRatio);
        tag.putBoolean("rbmkLid", lid);
        tag.putBoolean("rbmkLidGlass", glassLid);
        tag.putInt("rbmkWater", reasimWater);
        tag.putInt("rbmkSteam", reasimSteam);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        heat = tag.getDouble("rbmkHeat");
        if (heat < 20.0D) heat = 20.0D;
        fluxQuantity = tag.getDouble("rbmkFlux");
        fluxFastRatio = tag.getDouble("rbmkFast");
        // Missing tag = old world data without a lid; the old default was LID_NONE.
        lid = tag.contains("rbmkLid") && tag.getBoolean("rbmkLid");
        glassLid = lid && tag.getBoolean("rbmkLidGlass");
        setReasimWater(tag.getInt("rbmkWater"));
        setReasimSteam(tag.getInt("rbmkSteam"));
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * Old per-column {@code onMelt}: throw the matching debris from the top of the stack. Interior
     * blocks stay silent so a four-block column does not spawn four times the wreckage.
     */
    @Override
    public void onMeltdown(RbmkMeltdownContext context) {
        if (level == null || level.isClientSide) return;
        if (level.getBlockState(worldPosition.above()).getBlock() instanceof RbmkColumnBlock) {
            return;
        }
        RbmkColumnKind kind = kind();
        if (kind == RbmkColumnKind.INSTRUMENT) return;
        var random = level.random;
        double x = worldPosition.getX() + 0.5D;
        double y = worldPosition.getY() + 1.0D;
        double z = worldPosition.getZ() + 0.5D;
        switch (kind) {
            case FUEL -> {
                if (this instanceof RbmkFuelRodBlockEntity fuel && fuel.hasFuel()) {
                    spawnMeltdownDebris(context, x, y, z,
                        EntityRbmkDebris.DebrisType.FUEL, 1 + random.nextInt(4));
                }
                if (getBlockState().getBlock() instanceof RbmkRodBlock rod
                    && rod.moderated()) {
                    spawnMeltdownDebris(context, x, y, z,
                        EntityRbmkDebris.DebrisType.GRAPHITE, 2 + random.nextInt(2));
                }
                spawnMeltdownDebris(context, x, y, z,
                    EntityRbmkDebris.DebrisType.ELEMENT, 1);
            }
            case CONTROL -> {
                if (getBlockState().getBlock() instanceof RbmkControlBlock control
                    && control.moderated()) {
                    spawnMeltdownDebris(context, x, y, z,
                        EntityRbmkDebris.DebrisType.GRAPHITE, 2 + random.nextInt(2));
                }
                spawnMeltdownDebris(context, x, y, z,
                    EntityRbmkDebris.DebrisType.ROD, 2 + random.nextInt(2));
            }
            case MODERATOR -> spawnMeltdownDebris(context, x, y, z,
                EntityRbmkDebris.DebrisType.GRAPHITE, 2 + random.nextInt(2));
            case OUTGASSER -> spawnMeltdownDebris(context, x, y, z,
                EntityRbmkDebris.DebrisType.BLANK, 4 + random.nextInt(2));
            case ABSORBER, BLANK, BOILER, HEAT_EXCHANGER, REFLECTOR -> spawnMeltdownDebris(
                context, x, y, z, EntityRbmkDebris.DebrisType.BLANK, 1 + random.nextInt(2));
            default -> {
            }
        }
        if (kind != RbmkColumnKind.CONTROL && hasLid() && !hasGlassLid()) {
            spawnMeltdownDebris(context, x, y, z, EntityRbmkDebris.DebrisType.LID, 1);
        }
    }

    private void spawnMeltdownDebris(RbmkMeltdownContext context, double x, double y, double z,
                                     EntityRbmkDebris.DebrisType type, int count) {
        var random = context.level().random;
        for (int i = 0; i < count; i++) {
            EntityRbmkDebris debris = new EntityRbmkDebris(context.level(), x, y, z, type);
            double mx = random.nextGaussian() * 0.25D;
            double mz = random.nextGaussian() * 0.25D;
            double my = 0.25D + random.nextDouble() * 1.25D;
            if (type == EntityRbmkDebris.DebrisType.LID) {
                mx *= 0.5D;
                my += 0.5D;
                mz *= 0.5D;
            }
            debris.setDeltaMovement(mx, my, mz);
            context.level().addFreshEntity(debris);
        }
    }

    @Override
    public RbmkColumnRenderState rbmkRenderState() {
        return new RbmkColumnRenderState(rodColor(), 0.0D, heat, hasLid(),
            fluxQuantity > 5.0D, 0.0D);
    }

    @Override
    public int rodColor() {
        return 0xFFFFFF;
    }
}
