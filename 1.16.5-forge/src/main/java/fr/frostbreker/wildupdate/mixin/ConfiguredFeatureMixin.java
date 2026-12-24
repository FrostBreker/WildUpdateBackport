package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.world.DeepDarkZone;
import java.util.Random;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.LakesFeature;
import net.minecraft.world.gen.feature.SpringFeature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Deep Dark of 1.19 has no springs and no lakes. In 1.16.5 the biome of the surface places them down there. */
@Mixin(ConfiguredFeature.class)
public abstract class ConfiguredFeatureMixin {
    @Shadow @Final public Feature<?> feature;

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void wildupdate$keepDry(ISeedReader level, ChunkGenerator generator, Random random, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if ((this.feature instanceof SpringFeature || this.feature instanceof LakesFeature) && DeepDarkZone.isAroundDeepDark(level, pos)) {
            cir.setReturnValue(false);
        }
    }
}
