package fr.frostbreker.wildupdate.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Darkness effect (vanilla 1.19 color 2696993 = 0x292721).
 * Client-side 22-tick factor interpolation, fog, and lightmap pulsing are handled by DarknessClientHandler.
 */
public class DarknessMobEffect extends MobEffect {
    public DarknessMobEffect() {
        super(MobEffectCategory.HARMFUL, 2696993);
    }
}
