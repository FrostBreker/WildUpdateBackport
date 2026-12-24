package fr.frostbreker.wildupdate.world.structure;

import com.mojang.serialization.Codec;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SharedSeedRandom;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.util.registry.MutableRegistry;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.provider.BiomeProvider;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.feature.jigsaw.JigsawManager;
import net.minecraft.world.gen.feature.jigsaw.JigsawPattern;
import net.minecraft.world.gen.feature.structure.AbstractVillagePiece;
import net.minecraft.world.gen.feature.structure.Structure;
import net.minecraft.world.gen.feature.structure.StructureManager;
import net.minecraft.world.gen.feature.structure.StructureStart;
import net.minecraft.world.gen.feature.structure.VillageConfig;
import net.minecraft.world.gen.feature.template.TemplateManager;

import java.util.Random;

/**
 * The 1.19 Ancient City at the bottom of a 1.16.5 world: its pieces may lie up to 116 blocks away from the centre, and
 * the terrain is hollowed out around them.
 */
public class AncientCityStructure extends Structure<VillageConfig> {
    public static final int ANCIENT_CITY_Y = 10;
    public static final int MAX_DISTANCE_FROM_CENTER = 116;
    /** How far the terrain is reshaped around the pieces. */
    public static final int TERRAIN_MARGIN = 12;

    /** Set while the pieces of a city are being chosen, for JigsawManagerMixin. */
    private static final ThreadLocal<Boolean> ASSEMBLING = ThreadLocal.withInitial(() -> false);

    public AncientCityStructure(Codec<VillageConfig> codec) {
        super(codec);
    }

    public static boolean isAssembling() {
        return ASSEMBLING.get();
    }

    @Override
    public GenerationStage.Decoration step() {
        return GenerationStage.Decoration.UNDERGROUND_DECORATION;
    }

    @Override
    protected boolean isFeatureChunk(ChunkGenerator generator, BiomeProvider biomeSource, long seed,
                                     SharedSeedRandom random, int chunkX, int chunkZ, Biome biome,
                                     ChunkPos chunkPos, VillageConfig config) {
        return BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ANCIENT_CITY)
                && biome.getBiomeCategory() != Biome.Category.OCEAN
                && DeepDarkZone.isDeepDarkColumn(seed, (chunkX << 4) + 8, (chunkZ << 4) + 8);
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
            ResourceLocation poolId = config.startPool().get().getName();
            MutableRegistry<JigsawPattern> pools = registries.registryOrThrow(Registry.TEMPLATE_POOL_REGISTRY);
            JigsawPattern pool = pools.get(poolId);
            VillageConfig live = pool == null ? config : new VillageConfig(() -> pool, config.maxDepth());
            ASSEMBLING.set(true);
            try {
                JigsawManager.addPieces(registries, live, AbstractVillagePiece::new, generator, templateManager, startPos,
                        this.pieces, this.random, false, false);
            } finally {
                ASSEMBLING.set(false);
            }
            this.calculateBoundingBox();
        }

        /** With the terrain around, so that the chunks next to the pieces are reshaped too. */
        @Override
        protected void calculateBoundingBox() {
            super.calculateBoundingBox();
            if (!this.pieces.isEmpty()) {
                this.boundingBox.x0 -= TERRAIN_MARGIN;
                this.boundingBox.z0 -= TERRAIN_MARGIN;
                this.boundingBox.x1 += TERRAIN_MARGIN;
                this.boundingBox.z1 += TERRAIN_MARGIN;
                this.boundingBox.y1 += TERRAIN_MARGIN;
            }
        }

        @Override
        public void placeInChunk(ISeedReader level, StructureManager structureManager, ChunkGenerator generator,
                                 Random random, MutableBoundingBox chunkBox, ChunkPos chunkPos) {
            synchronized (this.pieces) {
                AncientCityTerrain terrain = AncientCityTerrain.of(this.pieces, chunkPos);
                if (terrain != null) {
                    terrain.shape(level, chunkPos);
                }
            }
            super.placeInChunk(level, structureManager, generator, random, chunkBox, chunkPos);
        }
    }
}
