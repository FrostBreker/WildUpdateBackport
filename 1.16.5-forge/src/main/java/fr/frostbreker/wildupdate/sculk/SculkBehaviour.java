package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.wildupdate.block.SculkVeinBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorld;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Random;

public interface SculkBehaviour {
    SculkBehaviour DEFAULT = new SculkBehaviour() {
        @Override
        public boolean attemptSpreadVein(IWorld level, BlockPos pos, BlockState state, @Nullable Collection<Direction> facings, boolean markForPostprocessing) {
            if (facings == null) {
                if (state.isAir() || state.is(Blocks.WATER)) {
                    return SculkVeinBlock.regrow(level, pos, state, java.util.Arrays.asList(Direction.values()));
                }
                return SculkVeinBlock.spreadVeinsFromPosition(level, pos, state);
            }
            if (!facings.isEmpty()) {
                return (state.isAir() || state.is(Blocks.WATER)) && SculkVeinBlock.regrow(level, pos, state, facings);
            }
            return false;
        }

        @Override
        public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, IWorld level, BlockPos originPos, Random random, SculkSpreader spreader, boolean spreadVeins) {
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

    default void onDischarged(IWorld level, BlockState state, BlockPos pos, Random random) {
    }

    default boolean attemptSpreadVein(IWorld level, BlockPos pos, BlockState state, @Nullable Collection<Direction> facings, boolean markForPostprocessing) {
        return SculkVeinBlock.spreadVeinsFromPosition(level, pos, state);
    }

    default boolean canChangeBlockStateOnSpread() {
        return true;
    }

    default int updateDecayDelay(int currentDelay) {
        return 1;
    }

    int attemptUseCharge(SculkSpreader.ChargeCursor cursor, IWorld level, BlockPos originPos, Random random, SculkSpreader spreader, boolean spreadVeins);
}
