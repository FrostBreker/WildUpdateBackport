package fr.frostbreker.wildupdate.world.feature;

import fr.frostbreker.wildupdate.block.BlockSculkVein;
import fr.frostbreker.wildupdate.world.GenWorld;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** A few veins on the rock of the Deep Dark. */
public final class SculkVeinPatch {
    private static final ResourceLocation DEEPSLATE = new ResourceLocation("cavesandcliffs", "deepslate");
    private static final ResourceLocation TUFF = new ResourceLocation("cavesandcliffs", "tuff");

    private SculkVeinPatch() {
    }

    public static boolean grow(GenWorld level, Random random, BlockPos origin) {
        if (!isAirOrWater(level.getBlockState(origin))) {
            return false;
        }
        List<EnumFacing> faces = shuffled(random, null);
        if (placeOn(level, origin, faces, random)) {
            return true;
        }
        for (EnumFacing direction : faces) {
            BlockPos next = origin.offset(direction);
            IBlockState state = level.getBlockState(next);
            if ((isAirOrWater(state) || state.getBlock() instanceof BlockSculkVein)
                    && placeOn(level, next, shuffled(random, direction.getOpposite()), random)) {
                return true;
            }
        }
        return false;
    }

    /** Puts a vein on the first of the given faces that touches cave rock, then lets it creep one step further. */
    private static boolean placeOn(GenWorld level, BlockPos pos, List<EnumFacing> faces, Random random) {
        for (EnumFacing face : faces) {
            if (isCaveRock(level.getBlockState(pos.offset(face)))) {
                IBlockState vein = BlockSculkVein.withFace(level.getBlockState(pos), level, pos, face);
                if (vein == null) {
                    return false;
                }
                level.setBlockState(pos, vein, 3);
                BlockSculkVein.spreadFromFaceRandomly(level, pos, vein, face, random, true);
                return true;
            }
        }
        return false;
    }

    private static List<EnumFacing> shuffled(Random random, @Nullable EnumFacing except) {
        List<EnumFacing> directions = new ArrayList<>(Arrays.asList(EnumFacing.values()));
        directions.remove(except);
        Collections.shuffle(directions, random);
        return directions;
    }

    private static boolean isCaveRock(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.STONE ? state.getValue(BlockStone.VARIANT).isNatural()
                : DEEPSLATE.equals(block.getRegistryName()) || TUFF.equals(block.getRegistryName());
    }

    private static boolean isAirOrWater(IBlockState state) {
        return GenWorld.isAir(state) || state.getBlock() == Blocks.WATER;
    }
}
