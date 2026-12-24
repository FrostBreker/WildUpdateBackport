package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.wildupdate.block.BlockSculkVein;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import fr.frostbreker.wildupdate.world.GenWorld;
import java.util.Collection;
import java.util.Random;
import javax.annotation.Nullable;

public interface SculkBehaviour {
    SculkBehaviour DEFAULT = new SculkBehaviour() {
        @Override
        public boolean attemptSpreadVein(GenWorld level, BlockPos pos, IBlockState state, @Nullable Collection<EnumFacing> facings, boolean markForPostprocessing) {
            if (facings == null) {
                return BlockSculkVein.spreadInSameSpace(level, pos, state, markForPostprocessing);
            }
            if (!facings.isEmpty()) {
                return (GenWorld.isAir(state) || GenWorld.isWaterSource(state)) && BlockSculkVein.regrow(level, pos, state, facings);
            }
            return BlockSculkVein.spreadAll(level, pos, state, markForPostprocessing);
        }

        @Override
        public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, GenWorld level, BlockPos originPos, Random random, SculkSpreader spreader, boolean spreadVeins) {
            return cursor.getDecayDelay() > 0 ? cursor.getCharge() : 0;
        }

        @Override
        public int updateDecayDelay(int currentDelay) {
            return Math.max(currentDelay - 1, 0);
        }
    };

    default byte getSculkSpreadDelay() {
        return 1;
    }

    default void onDischarged(GenWorld level, IBlockState state, BlockPos pos, Random random) {
    }

    default boolean attemptSpreadVein(GenWorld level, BlockPos pos, IBlockState state, @Nullable Collection<EnumFacing> facings, boolean markForPostprocessing) {
        return BlockSculkVein.spreadAll(level, pos, state, markForPostprocessing);
    }

    default boolean canChangeBlockStateOnSpread() {
        return true;
    }

    default int updateDecayDelay(int currentDelay) {
        return 1;
    }

    int attemptUseCharge(SculkSpreader.ChargeCursor cursor, GenWorld level, BlockPos originPos, Random random, SculkSpreader spreader, boolean spreadVeins);
}
