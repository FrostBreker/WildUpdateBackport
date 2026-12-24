package fr.frostbreker.wildupdate.world;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.EntityFrog;
import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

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
        // The mangroves come from WildWorldGenerator, and no oak may grow between them.
        this.decorator.treesPerChunk = -999;
        this.decorator.grassPerChunk = 5;
        this.decorator.deadBushPerChunk = 1;
        this.decorator.flowersPerChunk = 0;
        this.decorator.sandPatchesPerChunk = 0;
        this.decorator.gravelPatchesPerChunk = 0;
        this.decorator.waterlilyPerChunk = 4;
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCreatureList.add(new SpawnListEntry(EntityFrog.class, 10, 2, 5));
        this.spawnableMonsterList.add(new SpawnListEntry(EntitySlime.class, 1, 1, 1));
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random random) {
        return SWAMP_FEATURE;
    }

    /** Pools of water lie on the lowest ground. */
    @Override
    public void genTerrainBlocks(World world, Random random, ChunkPrimer primer, int x, int z, double noise) {
        if (GRASS_COLOR_NOISE.getValue(x * 0.25D, z * 0.25D) > 0.0D) {
            int localX = x & 15;
            int localZ = z & 15;
            for (int y = 255; y >= 0; y--) {
                if (primer.getBlockState(localZ, y, localX).getMaterial() != Material.AIR) {
                    if (y == 62 && primer.getBlockState(localZ, y, localX).getBlock() != Blocks.WATER) {
                        primer.setBlockState(localZ, y, localX, WATER);
                    }
                    break;
                }
            }
        }
        this.generateBiomeTerrain(world, random, primer, x, z, noise);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getGrassColorAtPos(BlockPos pos) {
        return this.getModdedBiomeGrassColor(GRASS_COLOR_NOISE.getValue(pos.getX() * 0.0225D, pos.getZ() * 0.0225D) < -0.1D ? 5011004 : 6975545);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getFoliageColorAtPos(BlockPos pos) {
        return this.getModdedBiomeFoliageColor(9285927);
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
