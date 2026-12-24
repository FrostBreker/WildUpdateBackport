package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunk;
import net.minecraft.world.gen.ChunkGenerator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {
    /** The noise generator gives the world seed here. */
    @Shadow @Final private long strongholdSeed;

    @Inject(method = "createBiomes", at = @At("TAIL"))
    private void wildupdate$deepDark(Registry<Biome> registry, IChunk chunk, CallbackInfo ci) {
        if (DeepDarkZone.isOverworld((ChunkGenerator) (Object) this)) {
            DeepDarkZone.fill(this.strongholdSeed, registry, chunk);
        }
    }
}
