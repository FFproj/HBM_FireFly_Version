package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.item.ItemCustomMissile;
import org.ffp.hbm1201machine.common.item.ItemMissilePart;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.FuelType;
import org.ffp.hbm1201machine.common.item.ItemMissilePart.PartType;
import org.ffp.hbm1201machine.common.menu.MissileAssemblyMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityMachineMissileAssembly}: six slots (chip, warhead, fuselage, fins,
 * thruster, output) and the shape/fuel/thrust rules that decide whether the stack can be built.
 *
 * <p>Rules copied from 1.0.27: the warhead's bottom size must match the fuselage's top and its
 * weight must not exceed the thruster's lift; the thruster's top size and fuel must match the
 * fuselage's bottom; fins are optional but must match the fuselage's bottom when present.</p>
 */
public class MissileAssemblyBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOTS = 6;
    public static final int OUTPUT = 5;

    private final AssemblyInventory inventory = new AssemblyInventory();
    private String visualWarhead = "";
    private String visualFuselage = "";
    private String visualStability = "";
    private String visualThruster = "";

    /** Client-only preview data pushed by {@code MissileVisualPacket}. */
    public void setVisualParts(String warhead, String fuselage, String stability,
                               String thruster) {
        this.visualWarhead = warhead;
        this.visualFuselage = fuselage;
        this.visualStability = stability;
        this.visualThruster = thruster;
    }

    public String visualWarhead() {
        return visualWarhead;
    }

    public String visualFuselage() {
        return visualFuselage;
    }

    public String visualStability() {
        return visualStability;
    }

    public String visualThruster() {
        return visualThruster;
    }

    public MissileAssemblyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MISSILE_ASSEMBLY.get(), pos, state);
    }

    public AssemblyInventory inventory() {
        return inventory;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.missile_assembly");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new MissileAssemblyMenu(id, playerInventory, this);
    }

    public void syncToClients() {
        if (level == null || level.isClientSide) return;
        com.fireflytech.core.common.network.Network.CHANNEL.send(
            net.minecraftforge.network.PacketDistributor.ALL.noArg(),
            new org.ffp.hbm1201machine.common.network.MissileVisualPacket(worldPosition,
                org.ffp.hbm1201machine.common.network.MissileVisualPacket
                    .key(inventory.getStackInSlot(1)),
                org.ffp.hbm1201machine.common.network.MissileVisualPacket
                    .key(inventory.getStackInSlot(2)),
                org.ffp.hbm1201machine.common.network.MissileVisualPacket
                    .key(inventory.getStackInSlot(3)),
                org.ffp.hbm1201machine.common.network.MissileVisualPacket
                    .key(inventory.getStackInSlot(4))));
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
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("inventory"));
    }

    // ------------------------------------------------------------------ assembly

    @Nullable
    private ItemMissilePart part(int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        return stack.getItem() instanceof ItemMissilePart part ? part : null;
    }

    public int chipState() {
        ItemMissilePart chip = part(0);
        return chip != null && chip.type == PartType.CHIP ? 1 : 0;
    }

    public int fuselageState() {
        ItemMissilePart fuselage = part(2);
        return fuselage != null && fuselage.type == PartType.FUSELAGE ? 1 : 0;
    }

    /** Old warheadState(): bottom size and weight-vs-thrust, using slots 1/2/4. */
    public int warheadState() {
        ItemMissilePart warhead = part(1);
        ItemMissilePart fuselage = part(2);
        ItemMissilePart thruster = part(4);
        if (warhead == null || fuselage == null || thruster == null) return 0;
        if (warhead.type != PartType.WARHEAD || fuselage.type != PartType.FUSELAGE
            || thruster.type != PartType.THRUSTER) {
            return 0;
        }
        float weight = (Float) warhead.attributes[2];
        float thrust = (Float) thruster.attributes[2];
        return warhead.bottom == fuselage.top && weight <= thrust ? 1 : 0;
    }

    /** Old stabilityState(): -1 = no fins, 0 = wrong fins, 1 = valid fins. */
    public int stabilityState() {
        if (inventory.getStackInSlot(3).isEmpty()) return -1;
        ItemMissilePart fins = part(3);
        ItemMissilePart fuselage = part(2);
        if (fins == null || fuselage == null) return 0;
        return fins.type == PartType.FINS && fins.top == fuselage.bottom ? 1 : 0;
    }

    public int thrusterState() {
        ItemMissilePart thruster = part(4);
        ItemMissilePart fuselage = part(2);
        if (thruster == null || fuselage == null) return 0;
        if (thruster.type != PartType.THRUSTER || fuselage.type != PartType.FUSELAGE) return 0;
        return thruster.top == fuselage.bottom
            && (FuelType) thruster.attributes[0] == (FuelType) fuselage.attributes[0] ? 1 : 0;
    }

    public boolean canBuild() {
        if (!inventory.getStackInSlot(OUTPUT).isEmpty()) return false;
        ItemMissilePart chip = part(0);
        ItemMissilePart warhead = part(1);
        ItemMissilePart fuselage = part(2);
        ItemMissilePart fins = part(3);
        ItemMissilePart thruster = part(4);
        if (chip == null || chip.type != PartType.CHIP) return false;
        if (warhead == null || warhead.type != PartType.WARHEAD) return false;
        if (fuselage == null || fuselage.type != PartType.FUSELAGE) return false;
        if (thruster == null || thruster.type != PartType.THRUSTER) return false;

        float weight = (Float) warhead.attributes[2];
        float lift = (Float) thruster.attributes[2];
        if (warhead.bottom != fuselage.top || weight > lift) return false;
        if (thruster.top != fuselage.bottom) return false;
        if ((FuelType) thruster.attributes[0] != (FuelType) fuselage.attributes[0]) return false;
        return fins == null || (fins.type == PartType.FINS && fins.top == fuselage.bottom);
    }

    public void construct() {
        if (!canBuild()) return;
        ItemStack fins = inventory.getStackInSlot(3);
        ItemStack result = ItemCustomMissile.build(
            inventory.getStackInSlot(0), inventory.getStackInSlot(1),
            inventory.getStackInSlot(2), fins.isEmpty() ? null : fins,
            inventory.getStackInSlot(4));
        inventory.setStackInSlot(OUTPUT, result);
        for (int slot : new int[]{0, 1, 2, 4}) {
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
        if (!fins.isEmpty()) inventory.setStackInSlot(3, ItemStack.EMPTY);
        setChanged();
    }

    /** Six slots with the old type gates; the output slot only accepts extraction. */
    public final class AssemblyInventory extends ItemStackHandler {

        AssemblyInventory() {
            super(SLOTS);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == OUTPUT) return false;
            if (!(stack.getItem() instanceof ItemMissilePart part)) return false;
            return switch (slot) {
                case 0 -> part.type == PartType.CHIP;
                case 1 -> part.type == PartType.WARHEAD;
                case 2 -> part.type == PartType.FUSELAGE;
                case 3 -> part.type == PartType.FINS;
                case 4 -> part.type == PartType.THRUSTER;
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            syncToClients();
        }
    }
}
