package fr.frostbreker.wildupdate.world;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.world.structure.AncientCity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Where the Deep Dark is: about a quarter of the overworld outside the oceans, from height 4 to 31. The biomes of
 * 1.12.2 have no height, so nothing is written in the world: the place only depends on its seed.
 */
public final class DeepDarkZone {
    public static final int MIN_Y = 4;
    public static final int MAX_Y = 31;
    private static final double SCALE = 1.0D / 256.0D;
    private static final double THRESHOLD = 0.35D;

    public static boolean isDeepDark(World world, BlockPos pos) {
        return pos.getY() >= MIN_Y && pos.getY() <= MAX_Y && isDeepDark(world, pos.getX(), pos.getZ());
    }

    /** Whether the Deep Dark lies under this place. */
    public static boolean isDeepDark(World world, int x, int z) {
        return world.provider.getDimension() == 0 && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_DEEP_DARK)
                && (isDeepDarkColumn(world.getSeed(), x, z) && !isOcean(world, x, z) || AncientCity.isNear(world, x, z));
    }

    /** Does not load the chunk. */
    public static boolean isOcean(World world, int x, int z) {
        return world.getBiomeProvider().getBiome(new BlockPos(x, 0, z)).getBaseHeight() <= -0.9F;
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

    private DeepDarkZone() {
    }
}
