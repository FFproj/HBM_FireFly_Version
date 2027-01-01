package org.ffp.hbm1201machine.common.blockentity;

import com.fireflytech.core.api.radar.IRadarCommandReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.entity.EntityMissilePrebuilt;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.item.DesignatorItem;
import org.ffp.hbm1201machine.common.menu.LaunchPadRustedMenu;
import org.ffp.hbm1201machine.common.missile.LaunchEffects;
import org.ffp.hbm1201machine.common.missile.MissileItems;
import org.ffp.hbm1201nuclear.common.block.IBomb.BombReturnCode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityLaunchPadRusted}: a four-slot, one-shot silo pad. It holds a single
 * damaged doomsday missile in launch position ({@code missileLoaded}); the player must insert a
 * silo launch code, the matching key and a designator, then trigger it with redstone or a
 * detonator. Firing consumes the code and the missile; the key and designator stay.
 *
 * <p>The old pad was only ever armed by the silo worldgen structure, so a freshly placed block
 * here starts loaded — otherwise the creative item would be inert. The GUI's release button
 * ejects the damaged missile into slot 0, matching {@code receiveControl("release")}.</p>
 */
public class LaunchPadRustedBlockEntity extends BlockEntity
    implements MenuProvider, IRadarCommandReceiver {

    public static final int SLOT_MISSILE = 0;
    public static final int SLOT_CODE = 1;
    public static final int SLOT_KEY = 2;
    public static final int SLOT_DESIGNATOR = 3;
    public static final int SLOT_COUNT = 4;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case SLOT_CODE -> stack.is(ModItems.LAUNCH_CODE.get());
                case SLOT_KEY -> stack.is(ModItems.LAUNCH_KEY.get());
                case SLOT_DESIGNATOR -> stack.getItem() instanceof DesignatorItem;
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            syncToClients();
        }
    };
    private final LazyOptional<ItemStackHandler> inventoryCap =
        LazyOptional.of(() -> inventory);

    private boolean missileLoaded = true;
    private boolean prevRedstonePowered;
    private boolean redstoneInitialized;
    /** Client-only render copy; block-entity data packets are unreliable for tracked players. */
    private boolean clientMissileLoaded = true;

    public LaunchPadRustedBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAUNCH_PAD_RUSTED.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  LaunchPadRustedBlockEntity pad) {
        if (level.isClientSide) return;
        pad.tickRedstone(level);
        if (level.getGameTime() % 20L == 0L) pad.syncToClients();
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public boolean isMissileLoaded() {
        return missileLoaded;
    }

    public boolean hasCode() {
        return inventory.getStackInSlot(SLOT_CODE).is(ModItems.LAUNCH_CODE.get());
    }

    public boolean hasKey() {
        return inventory.getStackInSlot(SLOT_KEY).is(ModItems.LAUNCH_KEY.get());
    }

    public boolean hasDesignator() {
        return DesignatorItem.isReady(inventory.getStackInSlot(SLOT_DESIGNATOR));
    }

    /** Full old launch precondition: loaded missile, code, key and a set designator. */
    public boolean canLaunch() {
        return missileLoaded && hasCode() && hasKey() && hasDesignator();
    }

    /** Old {@code receiveControl("release")}: eject the missile when the output slot is free. */
    public boolean releaseMissile() {
        if (!missileLoaded || !inventory.getStackInSlot(SLOT_MISSILE).isEmpty()) return false;
        missileLoaded = false;
        inventory.setStackInSlot(SLOT_MISSILE,
            new ItemStack(MissileItems.MISSILE_DOOMSDAY_RUSTED.get()));
        setChanged();
        syncToClients();
        return true;
    }

    public BombReturnCode launchFromDesignatorCode() {
        if (!canLaunch()) return BombReturnCode.ERROR_MISSING_COMPONENT;
        CompoundTag tag = inventory.getStackInSlot(SLOT_DESIGNATOR).getTag();
        if (tag == null) return BombReturnCode.ERROR_MISSING_COMPONENT;
        return launch(tag.getInt(DesignatorItem.X), tag.getInt(DesignatorItem.Z));
    }

    private BombReturnCode launch(int targetX, int targetZ) {
        if (!canLaunch() || level == null || level.isClientSide) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        EntityMissilePrebuilt missile = new EntityMissilePrebuilt(
            ModEntities.MISSILE_PREBUILT.get(), level);
        missile.launch(worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D,
            worldPosition.getZ() + 0.5D, targetX, targetZ,
            new ItemStack(MissileItems.MISSILE_DOOMSDAY_RUSTED.get()));
        level.addFreshEntity(missile);
        LaunchEffects.playTakeoff(level, worldPosition);
        missileLoaded = false;
        // Old TE consumed the launch code but kept the key and the designator.
        inventory.extractItem(SLOT_CODE, 1, false);
        setChanged();
        syncToClients();
        return BombReturnCode.LAUNCHED;
    }

    @Override
    public boolean sendCommandPosition(int x, int y, int z) {
        return launch(x, z) == BombReturnCode.LAUNCHED;
    }

    @Override
    public boolean sendCommandEntity(Entity target) {
        if (target == null) return false;
        return launch(net.minecraft.util.Mth.floor(target.getX()),
            net.minecraft.util.Mth.floor(target.getZ())) == BombReturnCode.LAUNCHED;
    }

    /** Old pad scanned its 3x3 dummy ring for indirect power, rising edge only. */
    private void tickRedstone(Level level) {
        boolean powered = false;
        for (int dx = -1; dx <= 1 && !powered; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (level.hasNeighborSignal(worldPosition.offset(dx, 0, dz))) {
                    powered = true;
                    break;
                }
            }
        }
        if (!redstoneInitialized) {
            redstoneInitialized = true;
            prevRedstonePowered = powered;
            return;
        }
        if (powered && !prevRedstonePowered) {
            launchFromDesignatorCode();
        }
        prevRedstonePowered = powered;
    }

    public void syncToClients() {
        if (level == null || level.isClientSide) return;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            com.fireflytech.core.common.network.Network.sendToTracking(server,
                worldPosition,
                new org.ffp.hbm1201machine.common.network.LauncherMissilePacket(
                    worldPosition, missileLoaded
                        ? "hbm1201machine:missile_doomsday_rusted" : ""));
        }
    }

    public boolean clientMissileLoaded() {
        return clientMissileLoaded;
    }

    public void setClientMissileLoaded(boolean loaded) {
        this.clientMissileLoaded = loaded;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return inventoryCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        inventoryCap.invalidate();
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(
            worldPosition.getX() - 2.0D, worldPosition.getY() - 1.0D,
            worldPosition.getZ() - 2.0D,
            worldPosition.getX() + 3.0D, worldPosition.getY() + 16.0D,
            worldPosition.getZ() + 3.0D);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.launch_pad_rusted");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new LaunchPadRustedMenu(id, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("inventory", inventory.serializeNBT());
        tag.putBoolean("missileLoaded", missileLoaded);
        tag.putBoolean("prevRedstone", prevRedstonePowered);
        tag.putBoolean("redstoneInit", redstoneInitialized);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        CompoundTag saved = tag.getCompound("inventory");
        saved.putInt("Size", SLOT_COUNT);
        inventory.deserializeNBT(saved);
        missileLoaded = tag.getBoolean("missileLoaded");
        prevRedstonePowered = tag.getBoolean("prevRedstone");
        redstoneInitialized = tag.getBoolean("redstoneInit");
    }
}
