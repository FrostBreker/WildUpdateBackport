package fr.frostbreker.wildupdate.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.block.IWaterLoggable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.IWorld;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import javax.annotation.Nullable;
import java.util.Random;

public class SculkShriekerBlock extends ContainerBlock implements IWaterLoggable {
    public static final BooleanProperty SHRIEKING = BooleanProperty.create("shrieking");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final BooleanProperty CAN_SUMMON = BooleanProperty.create("can_summon");
    protected static final VoxelShape COLLIDER = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D);

    public SculkShriekerBlock(AbstractBlock.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(SHRIEKING, false)
                .setValue(WATERLOGGED, false)
                .setValue(CAN_SUMMON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(SHRIEKING, WATERLOGGED, CAN_SUMMON);
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return COLLIDER;
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, IBlockReader level, BlockPos pos) {
        return COLLIDER;
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public int getExpDrop(BlockState state, IWorldReader level, BlockPos pos, int fortune, int silktouch) {
        return silktouch == 0 ? 5 : 0;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState()
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, IWorld level, BlockPos currentPos, BlockPos facingPos) {
        if (state.getValue(WATERLOGGED)) {
            level.getLiquidTicks().scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    @Override
    public void stepOn(World level, BlockPos pos, Entity entity) {
        if (level instanceof ServerWorld) {
            ServerWorld serverLevel = (ServerWorld) level;
            ServerPlayerEntity player = SculkShriekerTileEntity.tryGetPlayer(entity);
            if (player != null) {
                TileEntity te = serverLevel.getBlockEntity(pos);
                if (te instanceof SculkShriekerTileEntity) {
                    ((SculkShriekerTileEntity) te).tryShriek(serverLevel, player);
                }
            }
        }
        super.stepOn(level, pos, entity);
    }

    @Override
    public void onRemove(BlockState state, World level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (level instanceof ServerWorld && state.getValue(SHRIEKING) && !state.is(newState.getBlock())) {
            TileEntity te = level.getBlockEntity(pos);
            if (te instanceof SculkShriekerTileEntity) {
                ((SculkShriekerTileEntity) te).tryRespond((ServerWorld) level, state);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public void tick(BlockState state, ServerWorld level, BlockPos pos, Random random) {
        if (state.getValue(SHRIEKING)) {
            level.setBlock(pos, state.setValue(SHRIEKING, false), 3);
            TileEntity te = level.getBlockEntity(pos);
            if (te instanceof SculkShriekerTileEntity) {
                ((SculkShriekerTileEntity) te).tryRespond(level, state);
            }
        }
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader level) {
        return new SculkShriekerTileEntity();
    }
}
