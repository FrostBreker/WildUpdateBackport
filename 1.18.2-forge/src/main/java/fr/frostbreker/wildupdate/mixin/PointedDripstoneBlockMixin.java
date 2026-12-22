package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Converts mud above a stalactite-bearing block into clay on dripstone random tick,
 * matching vanilla 1.19 PointedDripstoneBlock.maybeTransferFluid (probability 0.17578125F).
 */
@Mixin(PointedDripstoneBlock.class)
public abstract class PointedDripstoneBlockMixin {
    private static final float MUD_TO_CLAY_CHANCE = 0.17578125F;

    @Inject(method = "maybeFillCauldron", at = @At("HEAD"))
    private static void wildupdate$dryMudToClay(BlockState state, ServerLevel level, BlockPos pos, float randChance, CallbackInfo ci) {
        if (randChance > MUD_TO_CLAY_CHANCE) {
            return;
        }
        // Only stalactite tips (hanging down) transfer fluid
        if (state.getValue(PointedDripstoneBlock.TIP_DIRECTION) != net.minecraft.core.Direction.DOWN) {
            return;
        }
        // Walk up to the stalactite root block (max 11 blocks as in vanilla)
        BlockPos.MutableBlockPos cursor = pos.mutable();
        for (int i = 0; i < 11; i++) {
            cursor.move(0, 1, 0);
            BlockState above = level.getBlockState(cursor);
            if (!above.is(Blocks.POINTED_DRIPSTONE)) {
                // cursor is now the supporting block; check the block directly above it
                BlockPos mudPos = cursor.above();
                if (level.getBlockState(mudPos).is(ModBlocks.MUD.get())) {
                    level.setBlockAndUpdate(mudPos, Blocks.CLAY.defaultBlockState());
                    level.levelEvent(1504, pos, 0);
                }
                return;
            }
        }
    }
}
