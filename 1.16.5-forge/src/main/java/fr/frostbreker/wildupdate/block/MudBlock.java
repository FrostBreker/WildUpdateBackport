package fr.frostbreker.wildupdate.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.pathfinding.PathType;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Random;

public class MudBlock extends Block {
    protected static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 14.0D, 16.0D);
    private static final ResourceLocation CAC_DRIPSTONE = new ResourceLocation("cavesandcliffs", "pointed_dripstone");

    public MudBlock(AbstractBlock.Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getBlockSupportShape(BlockState state, IBlockReader level, BlockPos pos) {
        return VoxelShapes.block();
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return VoxelShapes.block();
    }

    @Override
    public boolean isPathfindable(BlockState state, IBlockReader level, BlockPos pos, PathType type) {
        return false;
    }

    @Override
    public float getShadeBrightness(BlockState state, IBlockReader level, BlockPos pos) {
        return 0.2F;
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // Synergy with CavesAndCliffsBackport pointed_dripstone: mud above dripstone dries to clay
        if (random.nextFloat() < 0.17578125F) {
            Block dripstone = ForgeRegistries.BLOCKS.getValue(CAC_DRIPSTONE);
            if (dripstone != null && dripstone != Blocks.AIR && isStalactite(world.getBlockState(pos.below(2)), dripstone)) {
                world.setBlockAndUpdate(pos, Blocks.CLAY.defaultBlockState());
            }
        }
    }

    private static boolean isStalactite(BlockState state, Block dripstone) {
        return state.is(dripstone) && state.getValues().entrySet().stream()
                .noneMatch(value -> value.getKey().getName().equals("vertical_direction") && value.getValue() != Direction.DOWN);
    }
}
