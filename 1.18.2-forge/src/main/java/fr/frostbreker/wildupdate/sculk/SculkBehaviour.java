package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.wildupdate.block.SculkVeinBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Random;

public interface SculkBehaviour {
    SculkBehaviour DEFAULT = new SculkBehaviour() {
        @Override
        public boolean attemptSpreadVein(LevelAccessor level, BlockPos pos, BlockState state, @Nullable Collection<Direction> facings, boolean markForPostprocessing) {
            if (facings == null) {
                return SculkVeinBlock.spreadInSameSpace(level, pos, state, markForPostprocessing);
            }
            if (!facings.isEmpty()) {
                return (state.isAir() || state.getFluidState().is(Fluids.WATER)) && SculkVeinBlock.regrow(level, pos, state, facings);
            }
            return SculkVeinBlock.spreadAll(level, pos, state, markForPostprocessing);
        }

        @Override
        public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, LevelAccessor level, BlockPos originPos, Random random, SculkSpreader spreader, boolean spreadVeins) {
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

    default void onDischarged(LevelAccessor level, BlockState state, BlockPos pos, Random random) {
    }

    default boolean attemptSpreadVein(LevelAccessor level, BlockPos pos, BlockState state, @Nullable Collection<Direction> facings, boolean markForPostprocessing) {
        return SculkVeinBlock.spreadAll(level, pos, state, markForPostprocessing);
    }

    default boolean canChangeBlockStateOnSpread() {
        return true;
    }

    default int updateDecayDelay(int currentDelay) {
        return 1;
    }

    int attemptUseCharge(SculkSpreader.ChargeCursor cursor, LevelAccessor level, BlockPos originPos, Random random, SculkSpreader spreader, boolean spreadVeins);
}
