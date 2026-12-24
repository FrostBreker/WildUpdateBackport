package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.world.DeepDarkAquifer;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NoiseChunk.class)
public abstract class NoiseChunkMixin {
    @Shadow
    @Final
    private Aquifer aquifer;

    @Shadow
    protected abstract DensityFunction wrap(DensityFunction function);

    @Inject(method = "<init>", at = @At("RETURN"))
    private void wildupdate$giveClimateToAquifer(int cellCountXZ, int cellCountY, int cellNoiseMinY, NoiseRouter router, int x, int z,
                                                 DensityFunctions.BeardifierOrMarker beardifier, NoiseGeneratorSettings settings,
                                                 Aquifer.FluidPicker fluids, Blender blender, CallbackInfo ci) {
        if (this.aquifer instanceof DeepDarkAquifer aquifer && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_DEEP_DARK)) {
            aquifer.wildupdate$setClimate(router.erosion().mapAll(this::wrap), router.depth().mapAll(this::wrap));
        }
    }
}
