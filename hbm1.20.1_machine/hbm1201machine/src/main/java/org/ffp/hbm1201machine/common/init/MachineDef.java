package org.ffp.hbm1201machine.common.init;

import com.fireflytech.core.api.machine.MachineDefinition;
import com.fireflytech.core.api.machine.MachineRole;

/**
 * Immutable description of one skeleton-landed machine. The {@code name} is both the block/item
 * registry id and the model/texture/lang key ({@code hbm1201machine:<name>}); the {@link MachineRole}
 * fixes the shape of the FE storage.
 *
 * <p>{@code energyCapacity}/{@code energyRate} are optional per-machine overrides: {@code 0} means
 * "use the role default". Machines with asymmetric transfer (batteries: slow provider, fast
 * receiver) use the five-argument constructor; ordinary machines keep receive == extract.
 */
public final class MachineDef implements MachineDefinition {

    private final String name;
    private final MachineRole role;
    private final long energyCapacity;
    private final long energyRate;
    private final long energyReceiveRate;
    private final long energyExtractRate;

    /** Role-default energy shape (legacy 135 entries). */
    public MachineDef(String name, MachineRole role) {
        this(name, role, 0L, 0L);
    }

    public MachineDef(String name, MachineRole role, long energyCapacity, long energyRate) {
        this(name, role, energyCapacity, energyRate, energyRate);
    }

    public MachineDef(String name, MachineRole role, long energyCapacity,
                      long energyReceiveRate, long energyExtractRate) {
        this.name = name;
        this.role = role;
        this.energyCapacity = energyCapacity;
        this.energyRate = Math.max(energyReceiveRate, energyExtractRate);
        this.energyReceiveRate = energyReceiveRate;
        this.energyExtractRate = energyExtractRate;
    }

    public String name() {
        return name;
    }

    public MachineRole role() {
        return role;
    }

    @Override
    public String id() {
        return name;
    }

    @Override
    public long energyCapacity() {
        return energyCapacity;
    }

    @Override
    public long energyRate() {
        return energyRate;
    }

    @Override
    public long energyReceiveRate() {
        return energyReceiveRate;
    }

    @Override
    public long energyExtractRate() {
        return energyExtractRate;
    }

    @Override
    public boolean hasEnergy() {
        return role != MachineRole.PASSIVE;
    }
}
