package fr.frostbreker.wildupdate.world;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModWorldGen;
import fr.frostbreker.wildupdate.mixin.BiomeContainerAccessor;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SharedSeedRandom;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeContainer;
import net.minecraft.world.biome.Biomes;
import net.minecraft.world.biome.provider.BiomeProvider;
import net.minecraft.world.chunk.IChunk;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.NoiseChunkGenerator;
import net.minecraft.world.gen.settings.StructureSeparationSettings;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Where the Deep Dark is: about a quarter of the overworld outside the oceans, from height 4 to 31.
 *
 * <p>A chunk of 1.16.5 stores its biomes in cells of 4x4x4 blocks, but the overworld only reads the lowest layer. The
 * Deep Dark is written in the layers above it, and {@code BiomeManagerMixin} returns it for the positions it covers.
 * Caves and Cliffs Backport does the same for its cave biomes, with the same mark, so that both mods work together.
 */
public final class DeepDarkZone {
    public static final ResourceLocation DEEP_DARK = WildUpdateMod.id("deep_dark");
    /** No biome of a real terrain has this depth: it marks the biomes that only exist underground. */
    public static final float CAVE_DEPTH = -7.25F;
    public static final int MIN_Y = 4;
    public static final int MAX_Y = 31;
    private static final int CITY_RADIUS = 112;
    private static final double SCALE = 1.0D / 256.0D;
    private static final double THRESHOLD = 0.35D;
    private static final Map<BiomeProvider, Boolean> OVERWORLDS = Collections.synchronizedMap(new WeakHashMap<>());

    private DeepDarkZone() {
    }

    public static boolean isCaveBiome(@Nullable Biome biome) {
        return biome != null && biome.getDepth() == CAVE_DEPTH;
    }

    public static boolean isDeepDark(Biome biome) {
        return isCaveBiome(biome) && DEEP_DARK.equals(biome.getRegistryName());
    }

    /** In the Deep Dark or in the rock right above it, where the roofs of an Ancient City can be. */
    public static boolean isAroundDeepDark(IWorldReader level, BlockPos pos) {
        return pos.getY() <= MAX_Y + 20 && isDeepDark(level.getBiome(new BlockPos(pos.getX(), MAX_Y >> 1, pos.getZ())));
    }

    private static boolean isOcean(Biome surface) {
        return surface.getDepth() <= -0.9F && !isCaveBiome(surface);
    }

    /** True for a normal terrain that has the plains: the overworld, and not the nether, the end or a flat world. */
    public static boolean isOverworld(ChunkGenerator generator) {
        if (!(generator instanceof NoiseChunkGenerator)) {
            return false;
        }
        return OVERWORLDS.computeIfAbsent(generator.getBiomeSource(), provider -> {
            for (Biome biome : provider.possibleBiomes()) {
                if (Biomes.PLAINS.location().equals(biome.getRegistryName())) {
                    return true;
                }
            }
            return false;
        });
    }

