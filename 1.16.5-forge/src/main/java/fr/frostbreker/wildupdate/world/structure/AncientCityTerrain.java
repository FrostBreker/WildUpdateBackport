package fr.frostbreker.wildupdate.world.structure;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.feature.jigsaw.JigsawJunction;
import net.minecraft.world.gen.feature.jigsaw.JigsawPattern;
import net.minecraft.world.gen.feature.structure.AbstractVillagePiece;
import net.minecraft.world.gen.feature.structure.StructurePiece;
import net.minecraftforge.common.Tags;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * What an Ancient City does to the terrain of one chunk. In 1.19 it changes the density of the terrain: less above the
 * floor of its pieces and more below it, fading over 12 blocks. The terrain of 1.16.5 is already made of blocks when a
 * structure is placed, so the rock is removed where the city outweighs a noise that stands for that density.
 */
final class AncientCityTerrain {
    private static final int RADIUS = AncientCityStructure.TERRAIN_MARGIN;
    private static final int SIZE = RADIUS * 2;
    private static final float[] FALLOFF = new float[SIZE * SIZE * SIZE];
    private static final double SOLID = 0.2D;
    private static final int LOWEST_Y = 5;

    static {
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    double height = y - RADIUS + 0.5D;
                    double distanceSqr = (x - RADIUS) * (x - RADIUS) + height * height + (z - RADIUS) * (z - RADIUS);
                    FALLOFF[(x * SIZE + y) * SIZE + z] = (float) Math.exp(-distanceSqr / 16.0D);
                }
            }
        }
    }

    private static final class Piece {
        private final MutableBoundingBox box;
        private final int floorY;

        private Piece(MutableBoundingBox box, int floorY) {
            this.box = box;
            this.floorY = floorY;
        }
    }

    private final List<Piece> pieces;
    private final List<JigsawJunction> junctions;

    private AncientCityTerrain(List<Piece> pieces, List<JigsawJunction> junctions) {
        this.pieces = pieces;
        this.junctions = junctions;
    }

    /** The part of the city around this chunk, or null when there is none. */
    @Nullable
    static AncientCityTerrain of(List<StructurePiece> all, ChunkPos chunkPos) {
        List<Piece> pieces = new ArrayList<>();
        List<JigsawJunction> junctions = new ArrayList<>();
        for (StructurePiece piece : all) {
            if (!piece.isCloseToChunk(chunkPos, RADIUS) || !(piece instanceof AbstractVillagePiece)) {
                continue;
            }
            AbstractVillagePiece poolPiece = (AbstractVillagePiece) piece;
            if (poolPiece.getElement().getProjection() == JigsawPattern.PlacementBehaviour.RIGID) {
                MutableBoundingBox box = poolPiece.getBoundingBox();
                pieces.add(new Piece(box, box.y0 + poolPiece.getGroundLevelDelta()));
            }
            for (JigsawJunction junction : poolPiece.getJunctions()) {
                int x = junction.getSourceX();
                int z = junction.getSourceZ();
                if (x > chunkPos.getMinBlockX() - RADIUS && x < chunkPos.getMaxBlockX() + RADIUS
                        && z > chunkPos.getMinBlockZ() - RADIUS && z < chunkPos.getMaxBlockZ() + RADIUS) {
                    junctions.add(junction);
                }
            }
        }
        return pieces.isEmpty() && junctions.isEmpty() ? null : new AncientCityTerrain(pieces, junctions);
    }

    void shape(ISeedReader level, ChunkPos chunkPos) {
        int minY = Integer.MAX_VALUE;
        int maxY = 0;
        for (Piece piece : this.pieces) {
            minY = Math.min(minY, piece.box.y0);
            maxY = Math.max(maxY, piece.box.y1);
        }
        minY = Math.max(LOWEST_Y, minY - RADIUS);
        maxY += RADIUS;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int x = chunkPos.getMinBlockX(); x <= chunkPos.getMaxBlockX(); x++) {
            for (int z = chunkPos.getMinBlockZ(); z <= chunkPos.getMaxBlockZ(); z++) {
                for (int y = minY; y <= maxY; y++) {
                    double density = this.density(x, y, z);
                    if (Math.abs(density) < 0.01D) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    boolean fluid = !state.getFluidState().isEmpty();
                    if (density < 0.0D && -density > 0.06D + 0.26D * noise(x / 7.0D, y / 5.0D, z / 7.0D)) {
                        if (fluid || isRock(state)) {
                            level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), 2);
                        }
                    } else if (fluid || density > SOLID && state.isAir()) {
                        // No water or lava next to the hollow, and no hole under the streets
                        level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static boolean isRock(BlockState state) {
        if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Tags.Blocks.ORES) || state.is(Tags.Blocks.DIRT)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(Blocks.OBSIDIAN) || state.is(Tags.Blocks.SAND)) {
            return true;
        }
        ResourceLocation id = state.getBlock().getRegistryName();
        return id != null && id.getNamespace().equals("cavesandcliffs");
    }

    private double density(int x, int y, int z) {
        double density = 0.0D;
        for (Piece piece : this.pieces) {
            MutableBoundingBox box = piece.box;
            int dx = Math.max(0, Math.max(box.x0 - x, x - box.x1));
            int dy = Math.max(0, Math.max(piece.floorY - y, y - box.y1));
            int dz = Math.max(0, Math.max(box.z0 - z, z - box.z1));
            density += beard(dx, dy, dz, y - piece.floorY) * 0.8D;
        }
        for (JigsawJunction junction : this.junctions) {
            int dy = y - junction.getSourceGroundY();
            density += beard(x - junction.getSourceX(), dy, z - junction.getSourceZ(), dy) * 0.4D;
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
        double lengthSqr = dx * dx + height * height + dz * dz;
        return -height * MathHelper.fastInvSqrt(lengthSqr / 2.0D) / 2.0D * FALLOFF[(ix * SIZE + iy) * SIZE + iz];
    }

    /** A smooth noise from 0 to 1. */
    private static double noise(double x, double y, double z) {
        int ix = MathHelper.floor(x);
        int iy = MathHelper.floor(y);
        int iz = MathHelper.floor(z);
        double fx = MathHelper.smoothstep(x - ix);
        double fy = MathHelper.smoothstep(y - iy);
        double fz = MathHelper.smoothstep(z - iz);
        return MathHelper.lerp3(fx, fy, fz,
                hash(ix, iy, iz), hash(ix + 1, iy, iz), hash(ix, iy + 1, iz), hash(ix + 1, iy + 1, iz),
                hash(ix, iy, iz + 1), hash(ix + 1, iy, iz + 1), hash(ix, iy + 1, iz + 1), hash(ix + 1, iy + 1, iz + 1));
    }

    private static double hash(int x, int y, int z) {
        long h = x * 374761393L + y * 1103515245L + z * 668265263L;
        h = (h ^ h >>> 13) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFL) / 65535.0D;
    }
}
