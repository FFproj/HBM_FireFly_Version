package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.menu.RbmkCraneConsoleMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityCraneConsole}: an overhead crane that moves over the reactor grid and
 * swaps fuel rods with fuel channels and storage columns. The old keybind controls are exposed as
 * GUI buttons in this port; movement steps are 0.5 blocks and the load cycle animates 1 → 0 → 1.
 */
public class RbmkCraneConsoleBlockEntity extends BlockEntity implements MenuProvider {

    public static final double MOVE_STEP = 0.5D;
    public static final double LOAD_SPEED = 0.04D;
    private static final int MAX_SPAN = 16;

    private int centerX;
    private int centerY;
    private int centerZ;
    private int spanF;
    private int spanB;
    private int spanL;
    private int spanR;
    private int height = 7;
    private boolean setUpCrane;
    private int craneRotationOffset;
    private double posFront;
    private double posLeft;
    private double progress = 1.0D;
    private boolean goesDown;
    private ItemStack loadedItem = ItemStack.EMPTY;

    public RbmkCraneConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RBMK_CRANE_CONSOLE.get(), pos, state);
    }

    // --- setup ---------------------------------------------------------------------------------

    /** Old {@code setTarget}: centre the crane above the linked column and scan the girder line. */
    public void setTarget(BlockPos columnPos) {
        if (level == null) return;
        centerX = columnPos.getX();
        centerY = columnPos.getY() + 1;
        centerZ = columnPos.getZ();

        int girderY = centerY + 6;
        Direction dir = facing().getOpposite();
        spanF = findRoomExtent(columnPos.getX(), girderY, columnPos.getZ(), dir, MAX_SPAN);
        dir = dir.getCounterClockWise();
        spanR = findRoomExtent(columnPos.getX(), girderY, columnPos.getZ(), dir, MAX_SPAN);
        dir = dir.getCounterClockWise();
        spanB = findRoomExtent(columnPos.getX(), girderY, columnPos.getZ(), dir, MAX_SPAN);
        dir = dir.getCounterClockWise();
        spanL = findRoomExtent(columnPos.getX(), girderY, columnPos.getZ(), dir, MAX_SPAN);

        height = 7;
        setUpCrane = true;
        posFront = 0.0D;
        posLeft = 0.0D;
        progress = 1.0D;
        goesDown = false;
        setChanged();
        syncNow();
    }

    private int findRoomExtent(int x, int y, int z, Direction dir, int max) {
        for (int i = 1; i < max; i++) {
            BlockPos pos = new BlockPos(x + dir.getStepX() * i, y, z + dir.getStepZ() * i);
            if (level != null && !level.isEmptyBlock(pos)) return i - 1;
        }
        return max;
    }

    public boolean isSetUp() {
        return setUpCrane;
    }

    // --- controls ------------------------------------------------------------------------------

    public void moveUp() {
        posFront = Mth.clamp(posFront + MOVE_STEP, -spanB, spanF);
        setChanged();
        syncNow();
    }

    public void moveDown() {
        posFront = Mth.clamp(posFront - MOVE_STEP, -spanB, spanF);
        setChanged();
        syncNow();
    }

    public void moveLeft() {
        posLeft = Mth.clamp(posLeft + MOVE_STEP, -spanR, spanL);
        setChanged();
        syncNow();
    }

    public void moveRight() {
        posLeft = Mth.clamp(posLeft - MOVE_STEP, -spanR, spanL);
        setChanged();
        syncNow();
    }

    /** Starts the down-load-up cycle; ignored while already moving or without a crane. */
    public void load() {
        if (!setUpCrane || goesDown || progress < 1.0D) return;
        goesDown = true;
        setChanged();
        syncNow();
    }

    public void rotate() {
        craneRotationOffset = (craneRotationOffset + 90) % 360;
        setChanged();
        syncNow();
    }

    // --- tick ----------------------------------------------------------------------------------

    public static void tick(RbmkCraneConsoleBlockEntity crane) {
        if (crane.level == null || crane.level.isClientSide) return;
        if (crane.goesDown) {
            crane.progress -= LOAD_SPEED;
            if (crane.progress <= 0.0D) {
                crane.progress = 0.0D;
                crane.goesDown = false;
                crane.interact();
            }
        } else if (crane.progress < 1.0D) {
            crane.progress = Math.min(1.0D, crane.progress + LOAD_SPEED);
        }
        // An idle crane needs no updates at all; while the lift moves, two-tick updates keep the
        // client animation smooth without beating the old ten-tick idle sync.
        boolean moving = crane.goesDown || crane.progress < 1.0D;
        if (moving && crane.level.getGameTime() % 2L == 0L) {
            crane.setChanged();
            crane.syncNow();
        }
    }

    private void interact() {
        BlockEntity target = targetBlockEntity();
        if (target instanceof RbmkFuelRodBlockEntity rod) {
            if (!loadedItem.isEmpty()) {
                if (!rod.hasFuel() && rod.inventory().isItemValid(0, loadedItem)) {
                    rod.inventory().setStackInSlot(0, loadedItem.copy());
                    loadedItem = ItemStack.EMPTY;
                }
            } else if (rod.hasFuel()) {
                loadedItem = rod.inventory().extractItem(0, 1, false);
            }
        } else if (target instanceof RbmkStorageBlockEntity storage) {
            if (!loadedItem.isEmpty()) {
                for (int slot = 0; slot < RbmkStorageBlockEntity.SLOTS; slot++) {
                    if (!storage.inventory().getStackInSlot(slot).isEmpty()) continue;
                    ItemStack remainder = storage.inventory().insertItem(
                        slot, loadedItem.copy(), false);
                    if (remainder.isEmpty()) {
                        loadedItem = ItemStack.EMPTY;
                        break;
                    }
                }
            } else {
                for (int slot = 0; slot < RbmkStorageBlockEntity.SLOTS; slot++) {
                    ItemStack stack = storage.inventory().getStackInSlot(slot);
                    if (stack.isEmpty()) continue;
                    loadedItem = storage.inventory().extractItem(slot, 1, false);
                    break;
                }
            }
        }
        setChanged();
        syncNow();
    }

    // --- targeting -----------------------------------------------------------------------------

    public Direction facing() {
        BlockState state = getBlockState();
        if (state.hasProperty(RbmkCraneConsoleBlock.FACING)) {
            return state.getValue(RbmkCraneConsoleBlock.FACING);
        }
        return Direction.NORTH;
    }

    public BlockPos targetPos() {
        Direction dir = facing();
        Direction left = dir.getCounterClockWise();
        int x = Mth.floor(centerX - dir.getStepX() * posFront
            - left.getStepX() * posLeft + 0.5D);
        int z = Mth.floor(centerZ - dir.getStepZ() * posFront
            - left.getStepZ() * posLeft + 0.5D);
        return new BlockPos(x, centerY - 1, z);
    }

    @Nullable
    private BlockEntity targetBlockEntity() {
        if (level == null || !setUpCrane) return null;
        return level.getBlockEntity(targetPos());
    }

    public boolean isAboveValidTarget() {
        BlockEntity target = targetBlockEntity();
        return target instanceof RbmkFuelRodBlockEntity
            || target instanceof RbmkStorageBlockEntity;
    }

    public boolean isLoading() {
        return goesDown || progress < 1.0D;
    }

    // --- render data (old RenderCraneConsole) --------------------------------------------------

    public int centerX() {
        return centerX;
    }

    public int centerY() {
        return centerY;
    }

    public int centerZ() {
        return centerZ;
    }

    public int spanFront() {
        return spanF;
    }

    public int spanBack() {
        return spanB;
    }

    public int spanLeft() {
        return spanL;
    }

    public int spanRight() {
        return spanR;
    }

    public int craneHeight() {
        return height;
    }

    public int craneRotationOffset() {
        return craneRotationOffset;
    }

    @Nullable
    private AABB renderBounds;
    @Nullable
    private Direction renderBoundsFacing;

    /** 2x2x3 model: cull by the whole console, not by the master's single block. */
    @Override
    public AABB getRenderBoundingBox() {
        Direction facing = getBlockState().hasProperty(RbmkCraneConsoleBlock.FACING)
            ? getBlockState().getValue(RbmkCraneConsoleBlock.FACING) : Direction.EAST;
        if (renderBounds == null || renderBoundsFacing != facing) {
            renderBounds = RbmkConsoleStructure.bounds(worldPosition, facing,
                RbmkConsoleStructure.CRANE_CELLS);
            renderBoundsFacing = facing;
        }
        return renderBounds;
    }

    public double posFront() {
        return posFront;
    }

    public double posLeft() {
        return posLeft;
    }

    public double progress() {
        return progress;
    }

    // --- menu data -----------------------------------------------------------------------------

    public int posFrontMilli() {
        return (int) Math.round(posFront * 1_000.0D);
    }

    public int posLeftMilli() {
        return (int) Math.round(posLeft * 1_000.0D);
    }

    public int progressMilli() {
        return (int) Math.round(progress * 1_000.0D);
    }

    public boolean hasItemLoaded() {
        return !loadedItem.isEmpty();
    }

    public double loadedHeat() {
        return loadedItem.isEmpty() ? 0.0D
            : org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.getHullHeat(loadedItem);
    }

    public double loadedEnrichment() {
        return loadedItem.isEmpty() ? 0.0D
            : org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod.getEnrichment(loadedItem);
    }

    public String loadedName() {
        return loadedItem.isEmpty() ? "" : loadedItem.getHoverName().getString();
    }

    // --- persistence / client ------------------------------------------------------------------

    private void syncNow() {
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("rbmkCraneSetUp", setUpCrane);
        tag.putInt("rbmkCraneCenterX", centerX);
        tag.putInt("rbmkCraneCenterY", centerY);
        tag.putInt("rbmkCraneCenterZ", centerZ);
        tag.putInt("rbmkCraneSpanF", spanF);
        tag.putInt("rbmkCraneSpanB", spanB);
        tag.putInt("rbmkCraneSpanL", spanL);
        tag.putInt("rbmkCraneSpanR", spanR);
        tag.putInt("rbmkCraneHeight", height);
        tag.putInt("rbmkCraneRotation", craneRotationOffset);
        tag.putDouble("rbmkCraneFront", posFront);
        tag.putDouble("rbmkCraneLeft", posLeft);
        tag.putDouble("rbmkCraneProgress", progress);
        tag.putBoolean("rbmkCraneDown", goesDown);
        if (!loadedItem.isEmpty()) {
            tag.put("rbmkCraneHeld", loadedItem.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        setUpCrane = tag.getBoolean("rbmkCraneSetUp");
        centerX = tag.getInt("rbmkCraneCenterX");
        centerY = tag.getInt("rbmkCraneCenterY");
        centerZ = tag.getInt("rbmkCraneCenterZ");
        spanF = tag.getInt("rbmkCraneSpanF");
        spanB = tag.getInt("rbmkCraneSpanB");
        spanL = tag.getInt("rbmkCraneSpanL");
        spanR = tag.getInt("rbmkCraneSpanR");
        height = tag.contains("rbmkCraneHeight") ? tag.getInt("rbmkCraneHeight") : 7;
        craneRotationOffset = tag.getInt("rbmkCraneRotation");
        posFront = tag.getDouble("rbmkCraneFront");
        posLeft = tag.getDouble("rbmkCraneLeft");
        progress = tag.contains("rbmkCraneProgress")
            ? tag.getDouble("rbmkCraneProgress") : 1.0D;
        goesDown = tag.getBoolean("rbmkCraneDown");
        loadedItem = tag.contains("rbmkCraneHeld")
            ? ItemStack.of(tag.getCompound("rbmkCraneHeld")) : ItemStack.EMPTY;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void dropContents() {
        if (level != null && !loadedItem.isEmpty()) {
            Block.popResource(level, worldPosition, loadedItem);
            loadedItem = ItemStack.EMPTY;
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_crane_console");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkCraneConsoleMenu(id, inventory, this);
    }
}
