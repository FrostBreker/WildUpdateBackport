package fr.frostbreker.wildupdate.world.feature;

import com.mojang.serialization.Codec;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModWorldGen;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.NoFeatureConfig;

import java.util.Random;

/** One mangrove of a mangrove swamp: 85 % tall, where a propagule could live and under at most 5 blocks of water. */
public class MangroveVegetationFeature extends Feature<NoFeatureConfig> {
    private static final int MAX_WATER_DEPTH = 5;
    private static final float TALL_CHANCE = 0.85F;

    public MangroveVegetationFeature(Codec<NoFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(ISeedReader level, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        int surface = level.getHeight(Heightmap.Type.WORLD_SURFACE_WG, origin.getX(), origin.getZ());
        if (surface - origin.getY() > MAX_WATER_DEPTH || !ModBlocks.MANGROVE_PROPAGULE.get().defaultBlockState().canSurvive(level, origin)) {
            return false;
        }
        Feature<NoFeatureConfig> tree = random.nextFloat() < TALL_CHANCE ? ModWorldGen.TALL_MANGROVE_TREE.get() : ModWorldGen.MANGROVE_TREE.get();
        return tree.place(level, generator, random, origin, config);
    }
}
