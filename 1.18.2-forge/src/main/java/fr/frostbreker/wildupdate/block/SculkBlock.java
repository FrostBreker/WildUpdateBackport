package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.sculk.SculkBehaviour;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;

import java.util.Random;

public class SculkBlock extends Block implements SculkBehaviour {
    public SculkBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public int getExpDrop(BlockState state, LevelReader level, BlockPos pos, int fortune, int silktouch) {
        return silktouch == 0 ? 1 : 0;
    }

    @Override
    public boolean canChangeBlockStateOnSpread() {
        return false;
    }

    @Override
    public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, LevelAccessor level, BlockPos originPos,
                                Random random, SculkSpreader spreader, boolean spreadVeins) {
        int charge = cursor.getCharge();
        if (charge != 0 && random.nextInt(spreader.chargeDecayRate()) == 0) {
            BlockPos pos = cursor.getPos();
            boolean insideNoGrowth = pos.closerThan(originPos, spreader.noGrowthRadius());
            if (!insideNoGrowth && canPlaceGrowth(level, pos)) {
                int cost = spreader.growthSpawnCost();
                if (random.nextInt(cost) < charge) {
                    BlockPos abovePos = pos.above();
                    BlockState growth = getRandomGrowthState(level, abovePos, random, spreader.isWorldGeneration());
                    level.setBlock(abovePos, growth, 3);
                    level.playSound(null, pos, growth.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
                }
                return Math.max(0, charge - cost);
            }
            if (random.nextInt(spreader.additionalDecayRate()) != 0) {
                return charge;
            }
            int decay = insideNoGrowth ? 1 : getDecayPenalty(spreader, pos, originPos, charge);
            return charge - decay;
        }
        return charge;
    }

    private static int getDecayPenalty(SculkSpreader spreader, BlockPos pos, BlockPos originPos, int charge) {
        int noGrowth = spreader.noGrowthRadius();
        float distSq = Mth.square((float) Math.sqrt(pos.distSqr(originPos)) - (float) noGrowth);
        int rangeSq = Mth.square(SculkSpreader.MAX_GROWTH_RATE_RADIUS - noGrowth);
        float factor = Math.min(1.0F, distSq / (float) rangeSq);
        return Math.max(1, (int) ((float) charge * factor * 0.5F));
    }

    private static BlockState getRandomGrowthState(LevelAccessor level, BlockPos pos, Random random, boolean isWorldGen) {
        BlockState state;
        if (random.nextInt(SculkSpreader.SHRIEKER_PLACEMENT_RATE) == 0) {
            state = ModBlocks.SCULK_SHRIEKER.get().defaultBlockState()
                    .setValue(SculkShriekerBlock.CAN_SUMMON, isWorldGen);
        } else {
            state = Blocks.SCULK_SENSOR.defaultBlockState();
        }
        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && !level.getFluidState(pos).isEmpty()) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, true);
        }
        return state;
    }

    private static boolean canPlaceGrowth(LevelAccessor level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        if (!above.isAir() && (!above.is(Blocks.WATER) || !above.getFluidState().is(Fluids.WATER))) {
            return false;
        }
        int existing = 0;
        for (BlockPos check : BlockPos.betweenClosed(pos.offset(-7, -2, -7), pos.offset(7, 2, 7))) {
            BlockState s = level.getBlockState(check);
            if (s.is(Blocks.SCULK_SENSOR) || s.is(ModBlocks.SCULK_SHRIEKER.get())) {
                existing++;
                if (existing >= 1) {
                    return false;
                }
            }
        }
        return true;
    }
}
