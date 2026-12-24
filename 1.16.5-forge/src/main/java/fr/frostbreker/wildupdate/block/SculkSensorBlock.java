package fr.frostbreker.wildupdate.block;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.block.IWaterLoggable;
import net.minecraft.entity.Entity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.state.IntegerProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.SoundCategory;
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

public class SculkSensorBlock extends ContainerBlock implements IWaterLoggable {
    public enum Phase implements IStringSerializable {
        INACTIVE("inactive"),
        ACTIVE("active"),
        COOLDOWN("cooldown");

        private final String name;

        Phase(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public static final EnumProperty<Phase> PHASE = EnumProperty.create("sculk_sensor_phase", Phase.class);
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    protected static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D);

    public static final int ACTIVE_TICKS = 40;
    public static final int COOLDOWN_TICKS = 1;

    public SculkSensorBlock(AbstractBlock.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(PHASE, Phase.INACTIVE)
                .setValue(POWER, 0)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(PHASE, POWER, WATERLOGGED);
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return SHAPE;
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
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, IBlockReader level, BlockPos pos, Direction direction) {
        return state.getValue(POWER);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, World level, BlockPos pos) {
        TileEntity te = level.getBlockEntity(pos);
        if (te instanceof SculkSensorTileEntity) {
            return state.getValue(PHASE) == Phase.ACTIVE ? ((SculkSensorTileEntity) te).getLastVibrationFrequency() : 0;
        }
        return 0;
    }

    public static boolean canActivate(BlockState state) {
        return state.getValue(PHASE) == Phase.INACTIVE;
    }

    /** Whoever walks on the sensor sets it off at full strength, sneaking or not; a warden does not. */
    @Override
    public void stepOn(World level, BlockPos pos, Entity entity) {
        BlockState state = level.getBlockState(pos);
        if (!level.isClientSide && state.is(this) && canActivate(state) && entity.getType() != ModEntities.WARDEN.get()) {
            TileEntity te = level.getBlockEntity(pos);
            if (te instanceof SculkSensorTileEntity) {
                ((SculkSensorTileEntity) te).setLastVibrationFrequency(WildGameEvents.STEP.getVibrationFrequency());
            }
            activate(entity, level, pos, state, 15);
        }
        super.stepOn(level, pos, entity);
    }

    public static void activate(@Nullable Entity source, World level, BlockPos pos, BlockState state, int power) {
        level.setBlock(pos, state.setValue(PHASE, Phase.ACTIVE).setValue(POWER, power), 3);
        level.getBlockTicks().scheduleTick(pos, state.getBlock(), ACTIVE_TICKS);
        updateNeighbours(level, pos);
        if (level instanceof ServerWorld) {
            Vibrations.onSensorClick((ServerWorld) level, pos.immutable(), source);
        }
        if (!state.getValue(WATERLOGGED)) {
            level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    ModSounds.SCULK_SENSOR_CLICKING.get(), SoundCategory.BLOCKS, 1.0F,
                    level.random.nextFloat() * 0.2F + 0.8F);
        }
    }

    public static void deactivate(World level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(PHASE, Phase.COOLDOWN).setValue(POWER, 0), 3);
        level.getBlockTicks().scheduleTick(pos, state.getBlock(), COOLDOWN_TICKS);
        if (!state.getValue(WATERLOGGED)) {
            level.playSound(null, pos, ModSounds.SCULK_SENSOR_CLICKING_STOP.get(), SoundCategory.BLOCKS, 1.0F,
                    level.random.nextFloat() * 0.2F + 0.8F);
        }
        updateNeighbours(level, pos);
    }

    private static void updateNeighbours(World level, BlockPos pos) {
        level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
        level.updateNeighborsAt(pos.below(), level.getBlockState(pos).getBlock());
    }

    @Override
    public void tick(BlockState state, ServerWorld level, BlockPos pos, Random random) {
        Phase phase = state.getValue(PHASE);
        if (phase == Phase.ACTIVE) {
            deactivate(level, pos, state);
        } else if (phase == Phase.COOLDOWN) {
            level.setBlock(pos, state.setValue(PHASE, Phase.INACTIVE), 3);
        }
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader level) {
        return new SculkSensorTileEntity();
    }
}
