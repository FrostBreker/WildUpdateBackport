package fr.frostbreker.wildupdate.world;

import net.minecraft.world.level.levelgen.DensityFunction;

/** Implemented by the aquifer: it needs the climate of the terrain to keep the Deep Dark dry, as in 1.19. */
public interface DeepDarkAquifer {
    void wildupdate$setClimate(DensityFunction erosion, DensityFunction depth);
}
