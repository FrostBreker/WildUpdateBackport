package fr.frostbreker.wildupdate.world.feature;

import java.util.Arrays;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.tags.BlockTags;
import com.mojang.serialization.Codec;
import fr.frostbreker.wildupdate.block.SculkVeinBlock;
import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;

public class SculkVeinFeature extends Feature<NoFeatureConfig> {

    public SculkVeinFeature(Codec<NoFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(ISeedReader level, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        return grow(level, random, origin);
    }

    static boolean grow(ISeedReader level, Random random, BlockPos origin) {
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
    private static boolean placeOn(ISeedReader level, BlockPos pos, List<Direction> faces, Random random) {
        for (Direction face : faces) {
            if (isCaveRock(level.getBlockState(pos.relative(face)))) {
                BlockState vein = SculkVeinBlock.withFace(level.getBlockState(pos), level, pos, face);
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
        List<Direction> directions = new ArrayList<>(Arrays.asList(Direction.values()));
        directions.remove(except);
        Collections.shuffle(directions, random);
        return directions;
    }

    /** Stone and its kinds, deepslate and tuff included when a mod adds them to the tag. */
    private static boolean isCaveRock(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD);
    }

    private static boolean isAirOrWater(BlockState state) {
        return state.isAir() || state.is(Blocks.WATER);
    }
}
