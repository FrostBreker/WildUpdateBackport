package fr.frostbreker.wildupdate.world.structure;

import com.mojang.serialization.Codec;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.SharedSeedRandom;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.provider.BiomeProvider;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.feature.jigsaw.JigsawManager;
import net.minecraft.world.gen.feature.structure.AbstractVillagePiece;
import net.minecraft.world.gen.feature.structure.Structure;
import net.minecraft.world.gen.feature.structure.StructureManager;
import net.minecraft.world.gen.feature.structure.StructureStart;
import net.minecraft.world.gen.feature.structure.VillageConfig;
import net.minecraft.world.gen.feature.template.TemplateManager;

import java.util.Random;

public class AncientCityStructure extends Structure<VillageConfig> {
    public static final int ANCIENT_CITY_Y = 10;

    public AncientCityStructure(Codec<VillageConfig> codec) {
        super(codec);
    }

    @Override
    public GenerationStage.Decoration step() {
        return GenerationStage.Decoration.UNDERGROUND_STRUCTURES;
    }

    @Override
    protected boolean isFeatureChunk(ChunkGenerator generator, BiomeProvider biomeSource, long seed,
                                     SharedSeedRandom random, int chunkX, int chunkZ, Biome biome,
                                     ChunkPos chunkPos, VillageConfig config) {
        if (!BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ANCIENT_CITY)) {
            return false;
        }
        return DeepDarkZone.isDeepDarkColumn(seed, (chunkX << 4) + 8, (chunkZ << 4) + 8);
    }

    @Override
    public IStartFactory<VillageConfig> getStartFactory() {
        return Start::new;
    }

    public static class Start extends StructureStart<VillageConfig> {
        public Start(Structure<VillageConfig> structure, int chunkX, int chunkZ, MutableBoundingBox bounds, int references, long seed) {
            super(structure, chunkX, chunkZ, bounds, references, seed);
        }

        @Override
        public void generatePieces(DynamicRegistries registries, ChunkGenerator generator, TemplateManager templateManager,
                                   int chunkX, int chunkZ, Biome biome, VillageConfig config) {
            BlockPos startPos = new BlockPos((chunkX << 4) + 7, ANCIENT_CITY_Y, (chunkZ << 4) + 7);
            // A structure added through BiomeLoadingEvent keeps its built-in config, whose start pool is only a
            // placeholder; the real pool is the data file in this world's registry, so it is looked up there.
            net.minecraft.util.ResourceLocation poolId = config.startPool().get().getName();
            net.minecraft.util.registry.MutableRegistry<net.minecraft.world.gen.feature.jigsaw.JigsawPattern> pools =
                    registries.registryOrThrow(net.minecraft.util.registry.Registry.TEMPLATE_POOL_REGISTRY);
            net.minecraft.world.gen.feature.jigsaw.JigsawPattern pool = pools.get(poolId);
            VillageConfig live = pool == null ? config : new VillageConfig(() -> pool, config.maxDepth());
            JigsawManager.addPieces(
                    registries,
                    live,
                    AbstractVillagePiece::new,
                    generator,
                    templateManager,
                    startPos,
                    this.pieces,
                    this.random,
                    false,
                    false
            );
            this.calculateBoundingBox();
        }

        @Override
        public void placeInChunk(ISeedReader level, StructureManager structureManager, ChunkGenerator generator,
                                 Random random, MutableBoundingBox chunkBox, ChunkPos chunkPos) {
            super.placeInChunk(level, structureManager, generator, random, chunkBox, chunkPos);
            MutableBoundingBox cityBox = this.boundingBox;
            int floorY = Math.max(4, cityBox.y0);
            double centerX = (cityBox.x0 + cityBox.x1) * 0.5D;
            double centerZ = (cityBox.z0 + cityBox.z1) * 0.5D;
            double radiusX = Math.max(36.0D, (cityBox.x1 - cityBox.x0) * 0.54D);
            double radiusZ = Math.max(36.0D, (cityBox.z1 - cityBox.z0) * 0.54D);

            int minX = Math.max(chunkBox.x0, cityBox.x0 - 6);
            int maxX = Math.min(chunkBox.x1, cityBox.x1 + 6);
            int minZ = Math.max(chunkBox.z0, cityBox.z0 - 6);
            int maxZ = Math.min(chunkBox.z1, cityBox.z1 + 6);

            BlockPos.Mutable cursor = new BlockPos.Mutable();
            BlockState sculkState = ModBlocks.SCULK.get().defaultBlockState();
            BlockState airState = Blocks.CAVE_AIR.defaultBlockState();

            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    double nx = (x - centerX) / radiusX;
                    double nz = (z - centerZ) / radiusZ;
                    double distSq = nx * nx + nz * nz;
                    if (distSq > 1.08D) continue;

                    double domeFactor = Math.max(0.0D, 1.0D - distSq * 0.85D);
                    double ceilingNoise = fbm2d(x * 0.045D, z * 0.045D) * 10.0D - 5.0D;
                    int ceilingY = Math.min(54, floorY + 12 + (int) (domeFactor * 28.0D + ceilingNoise));

                    for (int y = floorY + 1; y <= ceilingY; y++) {
                        cursor.set(x, y, z);
                        BlockState existing = level.getBlockState(cursor);
                        if (isNaturalCaveRock(existing)) {
                            level.setBlock(cursor, airState, 2);
                        }
                    }

                    for (int y = floorY - 2; y <= floorY + 3; y++) {
                        cursor.set(x, y, z);
                        BlockState floor = level.getBlockState(cursor);
                        BlockState above = level.getBlockState(cursor.above());
                        if (above.isAir() && isNaturalCaveRock(floor)) {
                            double organic = fbm2d(x * 0.08D + 13.7D, z * 0.08D - 9.3D);
                            if (organic > 0.22D) {
                                level.setBlock(cursor, sculkState, 2);
                                if (isNaturalCaveRock(level.getBlockState(cursor.below()))) {
                                    level.setBlock(cursor.below(), sculkState, 2);
                                }
                            }
                            break;
                        }
                    }
                }
            }
        }
    }

    private static boolean isNaturalCaveRock(BlockState state) {
        return state.is(Blocks.STONE)
                || state.is(Blocks.GRANITE)
                || state.is(Blocks.DIORITE)
                || state.is(Blocks.ANDESITE)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COAL_ORE)
                || state.is(Blocks.IRON_ORE)
                || state.is(Blocks.GOLD_ORE)
                || state.is(Blocks.REDSTONE_ORE)
                || state.is(Blocks.LAPIS_ORE)
                || state.is(Blocks.DIAMOND_ORE)
                || state.is(Blocks.LAVA)
                || state.is(Blocks.WATER);
    }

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
}
