package fr.frostbreker.wildupdate.world.feature;

import com.mojang.serialization.Codec;
import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.Random;

/**
 * 1.19 disk_grass feature for Mangrove Swamp: converts mud/dirt disks (radius 2-6, half-height 2)
 * into grass_block (if air above) or dirt.
 */
public class MudDiskFeature extends Feature<NoneFeatureConfiguration> {
    public MudDiskFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        Random random = context.random();
        int radius = 2 + random.nextInt(5);
        int radiusSq = radius * radius;
        boolean placedAny = false;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radiusSq) continue;
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(ModBlocks.MUD.get()) || state.is(Blocks.DIRT)) {
                        BlockState above = level.getBlockState(pos.above());
                        if (!above.getMaterial().isSolid() && above.getFluidState().isEmpty()) {
                            level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                        } else {
                            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
                        }
                        placedAny = true;
                    }
                }
            }
        }
        return placedAny;
    }
}
