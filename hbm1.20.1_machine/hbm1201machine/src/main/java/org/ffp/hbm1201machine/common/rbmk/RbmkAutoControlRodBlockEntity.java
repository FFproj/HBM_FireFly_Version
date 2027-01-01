package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkControlLogic;
import com.fireflytech.core.api.rbmk.RbmkControlRod;
import com.fireflytech.core.api.rbmk.RbmkReactorView;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.menu.RbmkAutoControlMenu;
import org.ffp.hbm1201machine.common.ror.IRORInfo;
import org.jetbrains.annotations.Nullable;

/**
 * Old automatic control rod: a heat-to-extraction curve, not a flux regulator. The four GUI
 * values are percentages (level) and column heat units; every tick the block computes the
 * target extraction and converts it to the core's insertion target.
 */
public class RbmkAutoControlRodBlockEntity extends RbmkControlRodBlockEntity
    implements MenuProvider {

    public enum RBMKFunction {
        LINEAR,
        QUAD_UP,
        QUAD_DOWN
    }

    private RBMKFunction function = RBMKFunction.LINEAR;
    private double levelLower;
    private double levelUpper = 100.0D;
    private double heatLower;
    private double heatUpper = 1_000.0D;

    public RbmkAutoControlRodBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public RBMKFunction function() {
        return function;
    }

    public void setFunction(int ordinal) {
        RBMKFunction[] values = RBMKFunction.values();
        if (ordinal < 0 || ordinal >= values.length) return;
        function = values[ordinal];
        setChanged();
    }

    public double levelLower() { return levelLower; }
    public double levelUpper() { return levelUpper; }
    public double heatLower() { return heatLower; }
    public double heatUpper() { return heatUpper; }

    /** Applies the four console/GUI fields and the interpolation mode. */
    public void applyCurve(double levelUpper, double levelLower, double heatUpper,
                           double heatLower, int functionOrdinal) {
        this.levelUpper = clamp(levelUpper, 0.0D, 100.0D);
        this.levelLower = clamp(levelLower, 0.0D, 100.0D);
        this.heatUpper = clamp(heatUpper, 0.0D, 9_999.0D);
        this.heatLower = clamp(heatLower, 0.0D, 9_999.0D);
        setFunction(functionOrdinal);
        setChanged();
    }

    @Override
    public RbmkControlLogic logic() {
        return this::regulate;
    }

    private void regulate(RbmkReactorView view, RbmkControlRod rod) {
        double heat = heat();
        double lowerBound = Math.min(heatLower, heatUpper);
        double upperBound = Math.max(heatLower, heatUpper);
        double fauxLevel;

        if (heat < lowerBound) {
            fauxLevel = levelLower;
        } else if (heat > upperBound) {
            fauxLevel = levelUpper;
        } else {
            double span = heatUpper - heatLower;
            fauxLevel = switch (function) {
                case LINEAR -> {
                    if (Math.abs(span) < 1.0E-9D) yield levelLower;
                    yield (heat - heatLower) * ((levelUpper - levelLower) / span)
                        + levelLower;
                }
                case QUAD_UP -> {
                    if (Math.abs(span) < 1.0E-9D) yield levelLower;
                    yield Math.pow((heat - heatLower) / span, 2.0D)
                        * (levelUpper - levelLower) + levelLower;
                }
                case QUAD_DOWN -> {
                    double downSpan = heatLower - heatUpper;
                    if (Math.abs(downSpan) < 1.0E-9D) yield levelUpper;
                    yield Math.pow((heat - heatUpper) / downSpan, 2.0D)
                        * (levelLower - levelUpper) + levelUpper;
                }
            };
        }

        double extraction = clamp(fauxLevel * 0.01D, 0.0D, 1.0D);
        rod.setTarget(1.0D - extraction);
    }

    /**
     * Old automatic rods were only value providers; they ignored ROR commands because the
     * automatic curve owns the target. Keep that split so a controller cannot fight the curve.
     */
    @Override
    public String[] getFunctionInfo() {
        return new String[] {IRORInfo.PREFIX_VALUE + "extraction"};
    }

    @Override
    public @Nullable String runRORFunction(String name, String[] params) {
        return null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("levelLower", levelLower);
        tag.putDouble("levelUpper", levelUpper);
        tag.putDouble("heatLower", heatLower);
        tag.putDouble("heatUpper", heatUpper);
        tag.putInt("function", function.ordinal());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        levelLower = clamp(tag.getDouble("levelLower"), 0.0D, 100.0D);
        levelUpper = tag.contains("levelUpper")
            ? clamp(tag.getDouble("levelUpper"), 0.0D, 100.0D) : 100.0D;
        heatLower = clamp(tag.getDouble("heatLower"), 0.0D, 9_999.0D);
        heatUpper = tag.contains("heatUpper")
            ? clamp(tag.getDouble("heatUpper"), 0.0D, 9_999.0D) : 1_000.0D;
        int ordinal = tag.contains("function") ? tag.getInt("function") : 0;
        RBMKFunction[] values = RBMKFunction.values();
        function = values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }

    private static double clamp(double value, double min, double max) {
        if (!Double.isFinite(value)) return min;
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(reaSim()
            ? "container.hbm1201machine.rbmk_control_reasim_auto"
            : "container.hbm1201machine.rbmk_control_auto");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkAutoControlMenu(id, inventory, this);
    }
}
