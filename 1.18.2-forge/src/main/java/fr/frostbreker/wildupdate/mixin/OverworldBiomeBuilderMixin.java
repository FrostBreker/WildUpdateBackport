package fr.frostbreker.wildupdate.mixin;

import com.mojang.datafixers.util.Pair;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.world.biome.ModBiomes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * Injects Deep Dark into underground biomes (erosion [-1.0, -0.375], depth 1.1)
 * and splits Swamp into Swamp (temp 1..2) + Mangrove Swamp (temp 3..4), matching vanilla 1.19.
 */
@Mixin(OverworldBiomeBuilder.class)
public abstract class OverworldBiomeBuilderMixin {
    @Shadow
    @Final
    private Climate.Parameter FULL_RANGE;

    @Shadow
    @Final
    private Climate.Parameter[] temperatures;

    @Shadow
    @Final
    private Climate.Parameter[] erosions;

    @Shadow
    protected abstract void addSurfaceBiome(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer,
                                            Climate.Parameter temp, Climate.Parameter humidity,
                                            Climate.Parameter continentalness, Climate.Parameter erosion,
                                            Climate.Parameter weirdness, float offset, ResourceKey<Biome> biome);

    @Inject(method = "addUndergroundBiomes", at = @At("TAIL"))
    private void wildupdate$addDeepDark(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer, CallbackInfo ci) {
        if (!BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_DEEP_DARK)) {
            return;
        }
        Climate.ParameterPoint deepDarkPoint = Climate.parameters(
                this.FULL_RANGE,
                this.FULL_RANGE,
                this.FULL_RANGE,
                Climate.Parameter.span(this.erosions[0], this.erosions[1]),
                Climate.Parameter.span(0.8F, 1.5F),
                this.FULL_RANGE,
                0.0F
        );
        consumer.accept(Pair.of(deepDarkPoint, ModBiomes.DEEP_DARK_KEY));
    }

    @Redirect(
            method = {"addMidSlice", "addLowSlice", "addValleys"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/OverworldBiomeBuilder;addSurfaceBiome(Ljava/util/function/Consumer;Lnet/minecraft/world/level/biome/Climate$Parameter;Lnet/minecraft/world/level/biome/Climate$Parameter;Lnet/minecraft/world/level/biome/Climate$Parameter;Lnet/minecraft/world/level/biome/Climate$Parameter;Lnet/minecraft/world/level/biome/Climate$Parameter;FLnet/minecraft/resources/ResourceKey;)V"
            )
    )
    private void wildupdate$splitSwampAndMangrove(
            OverworldBiomeBuilder instance,
            Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer,
            Climate.Parameter temp, Climate.Parameter humidity,
            Climate.Parameter continentalness, Climate.Parameter erosion,
            Climate.Parameter weirdness, float offset, ResourceKey<Biome> biome) {
        if (Biomes.SWAMP.equals(biome) && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_MANGROVE_SWAMP)) {
            this.addSurfaceBiome(consumer, Climate.Parameter.span(this.temperatures[1], this.temperatures[2]),
                    humidity, continentalness, erosion, weirdness, offset, Biomes.SWAMP);
            this.addSurfaceBiome(consumer, Climate.Parameter.span(this.temperatures[3], this.temperatures[4]),
                    humidity, continentalness, erosion, weirdness, offset, ModBiomes.MANGROVE_SWAMP_KEY);
        } else {
            this.addSurfaceBiome(consumer, temp, humidity, continentalness, erosion, weirdness, offset, biome);
        }
    }
}
