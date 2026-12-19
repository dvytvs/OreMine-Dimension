package com.oreminedimension.world;

import java.util.List;
import java.util.Optional;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The version independent part of the crater generator: terrain math, rock strata, lava lakes and
 * ore veins. The {@code CraterChunkGenerator} of every supported Minecraft series only adapts the
 * {@code ChunkGenerator} API to this class, which keeps the whole worldgen identical on 26.1 - 26.4.
 */
public final class CraterTerrain {
    /** Lowest block of every OreMine dimension. Must match the dimension_type json. */
    public static final int MIN_Y = -64;
    /** Total height of every OreMine dimension. Must match the dimension_type json. */
    public static final int GEN_DEPTH = 384;
    public static final int MAX_Y = MIN_Y + GEN_DEPTH - 1;

    private final Settings settings;

    public CraterTerrain(Settings settings) {
        this.settings = settings;
    }

    public Settings settings() {
        return this.settings;
    }

    // ------------------------------------------------------------------------------------------------
    // Terrain shaping
    // ------------------------------------------------------------------------------------------------

    /** Final Y of the topmost solid block of a column. */
    public int surfaceHeight(int worldX, int worldZ) {
        double rolling = this.fbm(worldX * 0.0021, worldZ * 0.0021, 4, this.settings.seed() + 17L);
        double h = this.settings.baseHeight() + this.settings.heightVariation() * rolling;
        h += 3.5 * this.fbm(worldX * 0.021, worldZ * 0.021, 2, this.settings.seed() + 555L);

        double carve = Math.max(this.craterCarve(worldX, worldZ), this.canyonCarve(worldX, worldZ));
        return Math.clamp(Mth.floor(h - carve), MIN_Y + 3, MAX_Y - 12);
    }

    private double craterCarve(int worldX, int worldZ) {
        double scale = this.settings.craterScale();
        double depth = this.settings.craterDepth();
        double carve = this.craterLayer(worldX, worldZ, scale, 0.34, 0.86, depth, 101L);
        carve = Math.max(carve, this.craterLayer(worldX, worldZ, scale * 0.40, 0.22, 0.58, depth * 0.55, 202L));
        carve = Math.max(carve, this.craterLayer(worldX, worldZ, scale * 0.16, 0.18, 0.45, depth * 0.22, 303L));
        return carve;
    }

