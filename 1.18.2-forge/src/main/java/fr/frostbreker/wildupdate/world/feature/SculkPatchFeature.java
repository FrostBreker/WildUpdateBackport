package fr.frostbreker.wildupdate.world.feature;

import com.mojang.serialization.Codec;
import fr.frostbreker.wildupdate.block.SculkShriekerBlock;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.sculk.SculkBehaviour;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

import java.util.Random;

public class SculkPatchFeature extends Feature<NoneFeatureConfiguration> {
    private final int extraRareGrowthsMin;
    private final int extraRareGrowthsMax;

    public SculkPatchFeature(Codec<NoneFeatureConfiguration> codec, int extraRareGrowthsMin, int extraRareGrowthsMax) {
        super(codec);
        this.extraRareGrowthsMin = extraRareGrowthsMin;
        this.extraRareGrowthsMax = extraRareGrowthsMax;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        if (!canSpreadFrom(level, origin)) {
            // Snap to nearest cave floor/wall within +/-8 blocks so Deep Dark caves are heavily blanketed in Sculk
            BlockPos found = null;
            for (int dy = 1; dy <= 8; dy++) {
                BlockPos up = origin.above(dy);
                if (canSpreadFrom(level, up)) {
                    found = up;
                    break;
                }
                BlockPos down = origin.below(dy);
                if (canSpreadFrom(level, down)) {
                    found = down;
                    break;
                }
            }
            if (found == null) {
                return false;
            }
            origin = found;
        }

        Random random = context.random();
        SculkSpreader spreader = SculkSpreader.createWorldGenSpreader();

        int chargeCount = 10;
        int amountPerCharge = 32;
        int spreadAttempts = 64;
        int spreadRounds = 1;
        int growthRounds = 1;
        float catalystChance = 0.04F;

        // Seed sculk carpet directly under origin if replaceable so Deep Dark & Ancient City floors are richly carpeted
        BlockPos seedBelow = origin.below();
        if (level.getBlockState(seedBelow).is(fr.frostbreker.wildupdate.init.ModTags.Blocks.SCULK_REPLACEABLE_WORLD_GEN)) {
            level.setBlock(seedBelow, ModBlocks.SCULK.get().defaultBlockState(), 3);
        }

        int totalRounds = spreadRounds + growthRounds;
        for (int round = 0; round < totalRounds; round++) {
            for (int c = 0; c < chargeCount; c++) {
                spreader.addCursors(origin, amountPerCharge);
            }
            boolean spreadVeins = round < spreadRounds;
            for (int step = 0; step < spreadAttempts; step++) {
                spreader.updateCursors(level, origin, random, spreadVeins);
            }
            spreader.clear();
        }

        BlockPos below = origin.below();
        if (random.nextFloat() <= catalystChance
                && level.getBlockState(below).isCollisionShapeFullBlock(level, below)
                && !hasNearbySculkGrowth(level, origin, 7)) {
            level.setBlock(origin, ModBlocks.SCULK_CATALYST.get().defaultBlockState(), 3);
        }

        int extra = extraRareGrowthsMax > extraRareGrowthsMin
                ? extraRareGrowthsMin + random.nextInt(extraRareGrowthsMax - extraRareGrowthsMin + 1)
                : extraRareGrowthsMin;
        for (int i = 0; i < extra; i++) {
            if (random.nextFloat() > 0.15F) continue;
            BlockPos pos = origin.offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
            if (level.getBlockState(pos).isAir()
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    && !hasNearbySculkGrowth(level, pos, 7)) {
                level.setBlock(pos, ModBlocks.SCULK_SHRIEKER.get().defaultBlockState()
                        .setValue(SculkShriekerBlock.CAN_SUMMON, true), 3);
            }
        }
        return true;
    }

    private static boolean hasNearbySculkGrowth(LevelAccessor level, BlockPos center, int radius) {
        for (BlockPos check : BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 2, radius))) {
            BlockState s = level.getBlockState(check);
            if (s.is(Blocks.SCULK_SENSOR) || s.is(ModBlocks.SCULK_SHRIEKER.get()) || s.is(ModBlocks.SCULK_CATALYST.get())) {
                return true;
            }
        }
        return false;
    }

    private static boolean canSpreadFrom(LevelAccessor level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SculkBehaviour) {
            return true;
        }
        if (!state.isAir() && (!state.is(Blocks.WATER) || !state.getFluidState().is(Fluids.WATER))) {
            return false;
        }
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = pos.relative(dir);
            if (level.getBlockState(neighbor).isFaceSturdy(level, neighbor, dir.getOpposite())) {
                return true;
            }
        }
        return false;
    }
}
