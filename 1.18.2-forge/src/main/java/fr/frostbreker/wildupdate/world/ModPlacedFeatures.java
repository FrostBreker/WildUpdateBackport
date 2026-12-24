package fr.frostbreker.wildupdate.world;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.BlockPos;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RandomOffsetPlacement;
import net.minecraft.world.level.levelgen.placement.SurfaceWaterDepthFilter;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

public final class ModPlacedFeatures {
    public static final DeferredRegister<PlacedFeature> PLACED_FEATURES =
            DeferredRegister.create(Registry.PLACED_FEATURE_REGISTRY, WildUpdateMod.MOD_ID);

    public static final RegistryObject<PlacedFeature> SCULK_VEIN_PLACED =
            PLACED_FEATURES.register("sculk_vein", () -> new PlacedFeature(
                    ModConfiguredFeatures.SCULK_VEIN.getHolder().orElseThrow(),
                    List.of(
                            CountPlacement.of(UniformInt.of(204, 250)),
                            InSquarePlacement.spread(),
                            PlacementUtils.RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                            BiomeFilter.biome()
                    )
            ));

    public static final RegistryObject<PlacedFeature> SCULK_PATCH_DEEP_DARK_PLACED =
            PLACED_FEATURES.register("sculk_patch_deep_dark", () -> new PlacedFeature(
                    ModConfiguredFeatures.SCULK_PATCH_DEEP_DARK.getHolder().orElseThrow(),
                    List.of(
                            CountPlacement.of(256),
                            InSquarePlacement.spread(),
                            PlacementUtils.RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                            BiomeFilter.biome()
                    )
            ));

    public static final RegistryObject<PlacedFeature> SCULK_PATCH_ANCIENT_CITY_PLACED =
            PLACED_FEATURES.register("sculk_patch_ancient_city", () -> new PlacedFeature(
                    ModConfiguredFeatures.SCULK_PATCH_ANCIENT_CITY.getHolder().orElseThrow(),
                    List.of()
            ));

    public static final RegistryObject<PlacedFeature> TREES_MANGROVE_PLACED =
            PLACED_FEATURES.register("trees_mangrove", () -> new PlacedFeature(
                    ModConfiguredFeatures.MANGROVE_VEGETATION.getHolder().orElseThrow(),
                    List.of(
                            CountPlacement.of(25),
                            InSquarePlacement.spread(),
                            SurfaceWaterDepthFilter.forMaxDepth(5),
                            HeightmapPlacement.onHeightmap(Heightmap.Types.OCEAN_FLOOR),
                            BiomeFilter.biome(),
                            PlacementUtils.filteredByBlockSurvival(ModBlocks.MANGROVE_PROPAGULE.get())
                    )
            ));

    public static final RegistryObject<PlacedFeature> DISK_GRASS_PLACED =
            PLACED_FEATURES.register("disk_grass", () -> new PlacedFeature(
                    ModConfiguredFeatures.DISK_GRASS.getHolder().orElseThrow(),
                    List.of(
                            CountPlacement.of(1),
                            InSquarePlacement.spread(),
                            HeightmapPlacement.onHeightmap(Heightmap.Types.OCEAN_FLOOR_WG),
                            RandomOffsetPlacement.vertical(ConstantInt.of(-1)),
                            BlockPredicateFilter.forPredicate(BlockPredicate.matchesBlock(ModBlocks.MUD.get(), BlockPos.ZERO)),
                            BiomeFilter.biome()
                    )
            ));

    private ModPlacedFeatures() {
    }
}
