package fr.frostbreker.wildupdate.world.structure;

import net.minecraft.block.Block;
import net.minecraft.block.BlockOre;
import net.minecraft.block.BlockRedstoneOre;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Hollows the rock around an Ancient City and flattens the ground under it, as the 1.19 terrain does: each part takes
 * density away above its floor and adds some below. A chunk of 1.12.2 is already filled when a city is built, so the
 * rock is removed where the city outweighs a noise that stands for that density.
 */
final class AncientCityTerrain {
    static final int RADIUS = 12;
    private static final int SIZE = RADIUS * 2;
    private static final float[] FALLOFF = new float[SIZE * SIZE * SIZE];
    private static final double SOLID = 0.2D;
    private static final int LOWEST_Y = 5;

    static {
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    double height = y - RADIUS + 0.5D;
                    double distanceSq = (x - RADIUS) * (x - RADIUS) + height * height + (z - RADIUS) * (z - RADIUS);
                    FALLOFF[(x * SIZE + y) * SIZE + z] = (float) Math.exp(-distanceSq / 16.0D);
                }
            }
        }
    }

    private final int ground;
    private final List<StructureBoundingBox> boxes = new ArrayList<>();
    private final List<BlockPos> junctions = new ArrayList<>();

    private AncientCityTerrain(int ground) {
        this.ground = ground;
    }

    /** The part of the city around this area, or null when there is none. */
    @Nullable
    static AncientCityTerrain of(List<PlacedPiece> pieces, StructureBoundingBox area, int ground) {
        AncientCityTerrain terrain = new AncientCityTerrain(ground);
        StructureBoundingBox around = new StructureBoundingBox(area.minX - RADIUS, area.minY, area.minZ - RADIUS,
                area.maxX + RADIUS, area.maxY, area.maxZ + RADIUS);
        for (PlacedPiece piece : pieces) {
            if (piece.box.intersectsWith(around)) {
                terrain.boxes.add(piece.box);
                for (BlockPos junction : piece.junctions) {
                    if (around.isVecInside(junction)) {
                        terrain.junctions.add(junction);
                    }
                }
            }
        }
        return terrain.boxes.isEmpty() ? null : terrain;
    }

    void shape(World world, StructureBoundingBox area) {
        int minY = Integer.MAX_VALUE;
        int maxY = 0;
        for (StructureBoundingBox box : this.boxes) {
            minY = Math.min(minY, box.minY);
            maxY = Math.max(maxY, box.maxY);
        }
        minY = Math.max(LOWEST_Y, minY - RADIUS);
        maxY += RADIUS;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = area.minX; x <= area.maxX; x++) {
            for (int z = area.minZ; z <= area.maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    double density = this.density(x, y, z);
                    if (Math.abs(density) < 0.01D) {
                        continue;
                    }
                    IBlockState state = world.getBlockState(pos.setPos(x, y, z));
                    boolean fluid = state.getMaterial().isLiquid();
                    if (density < 0.0D && -density > 0.06D + 0.26D * noise(x / 7.0D, y / 5.0D, z / 7.0D)) {
                        if (fluid || isRock(state)) {
                            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2 | 16);
                        }
                    } else if (fluid || density > SOLID && state.getMaterial() == Material.AIR) {
                        // No water or lava next to the hollow, and no hole under the streets
                        world.setBlockState(pos, Blocks.STONE.getDefaultState(), 2 | 16);
                    }
                }
            }
        }
    }

    private static boolean isRock(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.STONE || block == Blocks.DIRT || block == Blocks.GRASS || block == Blocks.GRAVEL || block == Blocks.CLAY
                || block == Blocks.SAND || block == Blocks.SANDSTONE || block == Blocks.OBSIDIAN || block instanceof BlockOre
                || block instanceof BlockRedstoneOre) {
            return true;
        }
        ResourceLocation id = block.getRegistryName();
        return id != null && id.getNamespace().equals("cavesandcliffs");
    }

    private double density(int x, int y, int z) {
        double density = 0.0D;
        for (StructureBoundingBox box : this.boxes) {
            int dx = Math.max(0, Math.max(box.minX - x, x - box.maxX));
            int dy = Math.max(0, Math.max(this.ground - y, y - box.maxY));
            int dz = Math.max(0, Math.max(box.minZ - z, z - box.maxZ));
            density += beard(dx, dy, dz, y - this.ground) * 0.8D;
        }
        for (BlockPos junction : this.junctions) {
            int dy = y - junction.getY();
            density += beard(x - junction.getX(), dy, z - junction.getZ(), dy) * 0.4D;
        }
        return density;
    }

    private static double beard(int dx, int dy, int dz, int aboveFloor) {
        int ix = dx + RADIUS;
        int iy = dy + RADIUS;
        int iz = dz + RADIUS;
        if (ix < 0 || ix >= SIZE || iy < 0 || iy >= SIZE || iz < 0 || iz >= SIZE) {
            return 0.0D;
        }
        double height = aboveFloor + 0.5D;
        double lengthSq = dx * dx + height * height + dz * dz;
        return -height * MathHelper.fastInvSqrt(lengthSq / 2.0D) / 2.0D * FALLOFF[(ix * SIZE + iy) * SIZE + iz];
    }

    /** A smooth noise from 0 to 1. */
    private static double noise(double x, double y, double z) {
        int ix = MathHelper.floor(x);
        int iy = MathHelper.floor(y);
        int iz = MathHelper.floor(z);
        double fx = smooth(x - ix);
        double fy = smooth(y - iy);
        double fz = smooth(z - iz);
        double[] layers = new double[2];
        for (int i = 0; i < 2; i++) {
            double low = lerp(fx, hash(ix, iy, iz + i), hash(ix + 1, iy, iz + i));
            double high = lerp(fx, hash(ix, iy + 1, iz + i), hash(ix + 1, iy + 1, iz + i));
            layers[i] = lerp(fy, low, high);
        }
        return lerp(fz, layers[0], layers[1]);
    }

    private static double smooth(double t) {
        return t * t * t * (t * (t * 6.0D - 15.0D) + 10.0D);
    }

    private static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    private static double hash(int x, int y, int z) {
        long h = x * 374761393L + y * 1103515245L + z * 668265263L;
        h = (h ^ h >>> 13) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFL) / 65535.0D;
    }
}
