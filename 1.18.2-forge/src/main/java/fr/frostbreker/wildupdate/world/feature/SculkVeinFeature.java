package fr.frostbreker.wildupdate.world.feature;

import com.mojang.serialization.Codec;
import fr.frostbreker.wildupdate.block.SculkVeinBlock;
import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

import java.util.Random;
import java.util.Set;

public class SculkVeinFeature extends Feature<NoneFeatureConfiguration> {
    private static final Set<Block> VALID_SUBSTRATES = Set.of(
            Blocks.STONE, Blocks.ANDESITE, Blocks.DIORITE, Blocks.GRANITE,
            Blocks.DRIPSTONE_BLOCK, Blocks.CALCITE, Blocks.TUFF, Blocks.DEEPSLATE
    );

    public SculkVeinFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        Random random = context.random();

        BlockState atOrigin = level.getBlockState(origin);
        if (!atOrigin.isAir() && !atOrigin.is(Blocks.WATER)) {
            return false;
        }

        BlockState veinState = ModBlocks.SCULK_VEIN.get().defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, atOrigin.getFluidState().getType() == Fluids.WATER);

        boolean attached = false;
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = origin.relative(dir);
            BlockState neighbor = level.getBlockState(neighborPos);
            if (VALID_SUBSTRATES.contains(neighbor.getBlock())
                    && SculkVeinBlock.canAttachVeinTo(level, dir, neighborPos, neighbor)) {
                veinState = veinState.setValue(MultifaceBlock.getFaceProperty(dir), true);
                attached = true;
            }
        }

        if (!attached) {
            return false;
        }

        level.setBlock(origin, veinState, 2);
        return true;
    }
}
