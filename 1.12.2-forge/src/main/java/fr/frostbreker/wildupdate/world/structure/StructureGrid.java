package fr.frostbreker.wildupdate.world.structure;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

import java.util.Random;
import java.util.function.Predicate;

/** Spreads the starts of a structure over the world, one in each square of {@code spacing} chunks, like 1.16. */
public final class StructureGrid {
    private final int spacing;
    private final int separation;
    private final int salt;

    public StructureGrid(int spacing, int separation, int salt) {
        this.spacing = spacing;
        this.separation = separation;
        this.salt = salt;
    }

    /** The only chunk of its square where the structure can start. */
    public ChunkPos candidate(long seed, int chunkX, int chunkZ) {
        return this.inSquare(seed, Math.floorDiv(chunkX, this.spacing), Math.floorDiv(chunkZ, this.spacing));
    }

    private ChunkPos inSquare(long seed, int squareX, int squareZ) {
        Random random = new Random(squareX * 341873128712L + squareZ * 132897987541L + seed + this.salt);
        int range = this.spacing - this.separation;
        return new ChunkPos(squareX * this.spacing + random.nextInt(range), squareZ * this.spacing + random.nextInt(range));
    }

    public boolean isCandidate(long seed, int chunkX, int chunkZ) {
        ChunkPos pos = this.candidate(seed, chunkX, chunkZ);
        return pos.x == chunkX && pos.z == chunkZ;
    }

    /** The random numbers of the structure that starts in this chunk. */
    public static Random random(long seed, int chunkX, int chunkZ) {
        Random random = new Random(seed);
        long x = random.nextLong();
        long z = random.nextLong();
        random.setSeed(chunkX * x ^ chunkZ * z ^ seed);
        return random;
    }

    /** The nearest start that the filter accepts, looking up to 100 squares away. */
    public BlockPos nearest(World world, BlockPos from, Predicate<ChunkPos> filter) {
        int centerX = Math.floorDiv(from.getX() >> 4, this.spacing);
        int centerZ = Math.floorDiv(from.getZ() >> 4, this.spacing);
        for (int radius = 0; radius <= 100; radius++) {
            BlockPos best = null;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    ChunkPos chunk = this.inSquare(world.getSeed(), centerX + dx, centerZ + dz);
                    if (filter.test(chunk)) {
                        BlockPos pos = new BlockPos(chunk.getXStart(), from.getY(), chunk.getZStart());
                        if (best == null || pos.distanceSq(from) < best.distanceSq(from)) {
                            best = pos;
                        }
                    }
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }
}
