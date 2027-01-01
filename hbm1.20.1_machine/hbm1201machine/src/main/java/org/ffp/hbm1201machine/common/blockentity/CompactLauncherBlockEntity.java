package org.ffp.hbm1201machine.common.blockentity;

import com.fireflytech.core.api.radar.IRadarCommandReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.PartSize;
import org.ffp.hbm1201machine.common.menu.CompactLauncherMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityCompactLauncher}: the 3x3 little brother of the launch table.
 *
 * <p>It shares the launch-table resource/launch/radar logic and differs only in capacities and
 * geometry: 25,000 solid fuel and two 25,000 mB tanks (instead of 100,000), a fixed SIZE_10 pad,
 * a 3x3 redstone scan every tick, and no energy/fluid access from the top face.</p>
 */
public class CompactLauncherBlockEntity extends LaunchTableBlockEntity
    implements IRadarCommandReceiver {

    public static final int MAX_SOLID = 25_000;
    public static final int TANK_CAPACITY = 25_000;

    public CompactLauncherBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPACT_LAUNCHER.get(), pos, state, MAX_SOLID, TANK_CAPACITY);
    }

    @Override
    public PartSize padSize() {
        return PartSize.SIZE_10;
    }

    /** Old compact launcher had no pad-size control. */
    @Override
    public void setPadSize(PartSize size) {
    }

    /** The 3x3 rails only take hulls that map to the fixed SIZE_10 platform. */
    @Override
    protected boolean acceptsPrebuilt(
        org.ffp.hbm1201machine.common.item.ItemMissile prebuilt) {
        return padSizeForPrebuilt(prebuilt) == PartSize.SIZE_10;
    }

    @Override
    protected int redstoneRadius() {
        return 1;
    }

    @Override
    protected int redstoneInterval() {
        return 1;
    }

    /** The 3x3 rails reach y+8; the default single-block box would cull them. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(
            worldPosition.getX() - 2.0D, worldPosition.getY() - 1.0D,
            worldPosition.getZ() - 2.0D,
            worldPosition.getX() + 3.0D, worldPosition.getY() + 9.0D,
            worldPosition.getZ() + 3.0D);
    }

    /** Old compact launcher accepts energy/fluid from every side except the top face. */
    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        // Null must stay empty too: cable/pipe probes fall back to an unsided query, which would
        // otherwise find the storage through the blocked top face.
        if (side == null || side == Direction.UP) return LazyOptional.empty();
        return super.getCapability(cap, side);
    }

    @Override
    protected boolean isEnergySideAllowed(@Nullable Direction side) {
        return side != null && side != Direction.UP;
    }

    /**
     * No bare EnergyNet terminal at the core: the flat core is the top face, and a positional
     * terminal would let a cable on top charge it regardless of the per-face rule. Cables attach
     * to the corner ports instead, which already proxy the capability.
     */
    @Override
    protected boolean shouldRegisterEnergyTerminal() {
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.compact_launcher");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new CompactLauncherMenu(id, playerInventory, this);
    }
}
