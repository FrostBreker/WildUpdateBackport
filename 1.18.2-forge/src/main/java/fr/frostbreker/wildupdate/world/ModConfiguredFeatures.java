package fr.frostbreker.wildupdate.world;

import java.util.List;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.WeightedPlacedFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModFeatures;
import net.minecraft.core.Registry;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModConfiguredFeatures {
    public static final DeferredRegister<ConfiguredFeature<?, ?>> CONFIGURED_FEATURES =
            DeferredRegister.create(Registry.CONFIGURED_FEATURE_REGISTRY, WildUpdateMod.MOD_ID);

    public static final RegistryObject<ConfiguredFeature<?, ?>> SCULK_PATCH_DEEP_DARK =
            CONFIGURED_FEATURES.register("sculk_patch_deep_dark", () ->
                    new ConfiguredFeature<>(ModFeatures.SCULK_PATCH_DEEP_DARK.get(), FeatureConfiguration.NONE));

    public static final RegistryObject<ConfiguredFeature<?, ?>> SCULK_PATCH_ANCIENT_CITY =
            CONFIGURED_FEATURES.register("sculk_patch_ancient_city", () ->
                    new ConfiguredFeature<>(ModFeatures.SCULK_PATCH_ANCIENT_CITY.get(), FeatureConfiguration.NONE));

    public static final RegistryObject<ConfiguredFeature<?, ?>> SCULK_VEIN =
            CONFIGURED_FEATURES.register("sculk_vein", () ->
                    new ConfiguredFeature<>(ModFeatures.SCULK_VEIN.get(), FeatureConfiguration.NONE));

    public static final RegistryObject<ConfiguredFeature<?, ?>> MANGROVE =
            CONFIGURED_FEATURES.register("mangrove", () ->
                    new ConfiguredFeature<>(ModFeatures.MANGROVE_TREE.get(), FeatureConfiguration.NONE));

    public static final RegistryObject<ConfiguredFeature<?, ?>> TALL_MANGROVE =
            CONFIGURED_FEATURES.register("tall_mangrove", () ->
                    new ConfiguredFeature<>(ModFeatures.TALL_MANGROVE_TREE.get(), FeatureConfiguration.NONE));

    /** What grows in a mangrove swamp: 85 % tall mangroves. */
    public static final RegistryObject<ConfiguredFeature<?, ?>> MANGROVE_VEGETATION =
            CONFIGURED_FEATURES.register("mangrove_vegetation", () ->
                    new ConfiguredFeature<>(Feature.RANDOM_SELECTOR, new RandomFeatureConfiguration(
                            List.of(new WeightedPlacedFeature(PlacementUtils.inlinePlaced(TALL_MANGROVE.getHolder().orElseThrow()), 0.85F)),
                            PlacementUtils.inlinePlaced(MANGROVE.getHolder().orElseThrow()))));

    public static final RegistryObject<ConfiguredFeature<?, ?>> DISK_GRASS =
            CONFIGURED_FEATURES.register("disk_grass", () ->
                    new ConfiguredFeature<>(ModFeatures.DISK_GRASS.get(), FeatureConfiguration.NONE));

    private ModConfiguredFeatures() {
    }
}
