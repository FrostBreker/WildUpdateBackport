package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.init.ModTags;
import fr.frostbreker.wildupdate.sculk.SculkBehaviour;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class SculkVeinBlock extends MultifaceBlock implements SimpleWaterloggedBlock, SculkBehaviour {
    private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public SculkVeinBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATERLOGGED);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level, BlockPos currentPos, BlockPos facingPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.getItemInHand().is(ModBlocks.SCULK_VEIN.get().asItem()) || super.canBeReplaced(state, context);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.DESTROY;
    }

    public static boolean hasVeinFace(BlockState state, Direction dir) {
        BooleanProperty prop = getFaceProperty(dir);
        return state.hasProperty(prop) && state.getValue(prop);
    }

    public static boolean canAttachVeinTo(BlockGetter level, Direction dir, BlockPos pos, BlockState state) {
        return !state.is(ModBlocks.SCULK_VEIN.get())
                && !state.is(ModBlocks.SCULK_CATALYST.get())
                && Block.isFaceFull(state.getBlockSupportShape(level, pos), dir.getOpposite());
    }

    public static boolean hasSubstrateAccess(LevelAccessor level, BlockState state, BlockPos pos) {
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

    public static boolean regrow(LevelAccessor level, BlockPos pos, BlockState currentState, Collection<Direction> facings) {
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

    public static boolean spreadVeinsFromPosition(LevelAccessor level, BlockPos pos, BlockState state) {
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
    public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, LevelAccessor level, BlockPos originPos,
                                Random random, SculkSpreader spreader, boolean spreadVeins) {
        if (spreadVeins && this.attemptPlaceSculk(spreader, level, cursor.getPos(), random)) {
            return cursor.getCharge() - 1;
        }
        return random.nextInt(spreader.chargeDecayRate()) == 0 ? (int) Math.floor(cursor.getCharge() * 0.5F) : cursor.getCharge();
    }

    private boolean attemptPlaceSculk(SculkSpreader spreader, LevelAccessor level, BlockPos pos, Random random) {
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
                    if (level instanceof Level realLevel) {
                        Block.pushEntitiesUp(targetState, sculkState, realLevel, targetPos);
                    }
                    level.playSound(null, targetPos, ModSounds.SCULK_SPREAD.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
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
    public void onDischarged(LevelAccessor level, BlockState state, BlockPos pos, Random random) {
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
