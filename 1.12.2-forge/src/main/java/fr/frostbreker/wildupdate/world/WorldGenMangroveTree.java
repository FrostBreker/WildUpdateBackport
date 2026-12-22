package fr.frostbreker.wildupdate.world;

import fr.frostbreker.wildupdate.block.BlockMangrovePropagule;
import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

public final class WorldGenMangroveTree {
    public static boolean generate(World world, BlockPos origin, Random rand, boolean tall) {
        int rootHeight = tall ? (3 + rand.nextInt(4)) : (1 + rand.nextInt(3));
        int trunkHeight = (tall ? 5 : 3) + rand.nextInt(tall ? 6 : 3);
        BlockPos trunkBase = origin.up(rootHeight);

        // Place prop roots
        placeRoot(world, trunkBase.down());
        for (EnumFacing dir : EnumFacing.Plane.HORIZONTAL) {
            BlockPos cursor = trunkBase.offset(dir);
            for (int step = 0; step < rootHeight + 3; step++) {
                if (!world.isAirBlock(cursor) && world.getBlockState(cursor).getBlock() != Blocks.WATER
                        && world.getBlockState(cursor).getBlock() != ModBlocks.MUD) {
                    break;
                }
                placeRoot(world, cursor);
                cursor = rand.nextBoolean() ? cursor.down() : cursor.down().offset(dir);
            }
        }

        // Trunk
        for (int y = 0; y < trunkHeight; y++) {
            world.setBlockState(trunkBase.up(y), ModBlocks.MANGROVE_LOG.getDefaultState(), 2);
        }

        // Canopy
        BlockPos top = trunkBase.up(trunkHeight);
        for (int i = 0; i < 65; i++) {
            int dx = rand.nextInt(4) - rand.nextInt(4);
            int dy = rand.nextInt(3) - rand.nextInt(3);
            int dz = rand.nextInt(4) - rand.nextInt(4);
            BlockPos leafPos = top.add(dx, dy, dz);
            if (world.isAirBlock(leafPos)) {
                world.setBlockState(leafPos, ModBlocks.MANGROVE_LEAVES.getDefaultState(), 2);
                if (rand.nextFloat() < 0.12F && world.isAirBlock(leafPos.down()) && world.isAirBlock(leafPos.down(2))) {
                    world.setBlockState(leafPos.down(),
                            ModBlocks.MANGROVE_PROPAGULE.getDefaultState()
                                    .withProperty(BlockMangrovePropagule.HANGING, true)
                                    .withProperty(BlockMangrovePropagule.AGE, rand.nextInt(5)),
                            2);
                }
            }
        }
        return true;
    }

    private static void placeRoot(World world, BlockPos pos) {
        IBlockState s = world.getBlockState(pos);
        if (s.getBlock() == ModBlocks.MUD || s.getBlock() == ModBlocks.MUDDY_MANGROVE_ROOTS) {
            world.setBlockState(pos, ModBlocks.MUDDY_MANGROVE_ROOTS.getDefaultState(), 2);
        } else {
            world.setBlockState(pos, ModBlocks.MANGROVE_ROOTS.getDefaultState(), 2);
        }
    }

    private WorldGenMangroveTree() {
    }
}
