package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.world.structure.AncientCityStructure;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Raises 1.18.2's hardcoded distance of 80 blocks from the centre to 116 for Ancient Cities, and only for them.
 * The mapped and the production name of the lambda are both given: the annotation processor does not remap it.
 */
@Mixin(JigsawPlacement.class)
public abstract class JigsawPlacementMixin {
    @ModifyConstant(method = {"lambda$addPieces$0", "m_210268_"}, constant = @Constant(intValue = 80), remap = false)
    private static int wildupdate$widenAncientCity(int distance) {
        return AncientCityStructure.isAssembling() ? AncientCityStructure.MAX_DISTANCE_FROM_CENTER : distance;
    }
}
