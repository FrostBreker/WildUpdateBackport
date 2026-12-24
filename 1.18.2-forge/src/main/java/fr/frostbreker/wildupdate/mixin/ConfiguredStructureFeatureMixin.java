package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.world.structure.AncientCityStructure;
import net.minecraft.world.level.levelgen.feature.ConfiguredStructureFeature;
import net.minecraft.world.level.levelgen.feature.StructureFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chunks at the edge of an Ancient City must know about it too, since their terrain is reshaped. */
@Mixin(ConfiguredStructureFeature.class)
public abstract class ConfiguredStructureFeatureMixin {
    @Shadow
    @Final
    public StructureFeature<?> feature;

    @Inject(method = "adjustBoundingBox", at = @At("HEAD"), cancellable = true)
    private void wildupdate$addTerrainMargin(BoundingBox box, CallbackInfoReturnable<BoundingBox> cir) {
        if (this.feature instanceof AncientCityStructure) {
            cir.setReturnValue(box.inflatedBy(AncientCityStructure.TERRAIN_MARGIN));
        }
    }
}
