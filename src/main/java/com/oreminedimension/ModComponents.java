package com.oreminedimension;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Data components of the mod.
 */
public final class ModComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, OreMineDimension.MODID);

    /**
     * Present only while the Beacon Vector is bound to a running expedition (the blue lantern).
     * A stack without this component is the red lantern.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> BEACON_BOUND =
            COMPONENTS.register("beacon_bound", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    private ModComponents() {
    }
}
