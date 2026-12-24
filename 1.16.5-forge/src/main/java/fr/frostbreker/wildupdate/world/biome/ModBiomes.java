package fr.frostbreker.wildupdate.world.biome;

import net.minecraft.world.gen.feature.Features;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.surfacebuilders.ConfiguredSurfaceBuilders;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModEntities;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeAmbience;
import net.minecraft.world.biome.BiomeGenerationSettings;
import net.minecraft.world.biome.DefaultBiomeFeatures;
import net.minecraft.world.biome.MobSpawnInfo;
import net.minecraft.world.biome.MoodSoundAmbience;
import net.minecraft.world.gen.surfacebuilders.ConfiguredSurfaceBuilder;
import net.minecraft.world.gen.surfacebuilders.SurfaceBuilder;
import net.minecraft.world.gen.surfacebuilders.SurfaceBuilderConfig;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModBiomes {
    public static final DeferredRegister<Biome> BIOMES =
            DeferredRegister.create(ForgeRegistries.BIOMES, WildUpdateMod.MOD_ID);

    public static final RegistryKey<Biome> MANGROVE_SWAMP_KEY =
            RegistryKey.create(Registry.BIOME_REGISTRY, WildUpdateMod.id("mangrove_swamp"));

    public static final RegistryObject<Biome> MANGROVE_SWAMP = BIOMES.register("mangrove_swamp", ModBiomes::createMangroveSwamp);

    /** Only exists underground: DeepDarkZone writes it in the chunks and DeepDarkSculkFeature decorates it. No mob spawns. */
    public static final RegistryObject<Biome> DEEP_DARK = BIOMES.register("deep_dark", ModBiomes::createDeepDark);

    private static Biome createDeepDark() {
        return new Biome.Builder()
                .precipitation(Biome.RainType.RAIN)
                .biomeCategory(Biome.Category.NONE)
                .depth(DeepDarkZone.CAVE_DEPTH)
                .scale(0.0F)
                .temperature(0.8F)
                .downfall(0.4F)
                .specialEffects(new BiomeAmbience.Builder()
                        .waterColor(4159204)
                        .waterFogColor(329011)
                        .fogColor(12638463)
                        .skyColor(7907327)
                        .ambientMoodSound(MoodSoundAmbience.LEGACY_CAVE_SETTINGS)
                        .build())
                .mobSpawnSettings(new MobSpawnInfo.Builder().build())
                .generationSettings(new BiomeGenerationSettings.Builder().surfaceBuilder(ConfiguredSurfaceBuilders.GRASS).build())
                .build();
    }

    private static Biome createMangroveSwamp() {
        MobSpawnInfo.Builder spawns = new MobSpawnInfo.Builder();
        DefaultBiomeFeatures.commonSpawns(spawns);
        spawns.addSpawn(EntityClassification.MONSTER, new MobSpawnInfo.Spawners(EntityType.SLIME, 1, 1, 1));
        spawns.addSpawn(EntityClassification.CREATURE, new MobSpawnInfo.Spawners(ModEntities.FROG.get(), 10, 2, 5));
        spawns.addSpawn(EntityClassification.WATER_AMBIENT, new MobSpawnInfo.Spawners(EntityType.TROPICAL_FISH, 25, 8, 8));

        ConfiguredSurfaceBuilder<SurfaceBuilderConfig> mudSurface = SurfaceBuilder.DEFAULT.configured(
                new SurfaceBuilderConfig(
                        ModBlocks.MUD.get().defaultBlockState(),
                        ModBlocks.MUD.get().defaultBlockState(),
                        ModBlocks.MUD.get().defaultBlockState()
                )
        );

        BiomeGenerationSettings.Builder gen = new BiomeGenerationSettings.Builder()
                .surfaceBuilder(mudSurface);
        DefaultBiomeFeatures.addDefaultOverworldLandStructures(gen);
        DefaultBiomeFeatures.addFossilDecoration(gen);
        DefaultBiomeFeatures.addDefaultCarvers(gen);
        DefaultBiomeFeatures.addDefaultLakes(gen);
        DefaultBiomeFeatures.addDefaultMonsterRoom(gen);
        DefaultBiomeFeatures.addDefaultUndergroundVariety(gen);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addSwampClayDisk(gen);
        DefaultBiomeFeatures.addDefaultSprings(gen);
        gen.addFeature(GenerationStage.Decoration.VEGETAL_DECORATION, Features.PATCH_GRASS_NORMAL);
        gen.addFeature(GenerationStage.Decoration.VEGETAL_DECORATION, Features.PATCH_DEAD_BUSH);
        gen.addFeature(GenerationStage.Decoration.VEGETAL_DECORATION, Features.PATCH_WATERLILLY);
        gen.addFeature(GenerationStage.Decoration.VEGETAL_DECORATION, Features.SEAGRASS_SWAMP);
        DefaultBiomeFeatures.addSurfaceFreezing(gen);

        return new Biome.Builder()
                .precipitation(Biome.RainType.RAIN)
                .biomeCategory(Biome.Category.SWAMP)
                .depth(-0.2F)
                .scale(0.1F)
                .temperature(0.8F)
                .downfall(0.9F)
                .specialEffects(new BiomeAmbience.Builder()
                        .waterColor(3832426)
                        .waterFogColor(5077600)
                        .fogColor(12638463)
                        .skyColor(7907327)
                        .foliageColorOverride(9285927)
                        .grassColorModifier(BiomeAmbience.GrassColorModifier.SWAMP)
                        .ambientMoodSound(MoodSoundAmbience.LEGACY_CAVE_SETTINGS)
                        .build())
                .mobSpawnSettings(spawns.build())
                .generationSettings(gen.build())
                .build();
    }

    public static void setupBiomes() {
        BiomeDictionary.addTypes(RegistryKey.create(Registry.BIOME_REGISTRY, DeepDarkZone.DEEP_DARK), BiomeDictionary.Type.OVERWORLD);
        BiomeDictionary.addTypes(MANGROVE_SWAMP_KEY,
                BiomeDictionary.Type.SWAMP,
                BiomeDictionary.Type.WET,
                BiomeDictionary.Type.WATER,
                BiomeDictionary.Type.OVERWORLD);
        BiomeManager.addBiome(BiomeManager.BiomeType.WARM, new BiomeManager.BiomeEntry(MANGROVE_SWAMP_KEY, 6));
    }

    private ModBiomes() {
    }
}