    /** Writes the Deep Dark in the biome cells of a new chunk. */
    public static void fill(long seed, Registry<Biome> registry, IChunk chunk) {
        BiomeContainer container = chunk.getBiomes();
        Biome deepDark = registry.get(DEEP_DARK);
        if (container == null || deepDark == null || !BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_DEEP_DARK)) {
            return;
        }
        Biome[] biomes = ((BiomeContainerAccessor) container).wildupdate$getBiomes();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        List<ChunkPos> cities = citiesAround(seed, chunk.getPos().x, chunk.getPos().z);
        for (int x = 0; x < 4; x++) {
            for (int z = 0; z < 4; z++) {
                int blockX = minX + (x << 2) + 2;
                int blockZ = minZ + (z << 2) + 2;
                if (!isNearCity(cities, blockX, blockZ)
                        && (isOcean(biomes[(biomes.length >> 4) - 1 << 4 | z << 2 | x]) || !isDeepDarkColumn(seed, blockX, blockZ))) {
                    continue;
                }
                for (int y = MIN_Y >> 2; y <= MAX_Y >> 2; y++) {
                    biomes[y << 4 | z << 2 | x] = deepDark;
                }
            }
        }
    }

    /** The closest Deep Dark, for the locatebiome command. */
    @Nullable
    public static BlockPos locate(long seed, BiomeProvider surface, BlockPos from, int radius) {
        for (int ring = 0; ring <= radius; ring += 16) {
            for (int dx = -ring; dx <= ring; dx += 16) {
                for (int dz = -ring; dz <= ring; dz += Math.abs(dx) == ring || ring == 0 ? 16 : ring * 2) {
                    int x = from.getX() + dx;
                    int z = from.getZ() + dz;
                    if (isDeepDarkColumn(seed, x, z) && !isOcean(surface.getNoiseBiome(x >> 2, 0, z >> 2))) {
                        return new BlockPos(x, 16, z);
                    }
                }
            }
        }
        return null;
    }

    /** The places around this chunk where an Ancient City starts. */
    private static List<ChunkPos> citiesAround(long seed, int chunkX, int chunkZ) {
        List<ChunkPos> cities = new ArrayList<>();
        if (BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ANCIENT_CITY)) {
            StructureSeparationSettings grid = ModWorldGen.ANCIENT_CITY_GRID;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    ChunkPos start = ModWorldGen.ANCIENT_CITY.get().getPotentialFeatureChunk(grid, seed, new SharedSeedRandom(),
                            chunkX + dx * grid.spacing(), chunkZ + dz * grid.spacing());
                    if (isDeepDarkColumn(seed, start.getMinBlockX() + 8, start.getMinBlockZ() + 8)) {
                        cities.add(start);
                    }
                }
            }
        }
        return cities;
    }

    /** The surroundings of an Ancient City belong to the Deep Dark too: no other cave biome grows inside the city. */
    private static boolean isNearCity(List<ChunkPos> cities, int x, int z) {
        for (ChunkPos city : cities) {
            int dx = x - city.getMinBlockX() - 8;
            int dz = z - city.getMinBlockZ() - 8;
            if (dx * dx + dz * dz <= CITY_RADIUS * CITY_RADIUS) {
                return true;
            }
        }
        return false;
    }

    /** Whether some of this chunk can lie in the Deep Dark. */
    public static boolean mayTouch(long seed, int chunkX, int chunkZ) {
        int x = (chunkX << 4) + 8;
        int z = (chunkZ << 4) + 8;
        return isDeepDarkColumn(seed, x, z) || isDeepDarkColumn(seed, x - 8, z - 8) || isNearCity(citiesAround(seed, chunkX, chunkZ), x, z);
    }

    public static boolean isDeepDarkColumn(long seed, int x, int z) {
        double nx = x * SCALE;
        double nz = z * SCALE;
        double n1 = valueNoise2D(seed ^ 0x517CC1B727220A95L, nx, nz);
        double n2 = valueNoise2D(seed ^ 0x9E3779B97F4A7C15L, nx * 2.0D, nz * 2.0D) * 0.5D;
        return (n1 + n2) / 1.5D > THRESHOLD;
    }

    private static double valueNoise2D(long seed, double x, double z) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double ux = fx * fx * (3.0D - 2.0D * fx);
        double uz = fz * fz * (3.0D - 2.0D * fz);

        double a = hash(seed, ix, iz);
        double b = hash(seed, ix + 1, iz);
        double c = hash(seed, ix, iz + 1);
        double d = hash(seed, ix + 1, iz + 1);

        double x1 = a + (b - a) * ux;
        double x2 = c + (d - c) * ux;
        return (x1 + (x2 - x1) * uz) * 2.0D - 1.0D;
    }

    private static double hash(long seed, int x, int z) {
        long h = seed ^ (x * 374761393L) ^ (z * 668265263L);
        h = (h ^ (h >>> 13)) * 1274126177L;
        h = h ^ (h >>> 16);
        return ((h & 0xFFFFFFL) / (double) 0x1000000L);
    }
}
