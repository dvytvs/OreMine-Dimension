package com.oreminedimension.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/**
 * Minecraft 26.1 - 26.2 adapter for {@link CraterTerrain}.
 */
public class CraterChunkGenerator extends ChunkGenerator {
    public static final MapCodec<CraterChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource),
            CraterTerrain.Settings.CODEC.forGetter(generator -> generator.terrain.settings())
    ).apply(instance, CraterChunkGenerator::new));

    private final CraterTerrain terrain;

    public CraterChunkGenerator(BiomeSource biomeSource, CraterTerrain.Settings settings) {
        super(biomeSource);
        this.terrain = new CraterTerrain(settings);
    }

    public CraterTerrain terrain() {
        return this.terrain;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structureSets, RandomState randomState, long levelSeed) {
        return ChunkGeneratorStructureState.createForFlat(randomState, levelSeed, this.biomeSource, Stream.empty());
    }

    @Override
    public int getMinY() {
        return CraterTerrain.MIN_Y;
    }

    @Override
    public int getGenDepth() {
        return CraterTerrain.GEN_DEPTH;
    }

    @Override
    public int getSeaLevel() {
        return Math.clamp(this.terrain.settings().lavaLevel(), CraterTerrain.MIN_Y, CraterTerrain.MAX_Y);
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor heightAccessor) {
        return this.terrain.surfaceHeight(0, 0) + 2;
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion worldGenRegion) {
        // Hostile and passive mobs are disabled in the OreMine dimensions.
    }

    @Override
    public void addDebugScreenInfo(List<String> result, RandomState randomState, BlockPos feetPos) {
        result.add("OreMine: crater generator, surface=" + this.terrain.surfaceHeight(feetPos.getX(), feetPos.getZ()));
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk) {
        // No vanilla carvers / aquifers in the OreMine dimensions.
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState randomState, ChunkAccess protoChunk) {
        // The surface is written by CraterTerrain.fillChunk, nothing left to do here.
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess centerChunk) {
        this.terrain.fillChunk(centerChunk);
        return CompletableFuture.completedFuture(centerChunk);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor heightAccessor, RandomState randomState) {
        return Math.clamp(this.terrain.surfaceHeight(x, z) + 1, heightAccessor.getMinY(), heightAccessor.getMaxY());
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor heightAccessor, RandomState randomState) {
        int minY = heightAccessor.getMinY();
        int height = heightAccessor.getHeight();
        BlockState[] column = new BlockState[height];
        int surface = this.terrain.surfaceHeight(x, z);
        int lavaLevel = this.terrain.settings().lavaLevel();
        for (int index = 0; index < height; index++) {
            int y = minY + index;
            if (y <= surface) {
                column[index] = this.terrain.blockAt(x, y, z);
            } else if (lavaLevel > minY && y <= lavaLevel) {
                column[index] = Blocks.LAVA.defaultBlockState();
            } else {
                column[index] = Blocks.AIR.defaultBlockState();
            }
        }
        return new NoiseColumn(minY, column);
    }
}
