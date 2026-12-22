package fr.frostbreker.wildupdate.world.feature;

import com.mojang.serialization.Codec;
import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.NoFeatureConfig;

import java.util.Random;

public class MudDiskFeature extends Feature<NoFeatureConfig> {
    public MudDiskFeature(Codec<NoFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(ISeedReader level, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        int radius = 2 + random.nextInt(4);
        boolean placed = false;
        BlockState mud = ModBlocks.MUD.get().defaultBlockState();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    BlockState s = level.getBlockState(pos);
                    if (s.is(Blocks.DIRT) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.CLAY)) {
                        level.setBlock(pos, mud, 2);
                        placed = true;
                    }
                }
            }
        }
        return placed;
    }
}
