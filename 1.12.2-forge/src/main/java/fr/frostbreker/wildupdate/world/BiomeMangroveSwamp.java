package fr.frostbreker.wildupdate.world;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.EntityFrog;
import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = WildUpdateMod.MOD_ID)
public class BiomeMangroveSwamp extends Biome {
    public static BiomeMangroveSwamp MANGROVE_SWAMP;

    public BiomeMangroveSwamp() {
        super(new BiomeProperties("Mangrove Swamp")
                .setBaseHeight(-0.2F)
                .setHeightVariation(0.1F)
                .setTemperature(0.8F)
                .setRainfall(0.9F)
                .setWaterColor(3832426));
        this.setRegistryName(WildUpdateMod.id("mangrove_swamp"));
        this.topBlock = ModBlocks.MUD.getDefaultState();
        this.fillerBlock = ModBlocks.MUD.getDefaultState();
        this.decorator.treesPerChunk = 0;
        this.decorator.waterlilyPerChunk = 4;
        this.decorator.reedsPerChunk = 10;
        this.spawnableCreatureList.add(new SpawnListEntry(EntityFrog.class, 10, 2, 5));
        this.spawnableMonsterList.add(new SpawnListEntry(EntitySlime.class, 1, 1, 1));
    }

    @SubscribeEvent
    public static void onRegisterBiomes(RegistryEvent.Register<Biome> event) {
        ModBlocks.init();
        MANGROVE_SWAMP = new BiomeMangroveSwamp();
        event.getRegistry().register(MANGROVE_SWAMP);
        BiomeDictionary.addTypes(MANGROVE_SWAMP,
                BiomeDictionary.Type.SWAMP,
                BiomeDictionary.Type.WET,
                BiomeDictionary.Type.WATER);
        BiomeManager.addBiome(BiomeManager.BiomeType.WARM, new BiomeManager.BiomeEntry(MANGROVE_SWAMP, 6));
        BiomeManager.addSpawnBiome(MANGROVE_SWAMP);
    }
}
