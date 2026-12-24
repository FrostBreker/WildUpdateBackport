package fr.frostbreker.wildupdate.world.feature;

import net.minecraft.world.gen.ChunkGenerator;
import com.mojang.serialization.Codec;
import fr.frostbreker.wildupdate.block.SculkShriekerBlock;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.sculk.SculkBehaviour;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.IWorld;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import java.util.Random;

public class SculkPatchFeature extends Feature<NoFeatureConfig> {
    private static final int CHARGE_COUNT = 10;
    private static final int AMOUNT_PER_CHARGE = 32;
    private static final int SPREAD_ATTEMPTS = 64;
    private static final float CATALYST_CHANCE = 0.5F;

    private final int extraRareGrowthsMin;
    private final int extraRareGrowthsMax;

    public SculkPatchFeature(Codec<NoFeatureConfig> codec, int extraRareGrowthsMin, int extraRareGrowthsMax) {
        super(codec);
        this.extraRareGrowthsMin = extraRareGrowthsMin;
        this.extraRareGrowthsMax = extraRareGrowthsMax;
    }

    @Override
    public boolean place(ISeedReader level, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        return grow(level, random, origin, this.extraRareGrowthsMin, this.extraRareGrowthsMax);
    }

    static boolean grow(ISeedReader level, Random random, BlockPos origin, int shriekersMin, int shriekersMax) {
        if (!canSpreadFrom(level, origin)) {
            return false;
        }

        SculkSpreader spreader = SculkSpreader.createWorldGenSpreader();
        for (int charge = 0; charge < CHARGE_COUNT; charge++) {
            spreader.addCursors(origin, AMOUNT_PER_CHARGE);
        }
        for (int attempt = 0; attempt < SPREAD_ATTEMPTS; attempt++) {
            spreader.updateCursors(level, origin, random, true);
        }
        spreader.clear();

        BlockPos below = origin.below();
        if (random.nextFloat() <= CATALYST_CHANCE && level.getBlockState(below).isCollisionShapeFullBlock(level, below)) {
            level.setBlock(origin, ModBlocks.SCULK_CATALYST.get().defaultBlockState(), 3);
        }

        int shriekers = shriekersMin + random.nextInt(shriekersMax - shriekersMin + 1);
        for (int i = 0; i < shriekers; i++) {
            BlockPos pos = origin.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            if (level.getBlockState(pos).isAir()
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                level.setBlock(pos, ModBlocks.SCULK_SHRIEKER.get().defaultBlockState()
                        .setValue(SculkShriekerBlock.CAN_SUMMON, true), 3);
            }
        }
        return true;
    }

    private static boolean canSpreadFrom(IWorld level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SculkBehaviour) {
            return true;
        }
        if (!state.isAir() && (!state.is(Blocks.WATER) || state.getFluidState().getType() != Fluids.WATER)) {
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
