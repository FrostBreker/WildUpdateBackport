package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModWorldGen;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.trees.Tree;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.BaseTreeFeatureConfig;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.IFeatureConfig;
import net.minecraft.world.server.ServerWorld;

import javax.annotation.Nullable;
import java.util.Random;

public class MangroveTreeGrower extends Tree {
    private final float tallProbability;

    public MangroveTreeGrower(float tallProbability) {
        this.tallProbability = tallProbability;
    }

    @Nullable
    @Override
    protected ConfiguredFeature<BaseTreeFeatureConfig, ?> getConfiguredFeature(Random random, boolean hasFlowers) {
        return null;
    }

    @Override
    public boolean growTree(ServerWorld level, ChunkGenerator generator, BlockPos pos, BlockState state, Random random) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 4);
        boolean tall = random.nextFloat() < this.tallProbability;
        boolean placed = (tall ? ModWorldGen.TALL_MANGROVE_TREE.get() : ModWorldGen.MANGROVE_TREE.get())
                .place(level, generator, random, pos, IFeatureConfig.NONE);
        if (!placed) {
            level.setBlock(pos, state, 4);
            return false;
        }
        return true;
    }
}
