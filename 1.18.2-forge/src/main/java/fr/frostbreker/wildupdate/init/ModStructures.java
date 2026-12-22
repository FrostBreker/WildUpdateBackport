package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.world.structure.AncientCityStructure;
import net.minecraft.world.level.levelgen.feature.StructureFeature;
import net.minecraft.world.level.levelgen.feature.configurations.JigsawConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModStructures {
    public static final DeferredRegister<StructureFeature<?>> STRUCTURES =
            DeferredRegister.create(ForgeRegistries.STRUCTURE_FEATURES, WildUpdateMod.MOD_ID);

    public static final RegistryObject<StructureFeature<JigsawConfiguration>> ANCIENT_CITY =
            STRUCTURES.register("ancient_city", () -> new AncientCityStructure(JigsawConfiguration.CODEC));

    private ModStructures() {
    }
}
