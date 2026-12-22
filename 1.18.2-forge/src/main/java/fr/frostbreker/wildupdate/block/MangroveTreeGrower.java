package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.world.ModConfiguredFeatures;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * Mangrove tree grower (85% tall_mangrove, 15% mangrove).
 */
public class MangroveTreeGrower extends AbstractTreeGrower {
    private final float tallProbability;

    public MangroveTreeGrower(float tallProbability) {
        this.tallProbability = tallProbability;
    }

    @Nullable
    @Override
    protected Holder<? extends ConfiguredFeature<?, ?>> getConfiguredFeature(Random random, boolean hasFlowers) {
        if (random.nextFloat() < this.tallProbability) {
            return ModConfiguredFeatures.TALL_MANGROVE.getHolder().orElse(null);
        }
        return ModConfiguredFeatures.MANGROVE.getHolder().orElse(null);
    }
}
