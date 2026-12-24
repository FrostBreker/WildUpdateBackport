package fr.frostbreker.wildupdate.world.structure;

import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureFeatureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * What an Ancient City adds to the density of the terrain in one chunk: less above the floor of its pieces and more
 * below it, fading over 12 blocks. The whole box of a piece counts as its inside, whatever its height.
 */
public final class AncientCityTerrain {
    private static final int RADIUS = AncientCityStructure.TERRAIN_MARGIN;
    private static final int SIZE = RADIUS * 2;
    private static final float[] FALLOFF = new float[SIZE * SIZE * SIZE];

    static {
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    double height = y - RADIUS + 0.5D;
                    double distanceSqr = Mth.square(x - RADIUS) + height * height + Mth.square(z - RADIUS);
                    FALLOFF[(x * SIZE + y) * SIZE + z] = (float) Math.exp(-distanceSqr / 16.0D);
                }
            }
        }
    }

    private record Piece(BoundingBox box, int floorY) {
    }

    private final Piece[] pieces;
    private final JigsawJunction[] junctions;

    private AncientCityTerrain(List<Piece> pieces, List<JigsawJunction> junctions) {
        this.pieces = pieces.toArray(new Piece[0]);
        this.junctions = junctions.toArray(new JigsawJunction[0]);
    }

    /** The cities around this chunk, or null when there is none. */
    @Nullable
    public static AncientCityTerrain of(StructureFeatureManager structures, ChunkAccess chunk) {
        List<StructureStart> starts = structures.startsForFeature(SectionPos.bottomOf(chunk),
                structure -> structure.feature instanceof AncientCityStructure);
        if (starts.isEmpty()) {
            return null;
        }
        ChunkPos chunkPos = chunk.getPos();
        List<Piece> pieces = new ArrayList<>();
        List<JigsawJunction> junctions = new ArrayList<>();
        for (StructureStart start : starts) {
            for (StructurePiece piece : start.getPieces()) {
                if (!piece.isCloseToChunk(chunkPos, RADIUS) || !(piece instanceof PoolElementStructurePiece poolPiece)) {
                    continue;
                }
                if (poolPiece.getElement().getProjection() == StructureTemplatePool.Projection.RIGID) {
                    BoundingBox box = poolPiece.getBoundingBox();
                    pieces.add(new Piece(box, box.minY() + poolPiece.getGroundLevelDelta()));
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
        }
        return pieces.isEmpty() && junctions.isEmpty() ? null : new AncientCityTerrain(pieces, junctions);
    }

    public double density(int x, int y, int z) {
        double density = 0.0D;
        for (Piece piece : this.pieces) {
            BoundingBox box = piece.box;
            int dx = Math.max(0, Math.max(box.minX() - x, x - box.maxX()));
            int dy = Math.max(0, Math.max(piece.floorY - y, y - box.maxY()));
            int dz = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()));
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
        return -height * Mth.fastInvSqrt(lengthSqr / 2.0D) / 2.0D * FALLOFF[(ix * SIZE + iy) * SIZE + iz];
    }
}
