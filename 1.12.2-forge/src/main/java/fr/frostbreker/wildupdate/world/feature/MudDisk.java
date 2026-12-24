package fr.frostbreker.wildupdate.world.feature;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.world.GenWorld;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;

import java.util.Random;

/** A round patch of mud in the ground. */
public final class MudDisk {
    private MudDisk() {
    }

    public static void place(GenWorld level, Random random, BlockPos origin) {
        int radius = 2 + random.nextInt(4);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-radius, -1, -radius), origin.add(radius, 1, radius))) {
            int dx = pos.getX() - origin.getX();
            int dz = pos.getZ() - origin.getZ();
            Block block = level.getBlockState(pos).getBlock();
            if (dx * dx + dz * dz <= radius * radius && (block == Blocks.DIRT || block == Blocks.GRASS || block == Blocks.CLAY)) {
                level.setBlockState(pos, ModBlocks.MUD.getDefaultState(), 2);
            }
        }
    }
}
