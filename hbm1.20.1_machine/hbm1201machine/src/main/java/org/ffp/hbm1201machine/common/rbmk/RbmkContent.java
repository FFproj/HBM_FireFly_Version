package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkBurnFunction;
import com.fireflytech.core.api.rbmk.RbmkDepletionFunction;
import com.fireflytech.core.api.rbmk.RbmkFuelDefinition;
import com.fireflytech.core.api.rbmk.RbmkFuels;
import com.fireflytech.core.api.rbmk.RbmkNeutronType;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod;

/**
 * Built-in R1 fuel definitions and the item-stack bridge. Values are the old
 * {@code ItemRBMKRod} registrations for UEU/MEU/HEU-235 plus the Po210Be neutron source that
 * makes a cold reactor startable.
 */
public final class RbmkContent {

    public static final ResourceLocation UEU = id("rbmk_fuel_ueu");
    public static final ResourceLocation MEU = id("rbmk_fuel_meu");
    public static final ResourceLocation HEU235 = id("rbmk_fuel_heu235");
    public static final ResourceLocation PO210BE = id("rbmk_fuel_po210be");

    public static final RbmkFuelDefinition UEU_DEFINITION = new RbmkFuelDefinition(UEU,
        100_000_000.0D, 15.0D, 0.0D,
        RbmkBurnFunction.LOG_TEN, RbmkDepletionFunction.RAISING_SLOPE,
        0.5D, 50.0D, 0.65D, 0.02D, 2_865.0D,
        RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x868D82, 0.0D, 0.0D);

    public static final RbmkFuelDefinition MEU_DEFINITION = new RbmkFuelDefinition(MEU,
        100_000_000.0D, 20.0D, 0.0D,
        RbmkBurnFunction.LOG_TEN, RbmkDepletionFunction.RAISING_SLOPE,
        0.5D, 50.0D, 0.65D, 0.02D, 2_865.0D,
        RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x868D82, 0.0D, 0.0D);

    public static final RbmkFuelDefinition HEU235_DEFINITION = new RbmkFuelDefinition(HEU235,
        100_000_000.0D, 50.0D, 0.0D,
        RbmkBurnFunction.SQUARE_ROOT, RbmkDepletionFunction.GENTLE_SLOPE,
        0.5D, 50.0D, 1.0D, 0.02D, 2_865.0D,
        RbmkNeutronType.SLOW, RbmkNeutronType.FAST, 0x868D82, 0.0D, 0.0D);

    /** Old Po210Be neutron source: PASSIVE, selfRate 50; the R1 starter rod. */
    public static final RbmkFuelDefinition PO210BE_DEFINITION = new RbmkFuelDefinition(PO210BE,
        25_000_000.0D, 0.0D, 50.0D,
        RbmkBurnFunction.PASSIVE, RbmkDepletionFunction.LINEAR,
        0.0D, 50.0D, 0.1D, 0.05D, 1_287.0D,
        RbmkNeutronType.SLOW, RbmkNeutronType.SLOW, 0x563A26, 0.0D, 0.0D);

    private static boolean registered;

    private RbmkContent() {}

    private static ResourceLocation id(String path) {
        return new ResourceLocation("hbm1201machine", path);
    }

    /** Called once from common setup. */
    public static synchronized void register() {
        if (registered) return;
        registered = true;
        RbmkFuels.register(UEU_DEFINITION);
        RbmkFuels.register(MEU_DEFINITION);
        RbmkFuels.register(HEU235_DEFINITION);
        RbmkFuels.register(PO210BE_DEFINITION);
        for (RbmkFuelCatalog.Spec spec : RbmkFuelCatalog.extra()) {
            RbmkFuels.register(spec.definition());
        }
        RbmkFuels.setStackLookup(stack -> {
            if (stack.getItem() instanceof ItemRbmkFuelRod rod) return rod.definition();
            return null;
        });
    }
}
