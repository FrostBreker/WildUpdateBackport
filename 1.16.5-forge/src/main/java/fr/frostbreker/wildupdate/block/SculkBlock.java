package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.sculk.SculkBehaviour;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorld;
import net.minecraft.world.IWorldReader;

import java.util.Random;

public class SculkBlock extends Block implements SculkBehaviour {
    public SculkBlock(AbstractBlock.Properties properties) {
        super(properties);
    }

    @Override
    public int getExpDrop(BlockState state, IWorldReader level, BlockPos pos, int fortune, int silktouch) {
        return silktouch == 0 ? 1 : 0;
    }

    @Override
    public boolean canChangeBlockStateOnSpread() {
        return false;
    }

    @Override
    public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, IWorld level, BlockPos originPos,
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
                    level.playSound(null, pos, growth.getSoundType().getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 1.0F);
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
        float d = (float) Math.sqrt(pos.distSqr(originPos)) - (float) noGrowth;
        float distSq = d * d;
        float r = (float) (SculkSpreader.MAX_GROWTH_RATE_RADIUS - noGrowth);
        float factor = Math.min(1.0F, distSq / (r * r));
        return Math.max(1, (int) ((float) charge * factor * 0.5F));
    }

    private static BlockState getRandomGrowthState(IWorld level, BlockPos pos, Random random, boolean isWorldGen) {
        BlockState state;
        if (random.nextInt(SculkSpreader.SHRIEKER_PLACEMENT_RATE) == 0) {
            state = ModBlocks.SCULK_SHRIEKER.get().defaultBlockState()
                    .setValue(SculkShriekerBlock.CAN_SUMMON, isWorldGen);
        } else {
            state = ModBlocks.SCULK_SENSOR.get().defaultBlockState();
        }
        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && !level.getFluidState(pos).isEmpty()) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, true);
        }
        return state;
    }

    private static boolean canPlaceGrowth(IWorld level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        if (!above.isAir() && (!above.is(Blocks.WATER) || above.getFluidState().getType() != Fluids.WATER)) {
            return false;
        }
        int existing = 0;
        for (BlockPos check : BlockPos.betweenClosed(pos.offset(-7, -2, -7), pos.offset(7, 2, 7))) {
            BlockState s = level.getBlockState(check);
            if (s.is(ModBlocks.SCULK_SENSOR.get()) || s.is(ModBlocks.SCULK_SHRIEKER.get())) {
                existing++;
                if (existing >= 1) {
                    return false;
                }
            }
        }
        return true;
    }
}
