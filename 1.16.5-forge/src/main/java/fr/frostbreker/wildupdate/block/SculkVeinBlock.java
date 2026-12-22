package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.init.ModTags;
import fr.frostbreker.wildupdate.sculk.SculkBehaviour;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.IWaterLoggable;
import net.minecraft.block.material.PushReaction;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.IWorld;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class SculkVeinBlock extends Block implements IWaterLoggable, SculkBehaviour {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape UP_SHAPE = Block.box(0.0D, 15.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape DOWN_SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D);
    private static final VoxelShape NORTH_SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 1.0D);
    private static final VoxelShape SOUTH_SHAPE = Block.box(0.0D, 0.0D, 15.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape WEST_SHAPE = Block.box(0.0D, 0.0D, 0.0D, 1.0D, 16.0D, 16.0D);
    private static final VoxelShape EAST_SHAPE = Block.box(15.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    public SculkVeinBlock(AbstractBlock.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, false)
                .setValue(EAST, false)
                .setValue(SOUTH, false)
                .setValue(WEST, false)
                .setValue(UP, false)
                .setValue(DOWN, false)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, WATERLOGGED);
    }

    public static BooleanProperty getFaceProperty(Direction dir) {
        switch (dir) {
            case NORTH: return NORTH;
            case SOUTH: return SOUTH;
            case EAST: return EAST;
            case WEST: return WEST;
            case UP: return UP;
            case DOWN: return DOWN;
            default: return DOWN;
        }
    }

    public static boolean hasVeinFace(BlockState state, Direction dir) {
        BooleanProperty prop = getFaceProperty(dir);
        return state.hasProperty(prop) && state.getValue(prop);
    }

    public static boolean hasAnyFace(BlockState state) {
        for (Direction dir : Direction.values()) {
            if (hasVeinFace(state, dir)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        VoxelShape shape = VoxelShapes.empty();
        if (state.getValue(UP)) shape = VoxelShapes.or(shape, UP_SHAPE);
        if (state.getValue(DOWN)) shape = VoxelShapes.or(shape, DOWN_SHAPE);
        if (state.getValue(NORTH)) shape = VoxelShapes.or(shape, NORTH_SHAPE);
        if (state.getValue(SOUTH)) shape = VoxelShapes.or(shape, SOUTH_SHAPE);
        if (state.getValue(WEST)) shape = VoxelShapes.or(shape, WEST_SHAPE);
        if (state.getValue(EAST)) shape = VoxelShapes.or(shape, EAST_SHAPE);
        return shape.isEmpty() ? DOWN_SHAPE : shape;
    }

    @Override
    public boolean canSurvive(BlockState state, IWorldReader level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            if (hasVeinFace(state, dir)) {
                BlockPos attach = pos.relative(dir);
                if (canAttachVeinTo(level, dir, attach, level.getBlockState(attach))) {
                    return true;
                }
            }
        }
        return false;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        World level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState existing = level.getBlockState(pos);
        boolean isSame = existing.is(this);
        BlockState state = isSame ? existing : this.defaultBlockState()
                .setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);

        Direction clickedFace = context.getClickedFace().getOpposite();
        BlockPos attachPos = pos.relative(clickedFace);
        if (canAttachVeinTo(level, clickedFace, attachPos, level.getBlockState(attachPos))) {
            return state.setValue(getFaceProperty(clickedFace), true);
        }
        for (Direction dir : Direction.values()) {
            BlockPos p = pos.relative(dir);
            if (canAttachVeinTo(level, dir, p, level.getBlockState(p))) {
                return state.setValue(getFaceProperty(dir), true);
            }
        }
        return null;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, IWorld level, BlockPos currentPos, BlockPos facingPos) {
        if (state.getValue(WATERLOGGED)) {
            level.getLiquidTicks().scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (hasVeinFace(state, facing) && !canAttachVeinTo(level, facing, facingPos, facingState)) {
            state = state.setValue(getFaceProperty(facing), false);
            if (!hasAnyFace(state)) {
                return state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
            }
        }
        return state;
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockItemUseContext context) {
        return context.getItemInHand().getItem() != this.asItem() || super.canBeReplaced(state, context);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.DESTROY;
    }

    public static boolean canAttachVeinTo(IBlockReader level, Direction dir, BlockPos pos, BlockState state) {
        return !state.is(ModBlocks.SCULK_VEIN.get())
                && !state.is(ModBlocks.SCULK_CATALYST.get())
                && Block.isFaceFull(state.getBlockSupportShape(level, pos), dir.getOpposite());
    }

    public static boolean hasSubstrateAccess(IWorld level, BlockState state, BlockPos pos) {
        if (!state.is(ModBlocks.SCULK_VEIN.get())) {
            return false;
        }
        for (Direction dir : Direction.values()) {
            if (hasVeinFace(state, dir) && level.getBlockState(pos.relative(dir)).is(ModTags.Blocks.SCULK_REPLACEABLE)) {
                return true;
            }
        }
        return false;
    }

    public static boolean regrow(IWorld level, BlockPos pos, BlockState currentState, Collection<Direction> facings) {
        boolean placed = false;
        BlockState veinState = ModBlocks.SCULK_VEIN.get().defaultBlockState();
        for (Direction dir : facings) {
            BlockPos attachPos = pos.relative(dir);
            if (canAttachVeinTo(level, dir, attachPos, level.getBlockState(attachPos))) {
                veinState = veinState.setValue(getFaceProperty(dir), true);
                placed = true;
            }
        }
        if (!placed) {
            return false;
        }
        if (!currentState.getFluidState().isEmpty()) {
            veinState = veinState.setValue(WATERLOGGED, true);
        }
        level.setBlock(pos, veinState, 3);
        return true;
    }

    public static boolean spreadVeinsFromPosition(IWorld level, BlockPos pos, BlockState state) {
        boolean spreadAny = false;
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = pos.relative(dir);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborState.isAir() || neighborState.is(Blocks.WATER) || neighborState.is(ModBlocks.SCULK_VEIN.get())) {
                BlockState targetVein = neighborState.is(ModBlocks.SCULK_VEIN.get())
                        ? neighborState
                        : ModBlocks.SCULK_VEIN.get().defaultBlockState()
                        .setValue(WATERLOGGED, neighborState.getFluidState().getType() == Fluids.WATER);
                Direction attachFace = dir.getOpposite();
                if (!hasVeinFace(targetVein, attachFace)
                        && !state.is(ModBlocks.SCULK_CATALYST.get())
                        && canAttachVeinTo(level, attachFace, pos, state)) {
                    level.setBlock(neighborPos, targetVein.setValue(getFaceProperty(attachFace), true), 3);
                    spreadAny = true;
                }
            }
        }
        return spreadAny;
    }

    @Override
    public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, IWorld level, BlockPos originPos,
                                Random random, SculkSpreader spreader, boolean spreadVeins) {
        if (spreadVeins && this.attemptPlaceSculk(spreader, level, cursor.getPos(), random)) {
            return cursor.getCharge() - 1;
        }
        return random.nextInt(spreader.chargeDecayRate()) == 0 ? (int) Math.floor(cursor.getCharge() * 0.5F) : cursor.getCharge();
    }

    private boolean attemptPlaceSculk(SculkSpreader spreader, IWorld level, BlockPos pos, Random random) {
        BlockState veinState = level.getBlockState(pos);
        List<Direction> dirs = new ArrayList<>();
        Collections.addAll(dirs, Direction.values());
        Collections.shuffle(dirs, random);

        for (Direction dir : dirs) {
            if (hasVeinFace(veinState, dir)) {
                BlockPos targetPos = pos.relative(dir);
                BlockState targetState = level.getBlockState(targetPos);
                if (targetState.is(spreader.replaceableBlocks())) {
                    BlockState sculkState = ModBlocks.SCULK.get().defaultBlockState();
                    level.setBlock(targetPos, sculkState, 3);
                    // 1.16.5 pushEntitiesUp throws when the new shape adds nothing (a full block replaced by sculk);
                    // 1.19 returns early in that case, so only call it when the old block was not full.
                    if (level instanceof World && !Block.isShapeFullBlock(targetState.getCollisionShape(level, targetPos))) {
                        Block.pushEntitiesUp(targetState, sculkState, (World) level, targetPos);
                    }
                    level.playSound(null, targetPos, ModSounds.SCULK_SPREAD.get(), SoundCategory.BLOCKS, 1.0F, 1.0F);
                    spreadVeinsFromPosition(level, targetPos, sculkState);
                    for (Direction d2 : Direction.values()) {
                        BlockPos adj = targetPos.relative(d2);
                        BlockState adjState = level.getBlockState(adj);
                        if (adjState.is(ModBlocks.SCULK_VEIN.get())) {
                            this.onDischarged(level, adjState, adj, random);
                        }
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void onDischarged(IWorld level, BlockState state, BlockPos pos, Random random) {
        if (!state.is(this)) return;
        BlockState updated = state;
        for (Direction dir : Direction.values()) {
            BooleanProperty prop = getFaceProperty(dir);
            if (updated.getValue(prop) && level.getBlockState(pos.relative(dir)).is(ModBlocks.SCULK.get())) {
                updated = updated.setValue(prop, false);
            }
        }
        if (!hasAnyFace(updated)) {
            FluidState fluid = level.getFluidState(pos);
            updated = (fluid.isEmpty() ? Blocks.AIR : Blocks.WATER).defaultBlockState();
        }
        level.setBlock(pos, updated, 3);
    }
}
