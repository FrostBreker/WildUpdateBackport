package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.entity.frog.TadpoleEntity;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Random;

public class FrogspawnBlock extends Block {
    private static final int MIN_TADPOLES_SPAWN = 2;
    private static final int MAX_TADPOLES_SPAWN = 5;
    private static final int MIN_HATCH_TICK_DELAY = 3600;
    private static final int MAX_HATCH_TICK_DELAY = 12000;
    protected static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.5D, 16.0D);

    public FrogspawnBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public net.minecraft.world.level.material.PushReaction getPistonPushReaction(BlockState state) {
        return net.minecraft.world.level.material.PushReaction.DESTROY;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return mayPlaceOn(level, pos.below());
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        int delay = MIN_HATCH_TICK_DELAY + level.getRandom().nextInt(MAX_HATCH_TICK_DELAY - MIN_HATCH_TICK_DELAY);
        level.scheduleTick(pos, this, delay);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level, BlockPos currentPos, BlockPos facingPos) {
        return !this.canSurvive(state, level, currentPos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, Random random) {
        if (!this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, false);
        } else {
            hatchFrogspawn(level, pos, random);
        }
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity.getType() == EntityType.FALLING_BLOCK) {
            level.destroyBlock(pos, false);
        }
    }

    private static boolean mayPlaceOn(BlockGetter level, BlockPos pos) {
        FluidState belowFluid = level.getFluidState(pos);
        FluidState aboveFluid = level.getFluidState(pos.above());
        return belowFluid.getType() == Fluids.WATER && aboveFluid.getType() == Fluids.EMPTY;
    }

    private void hatchFrogspawn(ServerLevel level, BlockPos pos, Random random) {
        level.destroyBlock(pos, false);
        level.playSound(null, pos, ModSounds.FROGSPAWN_HATCH.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        int count = MIN_TADPOLES_SPAWN + random.nextInt(MAX_TADPOLES_SPAWN - MIN_TADPOLES_SPAWN + 1);
        for (int i = 0; i < count; i++) {
            TadpoleEntity tadpole = ModEntities.TADPOLE.get().create(level);
            if (tadpole != null) {
                double x = pos.getX() + Mth.clamp(random.nextDouble(), 0.2D, 0.8D);
                double z = pos.getZ() + Mth.clamp(random.nextDouble(), 0.2D, 0.8D);
                float yaw = 1 + random.nextInt(360);
                tadpole.moveTo(x, pos.getY() - 0.5D, z, yaw, 0.0F);
                tadpole.setPersistenceRequired();
                level.addFreshEntity(tadpole);
            }
        }
    }
}
