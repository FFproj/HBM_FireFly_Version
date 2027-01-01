package org.ffp.hbm1201machine.common.reactor.albion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.recipe.ParticleAcceleratorRecipe;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityPADetector}: the end of the line. A perfectly focused particle pays 100k FE
 * and is matched against the accelerator recipes. Slots 1/2 hold empty capsules that package the
 * outputs; slots 3/4 receive the products.
 */
public class PaDetectorBlockEntity extends PaBlockEntity {

    public static final long USAGE = 100_000L;
    public static final int SLOT_CONTAINER_A = 1;
    public static final int SLOT_CONTAINER_B = 2;
    public static final int SLOT_OUTPUT_A = 3;
    public static final int SLOT_OUTPUT_B = 4;

    public PaDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PA_DETECTOR.get(), pos, state, 1_000_000L, 5);
    }

    @Override
    public net.minecraft.world.inventory.MenuType<?> menuType() {
        return org.ffp.hbm1201machine.common.init.ModMenus.PA_DETECTOR.get();
    }

    @Override
    public boolean canParticleEnter(PaParticle particle, Direction dir, BlockPos pos) {
        return dir == beamDir();
    }

    @Override
    public void onEnter(PaParticle particle, Direction dir) {
        particle.invalid = true;

        if (particle.defocus > 0) {
            particle.crash(PaState.CRASH_DEFOCUS);
            return;
        }
        if (storedEnergy() < USAGE) {
            particle.crash(PaState.CRASH_NOPOWER);
            return;
        }
        if (!isCool()) {
            particle.crash(PaState.CRASH_NOCOOL);
            return;
        }
        consumeEnergy(USAGE);

        if (level == null) {
            particle.crash(PaState.CRASH_NORECIPE);
            return;
        }
        for (ParticleAcceleratorRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.PARTICLE_ACCELERATOR.get())) {
            if (!recipe.matchesInputs(particle.input1, particle.input2)) continue;

            if (particle.momentum < recipe.momentum()) {
                particle.crash(PaState.CRASH_UNDERSPEED);
                return;
            }
            if (canAccept(recipe)) {
                applyOutputs(recipe);
            }
            particle.crash(PaState.SUCCESS);
            return;
        }
        particle.crash(PaState.CRASH_NORECIPE);
    }

    private void applyOutputs(ParticleAcceleratorRecipe recipe) {
        ItemStack container1 = recipe.output1().getCraftingRemainingItem();
        if (!container1.isEmpty()) inventory().extractItem(SLOT_CONTAINER_A, 1, false);
        addOutput(SLOT_OUTPUT_A, recipe.output1());

        ItemStack output2 = recipe.output2();
        if (output2 != null) {
            ItemStack container2 = output2.getCraftingRemainingItem();
            if (!container2.isEmpty()) inventory().extractItem(SLOT_CONTAINER_B, 1, false);
            addOutput(SLOT_OUTPUT_B, output2);
        }
    }

    private void addOutput(int slot, ItemStack output) {
        ItemStack existing = inventory().getStackInSlot(slot);
        if (existing.isEmpty()) {
            inventory().setStackInSlot(slot, output.copy());
        } else if (ItemStack.isSameItemSameTags(existing, output)) {
            existing.grow(output.getCount());
            inventory().setStackInSlot(slot, existing);
        }
        setChanged();
    }

    private boolean canAccept(ParticleAcceleratorRecipe recipe) {
        if (!checkSlot(recipe.output1(), SLOT_CONTAINER_A, SLOT_OUTPUT_A)) return false;
        ItemStack output2 = recipe.output2();
        return output2 == null || checkSlot(output2, SLOT_CONTAINER_B, SLOT_OUTPUT_B);
    }

    private boolean checkSlot(ItemStack output, int containerSlot, int outputSlot) {
        if (output.isEmpty()) return true;
        ItemStack existing = inventory().getStackInSlot(outputSlot);
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameTags(existing, output)) return false;
            if (existing.getCount() + output.getCount() > existing.getMaxStackSize()) return false;
        }
        ItemStack container = output.getCraftingRemainingItem();
        if (!container.isEmpty()) {
            ItemStack slot = inventory().getStackInSlot(containerSlot);
            if (slot.isEmpty() || !ItemStack.isSameItemSameTags(slot, container)) return false;
        }
        return true;
    }

    @Override
    public BlockPos getExitPos(PaParticle particle) {
        return null;
    }

    @Override
    protected void machineTick() {
        sync();
    }
}
