package fr.frostbreker.wildupdate.mixin;

import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Raises 1.18.2's hardcoded 80-block JigsawPlacement maxDistanceFromCenter to 116
 * so Ancient Cities generate at their full vanilla 1.19 size.
 */
@Mixin(JigsawPlacement.class)
public abstract class JigsawPlacementMixin {
    @ModifyConstant(
            method = "lambda$addPieces$0",
            constant = @Constant(intValue = 80),
            require = 0
    )
    private static int wildupdate$expandMaxDistance(int original) {
        return 116;
    }
}
