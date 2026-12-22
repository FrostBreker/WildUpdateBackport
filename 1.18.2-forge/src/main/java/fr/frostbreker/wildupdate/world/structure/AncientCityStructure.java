package fr.frostbreker.wildupdate.world.structure;

import com.mojang.serialization.Codec;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.SculkShriekerBlock;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureFeatureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.StructureFeature;
import net.minecraft.world.level.levelgen.feature.configurations.JigsawConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PieceGeneratorSupplier;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;

import java.util.Optional;
import java.util.Random;

public class AncientCityStructure extends StructureFeature<JigsawConfiguration> {
    public static final int START_Y = -51;

    public AncientCityStructure(Codec<JigsawConfiguration> codec) {
        super(codec, AncientCityStructure::createPiecesGenerator, AncientCityStructure::carveCavernAndSculk);
    }

    @Override
    public GenerationStep.Decoration step() {
        return GenerationStep.Decoration.UNDERGROUND_STRUCTURES;
    }

    private static Optional<net.minecraft.world.level.levelgen.structure.pieces.PieceGenerator<JigsawConfiguration>> createPiecesGenerator(
            PieceGeneratorSupplier.Context<JigsawConfiguration> context) {
        if (!BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ANCIENT_CITY)) {
            return Optional.empty();
        }
        BlockPos startPos = new BlockPos(
                context.chunkPos().getMinBlockX(),
                START_Y,
                context.chunkPos().getMinBlockZ()
        );
        return JigsawPlacement.addPieces(
                context,
                PoolElementStructurePiece::new,
                startPos,
                false,
                false
        );
    }

    /**
     * Carves a tall, natural vaulted Deep Dark cavern dome directly above the Ancient City's
     * actual floor (cityBox.minY()), never underneath it, and coats exposed natural rock
     * in organic multi-octave Sculk patches.
     */
    private static void carveCavernAndSculk(
            WorldGenLevel level,
            StructureFeatureManager structureManager,
            ChunkGenerator generator,
            Random random,
            BoundingBox chunkBox,
            ChunkPos chunkPos,
            PiecesContainer pieces) {
        BoundingBox cityBox = pieces.calculateBoundingBox();
        int floorY = Math.max(level.getMinBuildHeight() + 4, cityBox.minY());
        double centerX = (cityBox.minX() + cityBox.maxX()) * 0.5D;
        double centerZ = (cityBox.minZ() + cityBox.maxZ()) * 0.5D;
        double radiusX = Math.max(36.0D, (cityBox.maxX() - cityBox.minX()) * 0.54D);
        double radiusZ = Math.max(36.0D, (cityBox.maxZ() - cityBox.minZ()) * 0.54D);

        int minX = Math.max(chunkBox.minX(), cityBox.minX() - 6);
        int maxX = Math.min(chunkBox.maxX(), cityBox.maxX() + 6);
        int minZ = Math.max(chunkBox.minZ(), cityBox.minZ() - 6);
        int maxZ = Math.min(chunkBox.maxZ(), cityBox.maxZ() + 6);

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockState sculkState = ModBlocks.SCULK.get().defaultBlockState();
        BlockState airState = Blocks.CAVE_AIR.defaultBlockState();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                double nx = (x - centerX) / radiusX;
                double nz = (z - centerZ) / radiusZ;
                double distSq = nx * nx + nz * nz;
                if (distSq > 1.08D) {
                    continue;
                }

                // Organic vaulted dome above the city's actual floor (~36-42 blocks tall at center)
                double domeFactor = Math.max(0.0D, 1.0D - distSq * 0.85D);
                double ceilingNoise = fbm2d(x * 0.045D, z * 0.045D) * 10.0D - 5.0D;
                int ceilingY = Math.min(-4, floorY + 12 + (int) (domeFactor * 30.0D + ceilingNoise));

                // Carve natural cave rock strictly ABOVE floorY so the city never floats
                for (int y = floorY + 1; y <= ceilingY; y++) {
                    cursor.set(x, y, z);
                    BlockState existing = level.getBlockState(cursor);
                    if (isNaturalCaveRock(existing)) {
                        level.setBlock(cursor, airState, 2);
                    }
                }

                // Coat exposed natural deepslate/stone floor in a continuous organic Sculk carpet
                for (int y = floorY - 3; y <= floorY + 4; y++) {
                    cursor.set(x, y, z);
                    BlockState floor = level.getBlockState(cursor);
                    BlockState above = level.getBlockState(cursor.above());
                    if (above.isAir() && floor.is(ModTags.Blocks.SCULK_REPLACEABLE_WORLD_GEN)) {
                        double organic = fbm2d(x * 0.08D + 13.7D, z * 0.08D - 9.3D);
                        if (organic > 0.22D) {
                            level.setBlock(cursor, sculkState, 2);
                            if (level.getBlockState(cursor.below()).is(ModTags.Blocks.SCULK_REPLACEABLE_WORLD_GEN)) {
                                level.setBlock(cursor.below(), sculkState, 2);
                            }
                        }
                        break;
                    }
                }
            }
        }
    }

    /** Smooth 3-octave value noise in [0, 1] with zero periodic grid artifacts. */
    private static double fbm2d(double x, double z) {
        double v = 0.0D;
        double amp = 0.55D;
        double freq = 1.0D;
        for (int i = 0; i < 3; i++) {
            v += valueNoise2d(x * freq, z * freq) * amp;
            freq *= 2.07D;
            amp *= 0.45D;
        }
        return v;
    }

    private static double valueNoise2d(double x, double z) {
        int xi = (int) Math.floor(x);
        int zi = (int) Math.floor(z);
        double xf = x - xi;
        double zf = z - zi;
        double u = xf * xf * (3.0D - 2.0D * xf);
        double v = zf * zf * (3.0D - 2.0D * zf);
        double n00 = hash2d(xi, zi);
        double n10 = hash2d(xi + 1, zi);
        double n01 = hash2d(xi, zi + 1);
        double n11 = hash2d(xi + 1, zi + 1);
        double nx0 = n00 + u * (n10 - n00);
        double nx1 = n01 + u * (n11 - n01);
        return nx0 + v * (nx1 - nx0);
    }

    private static double hash2d(int x, int z) {
        long h = x * 374761393L + z * 668265263L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= (h >>> 16);
        return (h & 0xFFFFL) / 65535.0D;
    }

    private static boolean isNaturalCaveRock(BlockState state) {
        return state.is(Blocks.STONE)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.GRANITE)
                || state.is(Blocks.DIORITE)
                || state.is(Blocks.ANDESITE)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.CALCITE)
                || state.is(Blocks.COAL_ORE)
                || state.is(Blocks.DEEPSLATE_COAL_ORE)
                || state.is(Blocks.IRON_ORE)
                || state.is(Blocks.DEEPSLATE_IRON_ORE)
                || state.is(Blocks.COPPER_ORE)
                || state.is(Blocks.DEEPSLATE_COPPER_ORE)
                || state.is(Blocks.GOLD_ORE)
                || state.is(Blocks.DEEPSLATE_GOLD_ORE)
                || state.is(Blocks.REDSTONE_ORE)
                || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)
                || state.is(Blocks.LAPIS_ORE)
                || state.is(Blocks.DEEPSLATE_LAPIS_ORE)
                || state.is(Blocks.DIAMOND_ORE)
                || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)
                || state.is(Blocks.LAVA)
                || state.is(Blocks.WATER);
    }
}
