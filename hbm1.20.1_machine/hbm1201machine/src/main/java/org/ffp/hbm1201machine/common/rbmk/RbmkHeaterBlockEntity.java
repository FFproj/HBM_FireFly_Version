package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkTickContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.ffp.hbm1201machine.common.menu.RbmkHeaterMenu;
import org.ffp.hbm1201machine.common.ror.IRORInfo;
import org.ffp.hbm1201machine.common.ror.IRORValueProvider;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * RBMK heat exchanger (old {@code rbmk_heater}): consumes column heat to heat an input fluid.
 * Both tanks are generic so the first fill selects the recipe; supported pairs mirror the
 * first-party {@code FT_Heatable} steps that exist in the port.
 */
public class RbmkHeaterBlockEntity extends RbmkFluidColumnBlockEntity
    implements MenuProvider, IRORValueProvider {

    public static final int CAPACITY = 16_000;
    public static final int MAX_MB_PER_TICK = 50;
    public static final double HEAT_FLOOR = 100.0D;

    private record Pair(String input, String output, int inputAmount, int outputAmount,
                        double heatPerInput) {}

    private static final List<Pair> PAIRS = List.of(
        new Pair("coolant", "coolant_hot", 1, 1, 4.0D),
        new Pair("water", "steam", 1, 1, 0.1D),
        new Pair("steam", "hotsteam", 1, 10, 0.1D),
        new Pair("hotsteam", "superhotsteam", 1, 10, 0.1D),
        new Pair("superhotsteam", "ultrahotsteam", 1, 10, 0.1D)
    );

    public RbmkHeaterBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    protected HbmFluidTank createFeedTank() {
        return new HbmFluidTank(null, CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    }

    @Override
    protected HbmFluidTank createProductTank() {
        return new HbmFluidTank(null, CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    }

    @Override
    public void onReactorTick(RbmkReactorView view, RbmkTickContext context) {
        super.onReactorTick(view, context);
        if (level == null || level.isClientSide || heat <= HEAT_FLOOR) return;

        if (feed.getFluidStack().isEmpty()) return;
        Pair pair = findPair(feed.getFluidStack().getFluid());
        if (pair == null) return;
        Fluid output = fluid(pair.output());
        if (output == null) return;

        if (product.getAmount() > 0) {
            if (product.getFluidStack().getFluid() != output) return;
        } else {
            product.setFluid(output);
        }

        int inputOps = feed.getAmount() / pair.inputAmount();
        int outputOps = (product.getCapacity() - product.getAmount()) / pair.outputAmount();
        int heatOps = (int) Math.floor((heat - HEAT_FLOOR) / pair.heatPerInput());
        int rateOps = MAX_MB_PER_TICK / pair.inputAmount();
        int ops = Math.min(rateOps, Math.min(inputOps, Math.min(outputOps, heatOps)));
        if (ops <= 0) return;

        feed.setAmount(feed.getAmount() - pair.inputAmount() * ops);
        product.addInternal(pair.outputAmount() * ops);
        heat -= pair.heatPerInput() * ops;
        if (heat < 20.0D) heat = 20.0D;
        setChanged();
    }

    private static @Nullable Pair findPair(Fluid input) {
        for (Pair pair : PAIRS) {
            Fluid candidate = fluid(pair.input());
            if (candidate != null && candidate == input) return pair;
        }
        return null;
    }

    private static @Nullable Fluid fluid(String path) {
        if ("water".equals(path)) return Fluids.WATER;
        return RbmkFluids.of(path);
    }

    // --- ROR values (old TileEntityRBMKHeater) -------------------------------------------------

    @Override
    public String[] getFunctionInfo() {
        return new String[] {
            IRORInfo.PREFIX_VALUE + "in",
            IRORInfo.PREFIX_VALUE + "out"
        };
    }

    @Override
    public @Nullable String provideRORValue(String name) {
        if ((IRORInfo.PREFIX_VALUE + "in").equals(name)) {
            return Integer.toString(feed.getAmount());
        }
        if ((IRORInfo.PREFIX_VALUE + "out").equals(name)) {
            return Integer.toString(product.getAmount());
        }
        return null;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_heater");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkHeaterMenu(id, inventory, this);
    }
}
