package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.world.biome.ModBiomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prepends Mangrove Swamp mud surface rules and swamp water puddle rule (Y 60..63)
 * onto Overworld NoiseGeneratorSettings#surfaceRule() after mod blocks are registered.
 */
@Mixin(NoiseGeneratorSettings.class)
public abstract class SurfaceRuleDataMixin {
    @Shadow
    public abstract BlockState defaultBlock();

    @Inject(method = "surfaceRule", at = @At("RETURN"), cancellable = true)
    private void wildupdate$addMangroveSurfaceRules(CallbackInfoReturnable<SurfaceRules.RuleSource> cir) {
        if (!ModBlocks.MUD.isPresent() || !this.defaultBlock().is(Blocks.STONE)) {
            return;
        }
        SurfaceRules.RuleSource mudState = SurfaceRules.state(ModBlocks.MUD.get().defaultBlockState());
        SurfaceRules.RuleSource waterState = SurfaceRules.state(Blocks.WATER.defaultBlockState());

        SurfaceRules.RuleSource mangrovePuddles = SurfaceRules.ifTrue(
                SurfaceRules.ON_FLOOR,
                SurfaceRules.ifTrue(
                        SurfaceRules.isBiome(ModBiomes.MANGROVE_SWAMP_KEY),
                        SurfaceRules.ifTrue(
                                SurfaceRules.yBlockCheck(VerticalAnchor.absolute(60), 0),
                                SurfaceRules.ifTrue(
                                        SurfaceRules.not(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(63), 0)),
                                        SurfaceRules.ifTrue(
                                                SurfaceRules.noiseCondition(Noises.SWAMP, 0.0D),
                                                waterState
                                        )
                                )
                        )
                )
        );

        SurfaceRules.RuleSource mangroveMud = SurfaceRules.ifTrue(
                SurfaceRules.isBiome(ModBiomes.MANGROVE_SWAMP_KEY),
                SurfaceRules.ifTrue(
                        SurfaceRules.abovePreliminarySurface(),
                        SurfaceRules.ifTrue(
                                SurfaceRules.UNDER_FLOOR,
                                mudState
                        )
                )
        );

        cir.setReturnValue(SurfaceRules.sequence(mangrovePuddles, mangroveMud, cir.getReturnValue()));
    }
}
