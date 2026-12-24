package fr.frostbreker.wildupdate.world.feature;

import fr.frostbreker.wildupdate.block.BlockSculkShrieker;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.sculk.SculkBehaviour;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import fr.frostbreker.wildupdate.world.GenWorld;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

import java.util.Random;

/** The sculk that covers the caves of the Deep Dark. */
public final class SculkPatch {
    private static final int CHARGE_COUNT = 10;
    private static final int AMOUNT_PER_CHARGE = 32;
    private static final int SPREAD_ATTEMPTS = 64;
    private static final float CATALYST_CHANCE = 0.5F;

    private SculkPatch() {
    }

    public static boolean grow(GenWorld level, Random random, BlockPos origin, int shriekersMin, int shriekersMax) {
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
        if (random.nextFloat() <= CATALYST_CHANCE && level.getBlockState(origin.down()).isFullCube()) {
            level.setBlockState(origin, ModBlocks.SCULK_CATALYST.getDefaultState(), 3);
        }
        int shriekers = shriekersMin + random.nextInt(shriekersMax - shriekersMin + 1);
        for (int i = 0; i < shriekers; i++) {
            BlockPos pos = origin.add(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            if (level.isAir(pos) && level.isFaceSturdy(pos.down(), EnumFacing.UP)) {
                level.setBlockState(pos, ModBlocks.SCULK_SHRIEKER.getDefaultState().withProperty(BlockSculkShrieker.CAN_SUMMON, true), 3);
            }
        }
        return true;
    }

    private static boolean canSpreadFrom(GenWorld level, BlockPos pos) {
        IBlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SculkBehaviour) {
            return true;
        }
        if (!GenWorld.isAir(state) && !GenWorld.isWaterSource(state)) {
            return false;
        }
        for (EnumFacing side : EnumFacing.values()) {
            if (level.isFaceSturdy(pos.offset(side), side.getOpposite())) {
                return true;
            }
        }
        return false;
    }
}
