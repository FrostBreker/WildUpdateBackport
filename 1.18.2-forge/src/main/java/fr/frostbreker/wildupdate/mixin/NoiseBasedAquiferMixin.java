package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.world.DeepDarkAquifer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import javax.annotation.Nullable;

/** 1.19: no underground water or lava where the Deep Dark can be, so that Ancient Cities are never flooded. */
@Mixin(Aquifer.NoiseBasedAquifer.class)
public abstract class NoiseBasedAquiferMixin implements DeepDarkAquifer {
    @Unique
    private static final double wildupdate$MAX_EROSION = -0.225D;
    @Unique
    private static final double wildupdate$MIN_DEPTH = 0.9D;

    @Unique
    @Nullable
    private DensityFunction wildupdate$erosion;
    @Unique
    @Nullable
    private DensityFunction wildupdate$depth;

    @Override
    public void wildupdate$setClimate(DensityFunction erosion, DensityFunction depth) {
        this.wildupdate$erosion = erosion;
        this.wildupdate$depth = depth;
    }

    /** The clamped value says how flooded the place is: -1 is always dry. */
    @Redirect(method = "computeFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(DDD)D"))
    private double wildupdate$dryDeepDark(double floodedness, double min, double max, int x, int y, int z) {
        if (this.wildupdate$erosion != null && this.wildupdate$depth != null) {
            DensityFunction.SinglePointContext place = new DensityFunction.SinglePointContext(x, y, z);
            if (this.wildupdate$erosion.compute(place) < wildupdate$MAX_EROSION && this.wildupdate$depth.compute(place) > wildupdate$MIN_DEPTH) {
                return -1.0D;
            }
        }
        return Mth.clamp(floodedness, min, max);
    }
}
