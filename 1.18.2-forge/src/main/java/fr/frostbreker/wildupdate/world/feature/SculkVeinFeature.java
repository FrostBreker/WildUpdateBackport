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
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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

        if (!isAirOrWater(level.getBlockState(origin))) {
            return false;
        }
        List<Direction> faces = shuffled(random, null);
        if (placeOn(level, origin, faces, random)) {
            return true;
        }
        for (Direction direction : faces) {
            BlockPos next = origin.relative(direction);
            BlockState state = level.getBlockState(next);
            if ((isAirOrWater(state) || state.is(ModBlocks.SCULK_VEIN.get()))
                    && placeOn(level, next, shuffled(random, direction.getOpposite()), random)) {
                return true;
            }
        }
        return false;
    }

    /** Puts a vein on the first of the given faces that touches cave rock, then lets it creep one step further. */
    private static boolean placeOn(WorldGenLevel level, BlockPos pos, List<Direction> faces, Random random) {
        for (Direction face : faces) {
            if (VALID_SUBSTRATES.contains(level.getBlockState(pos.relative(face)).getBlock())) {
                BlockState vein = ((MultifaceBlock) ModBlocks.SCULK_VEIN.get())
                        .getStateForPlacement(level.getBlockState(pos), level, pos, face);
                if (vein == null) {
                    return false;
                }
                level.setBlock(pos, vein, 3);
                level.getChunk(pos).markPosForPostprocessing(pos);
                SculkVeinBlock.spreadFromFaceRandomly(level, pos, vein, face, random, true);
                return true;
            }
        }
        return false;
    }

    private static List<Direction> shuffled(Random random, @Nullable Direction except) {
        List<Direction> directions = new ArrayList<>(List.of(Direction.values()));
        directions.remove(except);
        Collections.shuffle(directions, random);
        return directions;
    }

    private static boolean isAirOrWater(BlockState state) {
        return state.isAir() || state.is(Blocks.WATER);
    }
}