    /**
     * One layer of craters. The world is split into square cells, every cell contains a single random
     * crater; neighbouring cells are checked so the craters can overlap.
     */
    private double craterLayer(int worldX, int worldZ, double cell, double minRadius, double maxRadius, double maxDepth, long salt) {
        if (cell < 8.0) {
            return 0.0;
        }
        int cellX = Mth.floor(worldX / cell);
        int cellZ = Mth.floor(worldZ / cell);
        double best = 0.0;
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                int gx = cellX + ox;
                int gz = cellZ + oz;
                long cellSeed = this.settings.seed() * 31L + salt * 131L;
                double r1 = this.random01(gx, gz, cellSeed);
                double r2 = this.random01(gx, gz, cellSeed + 7919L);
                double r3 = this.random01(gx, gz, cellSeed + 15485L);
                // Some cells stay empty so the terrain is not overcrowded.
                if (r1 < 0.15) {
                    continue;
                }
                double centerX = gx * cell + (0.18 + 0.64 * r1) * cell;
                double centerZ = gz * cell + (0.18 + 0.64 * r2) * cell;
                double radius = cell * (minRadius + (maxRadius - minRadius) * r3);
                double depth = maxDepth * (0.55 + 0.45 * this.random01(gx, gz, cellSeed + 23011L));
                double dx = worldX - centerX;
                double dz = worldZ - centerZ;
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance < radius) {
                    double t = distance / radius;
                    best = Math.max(best, depth * Math.pow(1.0 - t * t, 1.55));
                }
            }
        }
        return best;
    }

    private double canyonCarve(int worldX, int worldZ) {
        double scale = this.settings.canyonScale();
        double depth = this.settings.canyonDepth();
        if (scale < 16.0 || depth <= 0.0) {
            return 0.0;
        }
        double carve = this.canyonLayer(worldX, worldZ, scale, depth, 0.055, 606L);
        carve = Math.max(carve, this.canyonLayer(worldX, worldZ, scale * 0.55, depth * 0.7, 0.045, 707L));
        return carve;
    }

    private double canyonLayer(int worldX, int worldZ, double scale, double depth, double halfWidth, long salt) {
        double nx = worldX / scale;
        double nz = worldZ / scale;
        double path = this.fbm(nx, nz, 3, this.settings.seed() + salt);
        double warp = this.fbm(nx * 3.1, nz * 3.1, 2, this.settings.seed() + salt + 91L);
        double distance = Math.abs(path + warp * 0.13);
        if (distance >= halfWidth) {
            return 0.0;
        }
        double t = distance / halfWidth;
        return depth * (1.0 - Math.pow(t, 3.0));
    }
    // ------------------------------------------------------------------------------------------------
    // Chunk filling
    // ------------------------------------------------------------------------------------------------

    /** Picks the rock that belongs at the given position. */
    public BlockState blockAt(int worldX, int y, int worldZ) {
        if (y <= MIN_Y) {
            return this.settings.bedrock();
        }

        Optional<BlockState> deepLayer = this.settings.deepLayer();
        if (deepLayer.isPresent() && y <= this.settings.deepLayerY()) {
            return deepLayer.get();
        }

        List<BlockState> strata = this.settings.strata();
        if (strata.isEmpty()) {
            return Blocks.STONE.defaultBlockState();
        }

        // Warped horizontal strata, so the walls of the craters show the layers of rock.
        double warp = this.fbm(worldX * 0.012, worldZ * 0.012, 2, this.settings.seed() + 4242L);
        double band = (y + warp * 9.0 + 512.0) / this.settings.strataThickness();
        int index = Mth.floor(band);

        // Sprinkle a bit of variation so the layers are not perfectly flat.
        double noise = this.fbm(worldX * 0.05, y * 0.08, worldZ * 0.05, this.settings.seed() + 9876L);
        if (noise > 0.55) {
            index += 1;
        }
        index = Math.floorMod(index, strata.size());
        return strata.get(index);
    }

    /**
     * Fills one chunk: solid rock, lava lakes in the crater bottoms and the ore veins.
     * Only touches the chunk that is passed in, so it is safe for the async worldgen threads.
     */
    public void fillChunk(ChunkAccess chunk) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        ChunkPos chunkPos = chunk.getPos();
        int minY = chunk.getMinY();
        int maxY = minY + chunk.getHeight() - 1;
        int lavaLevel = this.settings.lavaLevel();
        Heightmap oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap worldSurface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockState lava = Blocks.LAVA.defaultBlockState();

        for (int localX = 0; localX < 16; localX++) {
            int worldX = chunkPos.getMinBlockX() + localX;
            for (int localZ = 0; localZ < 16; localZ++) {
                int worldZ = chunkPos.getMinBlockZ() + localZ;
                int surface = this.surfaceHeight(worldX, worldZ);

                for (int y = minY; y <= surface; y++) {
                    BlockState state = this.blockAt(worldX, y, worldZ);
                    chunk.setBlockState(cursor.set(worldX, y, worldZ), state);
                    oceanFloor.update(localX, y, localZ, state);
                    worldSurface.update(localX, y, localZ, state);
                }

                if (lavaLevel > minY) {
                    int top = Math.min(lavaLevel, maxY);
                    for (int y = surface + 1; y <= top; y++) {
                        chunk.setBlockState(cursor.set(worldX, y, worldZ), lava);
                        oceanFloor.update(localX, y, localZ, lava);
                        worldSurface.update(localX, y, localZ, lava);
                    }
                }
            }
        }

        this.placeOres(chunk);
    }

    /**
     * Ore veins. Done here (instead of vanilla ore features) so the worldgen data stays identical
     * across all supported Minecraft versions - the ore feature format changed between 26.2 and 26.3.
     */
    private void placeOres(ChunkAccess chunk) {
        List<OreSpec> ores = this.settings.ores();
        if (ores.isEmpty()) {
            return;
        }
        ChunkPos chunkPos = chunk.getPos();
        int minY = chunk.getMinY();
        int maxY = minY + chunk.getHeight() - 1;
        RandomSource random = RandomSource.create(this.settings.seed() * 31L
                + (long) chunkPos.getMinBlockX() * 341873128712L
                + (long) chunkPos.getMinBlockZ() * 132897987541L);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (OreSpec ore : ores) {
            int ySpan = Math.max(1, ore.maxY() - ore.minY() + 1);
            for (int vein = 0; vein < ore.veins(); vein++) {
                int x = random.nextInt(16);
                int z = random.nextInt(16);
                int y = Math.clamp(ore.minY() + random.nextInt(ySpan), minY + 1, maxY - 1);

                // No veins floating in the air above the terrain.
                if (y > this.surfaceHeight(chunkPos.getMinBlockX() + x, chunkPos.getMinBlockZ() + z)) {
                    continue;
                }

                for (int step = 0; step < ore.size(); step++) {
                    int worldX = chunkPos.getMinBlockX() + x;
                    int worldZ = chunkPos.getMinBlockZ() + z;
                    cursor.set(worldX, y, worldZ);
                    BlockState current = chunk.getBlockState(cursor);
                    BlockState replacement = ore.replacementFor(current);
                    if (replacement != null) {
                        chunk.setBlockState(cursor, replacement);
                    }
                    // Random walk keeps the vein a compact blob inside the chunk.
                    x = Math.clamp(x + random.nextInt(3) - 1, 0, 15);
                    z = Math.clamp(z + random.nextInt(3) - 1, 0, 15);
                    y = Math.clamp(y + random.nextInt(3) - 1, minY + 1, maxY - 1);
                }
            }
        }
    }
    // ------------------------------------------------------------------------------------------------
    // Noise helpers
    // ------------------------------------------------------------------------------------------------

    /** Fractal noise in the range [-1, 1]. */
    private double fbm(double x, double z, int octaves, long seed) {
        double amplitude = 1.0;
        double frequency = 1.0;
        double sum = 0.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            sum += amplitude * (this.valueNoise(x * frequency, z * frequency, seed + i * 1013L) * 2.0 - 1.0);
            norm += amplitude;
            amplitude *= 0.5;
            frequency *= 2.03;
        }
        return norm == 0.0 ? 0.0 : sum / norm;
    }

    /** Variant used for the horizontal strata warp (y is folded into both horizontal axes). */
    private double fbm(double x, double y, double z, long seed) {
        return this.fbm(x + y * 0.37, z + y * 0.61, 2, seed);
    }

    private double valueNoise(double x, double z, long seed) {
        int x0 = Mth.floor(x);
        int z0 = Mth.floor(z);
        double fx = x - x0;
        double fz = z - z0;
        double sx = fx * fx * (3.0 - 2.0 * fx);
        double sz = fz * fz * (3.0 - 2.0 * fz);
        double v00 = this.random01(x0, z0, seed);
        double v10 = this.random01(x0 + 1, z0, seed);
        double v01 = this.random01(x0, z0 + 1, seed);
        double v11 = this.random01(x0 + 1, z0 + 1, seed);
        double a = v00 + (v10 - v00) * sx;
        double b = v01 + (v11 - v01) * sx;
        return a + (b - a) * sz;
    }

    /** Deterministic hash returning a value in [0, 1). */
    private double random01(int x, int z, long seed) {
        long h = seed + x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 30;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 27;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }
    // ------------------------------------------------------------------------------------------------
    // Settings (decoded from the dimension json)
    // ------------------------------------------------------------------------------------------------

    /**
     * Tolerant block state codec: accepts a plain block id ("minecraft:stone") as well as the object
     * form used by older/newer data packs ({"Name": ...} in 26.1-26.2, {"id": ...} in 26.4+).
     * That keeps one single dimension json working on every supported Minecraft version.
     */
    public static final Codec<BlockState> BLOCK_STATE = Codec.either(
            BuiltInRegistries.BLOCK.byNameCodec(),
            Codec.either(
                    RecordCodecBuilder.<Block>create(instance -> instance.group(
                            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("Name").forGetter(block -> block)
                    ).apply(instance, block -> block)),
                    RecordCodecBuilder.<Block>create(instance -> instance.group(
                            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("id").forGetter(block -> block)
                    ).apply(instance, block -> block))
            )
    ).xmap(
            either -> either.map(block -> block, inner -> inner.map(block -> block, block -> block)).defaultBlockState(),
            state -> Either.left(state.getBlock())
    );

    public record Settings(
            int baseHeight,
            int heightVariation,
            int lavaLevel,
            float craterScale,
            float craterDepth,
            float canyonScale,
            float canyonDepth,
            List<BlockState> strata,
            int strataThickness,
            BlockState bedrock,
            Optional<BlockState> deepLayer,
            int deepLayerY,
            long seed,
            List<OreSpec> ores
    ) {
        public static final MapCodec<Settings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.optionalFieldOf("base_height", 80).forGetter(Settings::baseHeight),
                Codec.INT.optionalFieldOf("height_variation", 26).forGetter(Settings::heightVariation),
                Codec.INT.optionalFieldOf("lava_level", MIN_Y).forGetter(Settings::lavaLevel),
                Codec.FLOAT.optionalFieldOf("crater_scale", 190.0F).forGetter(Settings::craterScale),
                Codec.FLOAT.optionalFieldOf("crater_depth", 80.0F).forGetter(Settings::craterDepth),
                Codec.FLOAT.optionalFieldOf("canyon_scale", 320.0F).forGetter(Settings::canyonScale),
                Codec.FLOAT.optionalFieldOf("canyon_depth", 50.0F).forGetter(Settings::canyonDepth),
                CraterTerrain.BLOCK_STATE.listOf().fieldOf("strata").forGetter(Settings::strata),
                Codec.intRange(1, 64).optionalFieldOf("strata_thickness", 9).forGetter(Settings::strataThickness),
                CraterTerrain.BLOCK_STATE.optionalFieldOf("bedrock", Blocks.BEDROCK.defaultBlockState()).forGetter(Settings::bedrock),
                CraterTerrain.BLOCK_STATE.optionalFieldOf("deep_layer").forGetter(Settings::deepLayer),
                Codec.INT.optionalFieldOf("deep_layer_y", MIN_Y - 1).forGetter(Settings::deepLayerY),
                Codec.LONG.optionalFieldOf("seed", 1123581321L).forGetter(Settings::seed),
                OreSpec.CODEC.listOf().optionalFieldOf("ores", List.of()).forGetter(Settings::ores)
        ).apply(instance, Settings::new));
    }

    /** One ore type: how many veins per chunk, how big they are, where they spawn and what they replace. */
    public record OreSpec(int veins, int size, int minY, int maxY, List<OreTarget> targets) {
        public static final Codec<OreSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(0, 64).fieldOf("veins").forGetter(OreSpec::veins),
                Codec.intRange(1, 64).fieldOf("size").forGetter(OreSpec::size),
                Codec.INT.optionalFieldOf("min_y", MIN_Y).forGetter(OreSpec::minY),
                Codec.INT.optionalFieldOf("max_y", MAX_Y).forGetter(OreSpec::maxY),
                OreTarget.CODEC.listOf().fieldOf("targets").forGetter(OreSpec::targets)
        ).apply(instance, OreSpec::new));

        /** @return the ore block that replaces {@code current}, or {@code null} if it is not a valid host. */
        public BlockState replacementFor(BlockState current) {
            for (OreTarget target : this.targets) {
                for (BlockState replaceable : target.replaceable()) {
                    if (current.is(replaceable.getBlock())) {
                        return target.state();
                    }
                }
            }
            return null;
        }
    }

    /** The ore block and the list of blocks it may replace. */
    public record OreTarget(BlockState state, List<BlockState> replaceable) {
        public static final Codec<OreTarget> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                CraterTerrain.BLOCK_STATE.fieldOf("state").forGetter(OreTarget::state),
                CraterTerrain.BLOCK_STATE.listOf().fieldOf("replaceable").forGetter(OreTarget::replaceable)
        ).apply(instance, OreTarget::new));
    }
}
