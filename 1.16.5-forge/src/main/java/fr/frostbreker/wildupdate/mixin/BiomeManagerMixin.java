package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeManager;
import net.minecraft.world.biome.FuzzedBiomeMagnifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The overworld only reads the biomes at y 0. This returns the Deep Dark for the positions that are in it. */
@Mixin(BiomeManager.class)
public abstract class BiomeManagerMixin {
    @Shadow @Final private BiomeManager.IBiomeReader noiseBiomeSource;
    @Shadow @Final private long biomeZoomSeed;

    @Inject(method = "getBiome", at = @At("HEAD"), cancellable = true)
    private void wildupdate$deepDark(BlockPos pos, CallbackInfoReturnable<Biome> cir) {
        int y = pos.getY();
        if (y < DeepDarkZone.MIN_Y || y > DeepDarkZone.MAX_Y) {
            return;
        }
        Biome biome = FuzzedBiomeMagnifier.INSTANCE.getBiome(this.biomeZoomSeed, pos.getX(), y, pos.getZ(), this.noiseBiomeSource);
        if (DeepDarkZone.isCaveBiome(biome)) {
            cir.setReturnValue(biome);
        }
    }
}
