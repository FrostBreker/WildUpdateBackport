package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.world.structure.AncientCityStructure;
import net.minecraft.world.gen.feature.jigsaw.JigsawManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Raises the hardcoded distance of 80 blocks from the centre to 116 for Ancient Cities, and only for them. */
@Mixin(JigsawManager.class)
public abstract class JigsawManagerMixin {
    @ModifyConstant(method = "addPieces", constant = @Constant(intValue = 80))
    private static int wildupdate$widenAncientCity(int distance) {
        return AncientCityStructure.isAssembling() ? AncientCityStructure.MAX_DISTANCE_FROM_CENTER : distance;
    }

    @ModifyConstant(method = "addPieces", constant = @Constant(doubleValue = 80.0D), require = 0)
    private static double wildupdate$widenAncientCity(double distance) {
        return AncientCityStructure.isAssembling() ? AncientCityStructure.MAX_DISTANCE_FROM_CENTER : distance;
    }
}
