package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.world.structure.AncientCityTerrain;
import net.minecraft.world.level.StructureFeatureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/** Adds the 1.19 "beard_box" terrain adaptation, which hollows out the cave of an Ancient City. */
@Mixin(Beardifier.class)
public abstract class BeardifierMixin {
    @Unique
    @Nullable
    private AncientCityTerrain wildupdate$cityTerrain;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void wildupdate$findCity(StructureFeatureManager structures, ChunkAccess chunk, CallbackInfo ci) {
        this.wildupdate$cityTerrain = AncientCityTerrain.of(structures, chunk);
    }

    @Inject(method = "compute", at = @At("RETURN"), cancellable = true)
    private void wildupdate$addCity(DensityFunction.FunctionContext context, CallbackInfoReturnable<Double> cir) {
        if (this.wildupdate$cityTerrain != null) {
            cir.setReturnValue(cir.getReturnValueD()
                    + this.wildupdate$cityTerrain.density(context.blockX(), context.blockY(), context.blockZ()));
        }
    }
}
