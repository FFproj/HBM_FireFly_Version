package org.ffp.hbm1201nuclear.common.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Forge capability carrying {@link HbmPlayerProps} on every {@link Player}.
 *
 * <p>The capability exists on both sides: the server owns the authoritative copy (toggles, stamina,
 * dash cooldown), and the client keeps a mirror of the toggles so jetpack thrust can be predicted
 * locally the way the old {@code onArmorTick} did.</p>
 */
public final class PlayerPropsCapability {

    public static final Capability<HbmPlayerProps> CAPABILITY =
        CapabilityManager.get(new CapabilityToken<>() {});

    private PlayerPropsCapability() {}

    /** The props of a player, or {@code null} for fake/other-mod players without the capability. */
    @Nullable
    public static HbmPlayerProps get(Entity entity) {
        if (!(entity instanceof Player)) return null;
        return entity.getCapability(CAPABILITY, null).orElse(null);
    }

    /** Forge {@code AttachCapabilitiesEvent} helper. */
    public static Provider createProvider() {
        return new Provider();
    }

    public static final class Provider implements ICapabilitySerializable<CompoundTag> {

        private final HbmPlayerProps props = new HbmPlayerProps();
        private final LazyOptional<HbmPlayerProps> optional = LazyOptional.of(() -> props);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                          @Nullable Direction side) {
            return cap == CAPABILITY ? optional.cast() : LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            return props.serializeNBT();
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            props.deserializeNBT(nbt);
        }

        public HbmPlayerProps props() {
            return props;
        }

        public void invalidate() {
            optional.invalidate();
        }
    }
}
