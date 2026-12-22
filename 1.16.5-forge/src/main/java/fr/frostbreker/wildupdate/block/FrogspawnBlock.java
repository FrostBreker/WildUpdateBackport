package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.entity.frog.TadpoleEntity;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.material.PushReaction;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.IWorld;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import java.util.Random;

public class FrogspawnBlock extends Block {
    private static final int MIN_TADPOLES_SPAWN = 2;
    private static final int MAX_TADPOLES_SPAWN = 5;
    private static final int MIN_HATCH_TICK_DELAY = 3600;
    private static final int MAX_HATCH_TICK_DELAY = 12000;
    protected static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.5D, 16.0D);

    public FrogspawnBlock(AbstractBlock.Properties properties) {
        super(properties);
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.DESTROY;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, IWorldReader level, BlockPos pos) {
        return mayPlaceOn(level, pos.below());
    }

    @Override
    public void onPlace(BlockState state, World level, BlockPos pos, BlockState oldState, boolean isMoving) {
        int delay = MIN_HATCH_TICK_DELAY + level.getRandom().nextInt(MAX_HATCH_TICK_DELAY - MIN_HATCH_TICK_DELAY);
        level.getBlockTicks().scheduleTick(pos, this, delay);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, IWorld level, BlockPos currentPos, BlockPos facingPos) {
        return !this.canSurvive(state, level, currentPos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    @Override
    public void tick(BlockState state, ServerWorld level, BlockPos pos, Random random) {
        if (!this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, false);
        } else {
            hatchFrogspawn(level, pos, random);
        }
    }

    @Override
    public void entityInside(BlockState state, World level, BlockPos pos, Entity entity) {
        if (entity.getType() == EntityType.FALLING_BLOCK) {
            level.destroyBlock(pos, false);
        }
    }

    private static boolean mayPlaceOn(IBlockReader level, BlockPos pos) {
        FluidState belowFluid = level.getFluidState(pos);
        FluidState aboveFluid = level.getFluidState(pos.above());
        return belowFluid.getType() == Fluids.WATER && aboveFluid.getType() == Fluids.EMPTY;
    }

    private void hatchFrogspawn(ServerWorld level, BlockPos pos, Random random) {
        level.destroyBlock(pos, false);
        level.playSound(null, pos, ModSounds.FROGSPAWN_HATCH.get(), SoundCategory.BLOCKS, 1.0F, 1.0F);
        int count = MIN_TADPOLES_SPAWN + random.nextInt(MAX_TADPOLES_SPAWN - MIN_TADPOLES_SPAWN + 1);
        for (int i = 0; i < count; i++) {
            TadpoleEntity tadpole = ModEntities.TADPOLE.get().create(level);
            if (tadpole != null) {
                double x = pos.getX() + MathHelper.clamp(random.nextDouble(), 0.2D, 0.8D);
                double z = pos.getZ() + MathHelper.clamp(random.nextDouble(), 0.2D, 0.8D);
                float yaw = 1 + random.nextInt(360);
                tadpole.moveTo(x, pos.getY() - 0.5D, z, yaw, 0.0F);
                tadpole.setPersistenceRequired();
                level.addFreshEntity(tadpole);
            }
        }
    }
}
