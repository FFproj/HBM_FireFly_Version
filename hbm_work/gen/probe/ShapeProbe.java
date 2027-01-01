import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.init.MachineShapes;

public final class ShapeProbe {
    public static void main(String[] args) {
        String[] names = {"heater_oilburner", "heater_heatex", "furnace_iron", "furnace_steel", "heater_firebox", "heater_oven"};
        Direction[] dirs = {Direction.SOUTH, Direction.EAST, Direction.NORTH, Direction.WEST};
        for (String name : names) {
            try {
                var provider = MachineShapes.provider(name);
                for (Direction dir : dirs) {
                    VoxelShape shape = provider.shape(dir);
                    System.out.println(name + " " + dir + " " + (shape == null ? "null" : shape.toAabbs()));
                }
            } catch (Throwable t) {
                System.out.println(name + " ERROR " + t);
            }
        }
    }
}
