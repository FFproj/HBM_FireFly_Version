package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkCraneConsoleBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Crane console GUI: four movement buttons, load cycle and a rotation control. */
public class RbmkCraneConsoleMenu extends BaseMenu {

    public static final int BUTTON_UP = 0;
    public static final int BUTTON_DOWN = 1;
    public static final int BUTTON_LEFT = 2;
    public static final int BUTTON_RIGHT = 3;
    public static final int BUTTON_LOAD = 4;
    public static final int BUTTON_ROTATE = 5;

    private final RbmkCraneConsoleBlockEntity be;
    private final ContainerData data;
    private final MenuDataBuilder.Handle setUp;
    private final MenuDataBuilder.Handle front;
    private final MenuDataBuilder.Handle left;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle loaded;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle enrichment;
    private final MenuDataBuilder.Handle targetX;
    private final MenuDataBuilder.Handle targetZ;

    public RbmkCraneConsoleMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkCraneConsoleBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkCraneConsoleMenu(int windowId, Inventory inventory,
                                @Nullable RbmkCraneConsoleBlockEntity be) {
        super(ModMenus.RBMK_CRANE_CONSOLE.get(), windowId);
        this.be = be;
        boolean client = be == null || be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.setUp = builder.intValue(() -> be == null || !be.isSetUp() ? 0 : 1);
        this.front = builder.intValue(() -> be == null ? 0 : be.posFrontMilli());
        this.left = builder.intValue(() -> be == null ? 0 : be.posLeftMilli());
        this.progress = builder.intValue(() -> be == null ? 1_000 : be.progressMilli());
        this.loaded = builder.intValue(() -> be == null || !be.hasItemLoaded() ? 0 : 1);
        this.heat = builder.intValue(() -> be == null ? 0 : (int) be.loadedHeat());
        this.enrichment = builder.intValue(() -> be == null ? 0
            : (int) (be.loadedEnrichment() * 1_000.0D));
        this.targetX = builder.intValue(() -> be == null ? 0 : be.targetPos().getX());
        this.targetZ = builder.intValue(() -> be == null ? 0 : be.targetPos().getZ());
        this.data = builder.build();
        addDataSlots(data);
        addPlayerInventory(inventory, 84, 142);
    }

    @Override
    public boolean stillValid(Player player) {
        return RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null) return false;
        switch (id) {
            case BUTTON_UP -> be.moveUp();
            case BUTTON_DOWN -> be.moveDown();
            case BUTTON_LEFT -> be.moveLeft();
            case BUTTON_RIGHT -> be.moveRight();
            case BUTTON_LOAD -> be.load();
            case BUTTON_ROTATE -> be.rotate();
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public boolean setUp() { return data.get(setUp.index()) != 0; }
    public int front() { return data.get(front.index()); }
    public int left() { return data.get(left.index()); }
    public int progress() { return data.get(progress.index()); }
    public boolean hasItemLoaded() { return data.get(loaded.index()) != 0; }
    public int heat() { return data.get(heat.index()); }
    public int enrichment() { return data.get(enrichment.index()); }
    public int targetX() { return data.get(targetX.index()); }
    public int targetZ() { return data.get(targetZ.index()); }
}
