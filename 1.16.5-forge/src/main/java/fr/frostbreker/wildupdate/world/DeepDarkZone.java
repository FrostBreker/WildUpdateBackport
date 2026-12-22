package fr.frostbreker.wildupdate.world;

import net.minecraft.util.math.BlockPos;

/**
 * Deterministic 2D noise-defined Deep Dark underground zone for 1.16.5 (PLAN 06 & PLAN 07):
 * Y in [1, 20], ~25% Overworld coverage.
 */
public final class DeepDarkZone {
    public static final int MIN_Y = 1;
    public static final int MAX_Y = 20;
    private static final double SCALE = 1.0D / 256.0D;
    private static final double THRESHOLD = 0.35D;

    private DeepDarkZone() {
    }

    public static boolean isDeepDark(long seed, BlockPos pos) {
        return isDeepDark(seed, pos.getX(), pos.getY(), pos.getZ());
    }

    public static boolean isDeepDark(long seed, int x, int y, int z) {
        if (y < MIN_Y || y > MAX_Y) {
            return false;
        }
        return isDeepDarkColumn(seed, x, z);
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
