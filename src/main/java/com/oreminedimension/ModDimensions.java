package com.oreminedimension;

import com.mojang.serialization.MapCodec;
import com.oreminedimension.world.CraterChunkGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Dimensions and the custom chunk generator type of the mod.
 */
public final class ModDimensions {
    public static final ResourceKey<Level> MARS = ResourceKey.create(
            Registries.DIMENSION, Identifier.fromNamespaceAndPath(OreMineDimension.MODID, "mars"));
    public static final ResourceKey<Level> MOON = ResourceKey.create(
            Registries.DIMENSION, Identifier.fromNamespaceAndPath(OreMineDimension.MODID, "moon"));

    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, OreMineDimension.MODID);

    public static final DeferredHolder<MapCodec<? extends ChunkGenerator>, MapCodec<CraterChunkGenerator>> CRATER =
            CHUNK_GENERATORS.register("crater", () -> CraterChunkGenerator.CODEC);

    private ModDimensions() {
    }

    public static boolean isPlanet(ResourceKey<Level> dimension) {
        return MARS.equals(dimension) || MOON.equals(dimension);
    }
}
