package fr.frostbreker.wildupdate.world.feature;

import com.mojang.serialization.Codec;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.NoFeatureConfig;

import java.util.Random;

/**
 * The sculk of one chunk of the Deep Dark: veins on the rock, then patches. In 1.19 these are features of the biome; a
 * biome of 1.16.5 only decorates the chunks it covers at the surface, so each position is tested here.
 */
public class DeepDarkSculkFeature extends Feature<NoFeatureConfig> {
    /** 1.19 tries 204 to 250 veins and 256 patches over 320 blocks of height: as many for each block of height. */
    private static final int VEINS = 20;
    private static final int PATCHES = 22;

    public DeepDarkSculkFeature(Codec<NoFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(ISeedReader level, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        if (!BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_DEEP_DARK)
                || !DeepDarkZone.mayTouch(level.getSeed(), origin.getX() >> 4, origin.getZ() >> 4)) {
            return false;
        }
        boolean placed = false;
        for (int i = 0; i < VEINS; i++) {
            BlockPos pos = randomPos(origin, random);
            placed |= DeepDarkZone.isDeepDark(level.getBiome(pos)) && SculkVeinFeature.grow(level, random, pos);
        }
        for (int i = 0; i < PATCHES; i++) {
            BlockPos pos = randomPos(origin, random);
            placed |= DeepDarkZone.isDeepDark(level.getBiome(pos)) && SculkPatchFeature.grow(level, random, pos, 0, 0);
        }
        return placed;
    }

    private static BlockPos randomPos(BlockPos origin, Random random) {
        return new BlockPos(origin.getX() + random.nextInt(16),
                DeepDarkZone.MIN_Y + random.nextInt(DeepDarkZone.MAX_Y + 1 - DeepDarkZone.MIN_Y), origin.getZ() + random.nextInt(16));
    }
}
