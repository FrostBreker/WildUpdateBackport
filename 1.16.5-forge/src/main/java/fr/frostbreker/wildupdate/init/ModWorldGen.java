package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.world.feature.MangroveVegetationFeature;
import fr.frostbreker.wildupdate.world.feature.SculkVeinFeature;
import fr.frostbreker.wildupdate.world.feature.SculkPatchFeature;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.world.biome.ModBiomes;
import fr.frostbreker.wildupdate.world.feature.DeepDarkSculkFeature;
import fr.frostbreker.wildupdate.world.feature.MangroveTreeFeature;
import fr.frostbreker.wildupdate.world.feature.MudDiskFeature;
import fr.frostbreker.wildupdate.world.structure.AncientCityStructure;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.WorldGenRegistries;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.Features;
import net.minecraft.world.gen.feature.IFeatureConfig;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraft.world.gen.feature.StructureFeature;
import net.minecraft.world.gen.feature.structure.Structure;
import net.minecraft.world.gen.feature.structure.VillageConfig;
import net.minecraft.world.gen.placement.AtSurfaceWithExtraConfig;
import net.minecraft.world.gen.placement.Placement;
import net.minecraft.world.gen.settings.DimensionStructuresSettings;
import net.minecraft.world.gen.settings.StructureSeparationSettings;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

