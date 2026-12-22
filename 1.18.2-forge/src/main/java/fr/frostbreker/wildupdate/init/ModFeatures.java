package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.world.feature.MangroveTreeFeature;
import fr.frostbreker.wildupdate.world.feature.MudDiskFeature;
import fr.frostbreker.wildupdate.world.feature.SculkPatchFeature;
import fr.frostbreker.wildupdate.world.feature.SculkVeinFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, WildUpdateMod.MOD_ID);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SCULK_PATCH_DEEP_DARK =
            FEATURES.register("sculk_patch_deep_dark", () -> new SculkPatchFeature(NoneFeatureConfiguration.CODEC, 0, 0));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SCULK_PATCH_ANCIENT_CITY =
            FEATURES.register("sculk_patch_ancient_city", () -> new SculkPatchFeature(NoneFeatureConfiguration.CODEC, 1, 3));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SCULK_VEIN =
            FEATURES.register("sculk_vein", () -> new SculkVeinFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> MANGROVE_TREE =
            FEATURES.register("mangrove_tree", () -> new MangroveTreeFeature(NoneFeatureConfiguration.CODEC, false));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> TALL_MANGROVE_TREE =
            FEATURES.register("tall_mangrove_tree", () -> new MangroveTreeFeature(NoneFeatureConfiguration.CODEC, true));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> DISK_GRASS =
            FEATURES.register("disk_grass", () -> new MudDiskFeature(NoneFeatureConfiguration.CODEC));

    private ModFeatures() {
    }
}
