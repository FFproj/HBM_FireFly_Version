package org.ffp.hbm1201nuclear.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201nuclear.common.block.NukeFstbmbBlock;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.menu.NukeFstbmbMenu;

/**
 * Old {@code TileEntityNukeBalefire}: one balefire egg and one spark/trixite battery.
 *
 * <p>The old tile entity kept {@code timer} (ticks) and {@code started}; the GUI start button set
 * {@code started}, the timer text field set {@code timer = seconds * 20}, and redstone called the
 * block's instant {@code explode}. All three paths are preserved here.</p>
 */
public class NukeFstbmbBlockEntity extends BlockEntity implements MenuProvider {

    public static final int EGG = 0;
    public static final int BATTERY = 1;
    public static final int SLOTS = 2;

    private final SimpleContainer items = new SimpleContainer(SLOTS) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            NukeFstbmbBlockEntity.this.setChanged();
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack removed = super.removeItem(slot, amount);
            setChanged();
            return removed;
        }
    };

    private int timer = NuclearConfig.balefireCountdown;
    private boolean started;

    public NukeFstbmbBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NUKE_FSTBMB.get(), pos, state);
    }

    public Container items() {
        return items;
    }

    public int timerTicks() {
        return timer;
    }

    public int timerSeconds() {
        return (timer + 19) / 20;
    }

    public boolean started() {
        return started;
    }

    public void clear() {
        items.clearContent();
        setChanged();
    }

    /** Old {@code isLoaded}: egg + a battery with charge value 1 or 2. */
    public boolean isLoaded() {
        return hasEgg() && batteryType() > 0;
    }

    public boolean hasEgg() {
        return items.getItem(EGG).is(ModItems.EGG_BALEFIRE.get());
    }

    /** Old {@code getBattery}: 1 = spark, 2 = trixite, 0 = none. */
    public int batteryType() {
        Item spark = org.ffp.hbm1201resource.common.init.ModItems.LEGACY_M5_ITEMS
            .get("battery_spark").get();
        Item trixite = org.ffp.hbm1201resource.common.init.ModItems.LEGACY_M5_ITEMS
            .get("battery_trixite").get();
        ItemStack stack = items.getItem(BATTERY);
        if (stack.is(spark)) return 1;
        if (stack.is(trixite)) return 2;
        return 0;
    }

    /** Old button {@code meta=0}: start the countdown (only while loaded). */
    public void start() {
        if (!isLoaded()) return;
        started = true;
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.UI_BUTTON_CLICK.get(),
                SoundSource.BLOCKS, 1.0F, 1.0F);
            sync();
        }
        setChanged();
    }

    /** Old button {@code meta=1}: the timer text field, 1-999 seconds. */
    public void setTimerSeconds(int seconds) {
        timer = Math.max(1, Math.min(999, seconds)) * 20;
        setChanged();
        if (level != null) sync();
    }

    /** Called from the block ticker; drives the countdown and the old 1 Hz ping. */
    public void serverTick(Level level, BlockPos pos) {
        if (!isLoaded()) {
            if (started) {
                started = false;
                setChanged();
            }
            return;
        }
        if (!started) return;

        timer--;
        if (timer <= 0) {
            NukeFstbmbBlock.detonate(level, pos, this);
            return;
        }
        if (timer % 20 == 0) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_PLING.get(), SoundSource.BLOCKS,
                1.0F, 1.0F);
            sync();
        }
        setChanged();
    }

    /** Pushes timer/started to the client so the GUI can draw them (old networkPackNT(250)). */
    private void sync() {
        if (level == null) return;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201nuclear.nuke_fstbmb");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new NukeFstbmbMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.createTag());
        tag.putInt("timer", timer);
        tag.putBoolean("started", started);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.fromTag(tag.getList("Items", Tag.TAG_COMPOUND));
        if (tag.contains("timer")) timer = tag.getInt("timer");
        started = tag.getBoolean("started");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