public final class ModWorldGen {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, WildUpdateMod.MOD_ID);
    public static final DeferredRegister<Structure<?>> STRUCTURES =
            DeferredRegister.create(ForgeRegistries.STRUCTURE_FEATURES, WildUpdateMod.MOD_ID);

    public static final RegistryObject<Feature<NoFeatureConfig>> MANGROVE_TREE =
            FEATURES.register("mangrove_tree", () -> new MangroveTreeFeature(NoFeatureConfig.CODEC, false));
    public static final RegistryObject<Feature<NoFeatureConfig>> TALL_MANGROVE_TREE =
            FEATURES.register("tall_mangrove_tree", () -> new MangroveTreeFeature(NoFeatureConfig.CODEC, true));
    public static final RegistryObject<Feature<NoFeatureConfig>> MANGROVE_VEGETATION =
            FEATURES.register("mangrove_vegetation", () -> new MangroveVegetationFeature(NoFeatureConfig.CODEC));
    public static final RegistryObject<Feature<NoFeatureConfig>> MUD_DISK =
            FEATURES.register("mud_disk", () -> new MudDiskFeature(NoFeatureConfig.CODEC));
    public static final RegistryObject<Feature<NoFeatureConfig>> SCULK_PATCH_DEEP_DARK =
            FEATURES.register("sculk_patch_deep_dark", () -> new SculkPatchFeature(NoFeatureConfig.CODEC, 0, 0));
    public static final RegistryObject<Feature<NoFeatureConfig>> SCULK_PATCH_ANCIENT_CITY =
            FEATURES.register("sculk_patch_ancient_city", () -> new SculkPatchFeature(NoFeatureConfig.CODEC, 1, 3));
    public static final RegistryObject<Feature<NoFeatureConfig>> SCULK_VEIN =
            FEATURES.register("sculk_vein", () -> new SculkVeinFeature(NoFeatureConfig.CODEC));
    public static final RegistryObject<Feature<NoFeatureConfig>> DEEP_DARK_SCULK =
            FEATURES.register("deep_dark_sculk", () -> new DeepDarkSculkFeature(NoFeatureConfig.CODEC));

    public static final RegistryObject<Structure<VillageConfig>> ANCIENT_CITY =
            STRUCTURES.register("ancient_city", () -> new AncientCityStructure(VillageConfig.CODEC));

    public static final StructureSeparationSettings ANCIENT_CITY_GRID = new StructureSeparationSettings(24, 8, 20083232);

    public static ConfiguredFeature<?, ?> CONFIGURED_MANGROVE_TREE;
    public static ConfiguredFeature<?, ?> CONFIGURED_MUD_DISK;
    public static ConfiguredFeature<?, ?> CONFIGURED_DEEP_DARK_SCULK;
    public static StructureFeature<?, ?> CONFIGURED_ANCIENT_CITY;

    public static void setupWorldGen() {
        // 25 tries for each chunk, on the ocean floor under at most 5 blocks of water, 85 % tall
        CONFIGURED_MANGROVE_TREE = Registry.register(
                WorldGenRegistries.CONFIGURED_FEATURE,
                WildUpdateMod.id("mangrove_vegetation"),
                MANGROVE_VEGETATION.get().configured(IFeatureConfig.NONE)
                        .decorated(Features.Placements.TOP_SOLID_HEIGHTMAP_SQUARE)
                        .count(25)
        );
        Registry.register(WorldGenRegistries.CONFIGURED_FEATURE, WildUpdateMod.id("mangrove_tree"), MANGROVE_TREE.get().configured(IFeatureConfig.NONE));
        Registry.register(WorldGenRegistries.CONFIGURED_FEATURE, WildUpdateMod.id("tall_mangrove_tree"), TALL_MANGROVE_TREE.get().configured(IFeatureConfig.NONE));
        Registry.register(WorldGenRegistries.CONFIGURED_FEATURE, WildUpdateMod.id("sculk_vein"), SCULK_VEIN.get().configured(IFeatureConfig.NONE));
        Registry.register(WorldGenRegistries.CONFIGURED_FEATURE, WildUpdateMod.id("sculk_patch_deep_dark"), SCULK_PATCH_DEEP_DARK.get().configured(IFeatureConfig.NONE));
        // The sculk pool of the Ancient City refers to this one by its name
        Registry.register(WorldGenRegistries.CONFIGURED_FEATURE, WildUpdateMod.id("sculk_patch_ancient_city"), SCULK_PATCH_ANCIENT_CITY.get().configured(IFeatureConfig.NONE));
        CONFIGURED_MUD_DISK = Registry.register(
                WorldGenRegistries.CONFIGURED_FEATURE,
                WildUpdateMod.id("mud_disk"),
                MUD_DISK.get().configured(IFeatureConfig.NONE)
                        .decorated(Features.Placements.TOP_SOLID_HEIGHTMAP_SQUARE)
                        .count(3)
        );
        CONFIGURED_DEEP_DARK_SCULK = Registry.register(
                WorldGenRegistries.CONFIGURED_FEATURE,
                WildUpdateMod.id("deep_dark_sculk"),
                DEEP_DARK_SCULK.get().configured(IFeatureConfig.NONE)
        );

        Structure<VillageConfig> ac = ANCIENT_CITY.get();
        Structure.STRUCTURES_REGISTRY.put(WildUpdateMod.id("ancient_city").toString(), ac);
        WorldGenRegistries.NOISE_GENERATOR_SETTINGS.entrySet().forEach(entry ->
                entry.getValue().structureSettings().structureConfig().put(ac, ANCIENT_CITY_GRID));

        // The real pools are data files. Like vanilla's village pools, the start pool also needs a built-in placeholder:
        // without it the supplier returns null and DynamicRegistries.builtin() (called by the Create New World screen)
        // crashes while encoding this structure. The data file of the same id replaces the placeholder in each world.
        net.minecraft.world.gen.feature.jigsaw.JigsawPattern centerPool = net.minecraft.world.gen.feature.jigsaw.JigsawPatternRegistry.register(
                new net.minecraft.world.gen.feature.jigsaw.JigsawPattern(WildUpdateMod.id("ancient_city/city_center"),
                        new ResourceLocation("empty"), com.google.common.collect.ImmutableList.of(),
                        net.minecraft.world.gen.feature.jigsaw.JigsawPattern.PlacementBehaviour.RIGID));
        CONFIGURED_ANCIENT_CITY = Registry.register(
                WorldGenRegistries.CONFIGURED_STRUCTURE_FEATURE,
                WildUpdateMod.id("ancient_city"),
                ac.configured(new VillageConfig(() -> centerPool, 7))
        );
    }

    @SubscribeEvent
    public void onBiomeLoading(BiomeLoadingEvent event) {
        ResourceLocation name = event.getName();
        if (ModBiomes.MANGROVE_SWAMP_KEY.location().equals(name)) {
            if (CONFIGURED_MANGROVE_TREE != null) {
                event.getGeneration().addFeature(GenerationStage.Decoration.VEGETAL_DECORATION, CONFIGURED_MANGROVE_TREE);
                event.getGeneration().addFeature(GenerationStage.Decoration.UNDERGROUND_ORES, CONFIGURED_MUD_DISK);
            }
        }
        Biome.Category cat = event.getCategory();
        if (cat != Biome.Category.NETHER && cat != Biome.Category.THEEND && cat != Biome.Category.NONE) {
            if (CONFIGURED_DEEP_DARK_SCULK != null && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_DEEP_DARK)) {
                event.getGeneration().addFeature(GenerationStage.Decoration.UNDERGROUND_DECORATION, CONFIGURED_DEEP_DARK_SCULK);
            }
            if (CONFIGURED_ANCIENT_CITY != null && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ANCIENT_CITY)) {
                event.getGeneration().addStructureStart(CONFIGURED_ANCIENT_CITY);
            }
        }
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (event.getWorld() instanceof ServerWorld) {
            ServerWorld serverWorld = (ServerWorld) event.getWorld();
            if (serverWorld.dimension() == World.OVERWORLD) {
                Map<Structure<?>, StructureSeparationSettings> map = new HashMap<>(
                        serverWorld.getChunkSource().generator.getSettings().structureConfig());
                map.putIfAbsent(ANCIENT_CITY.get(), ANCIENT_CITY_GRID);
                serverWorld.getChunkSource().generator.getSettings().structureConfig().putAll(map);
            }
        }
    }

    public ModWorldGen() {
    }
}
