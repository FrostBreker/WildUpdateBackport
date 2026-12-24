package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The locatebiome command also finds the Deep Dark. */
@Mixin(ServerWorld.class)
public abstract class ServerWorldLocateMixin {
    @Inject(method = "findNearestBiome", at = @At("HEAD"), cancellable = true)
    private void wildupdate$locateDeepDark(Biome biome, BlockPos from, int radius, int step, CallbackInfoReturnable<BlockPos> cir) {
        if (!DeepDarkZone.DEEP_DARK.equals(biome.getRegistryName())) {
            return;
        }
        ServerWorld world = (ServerWorld) (Object) this;
        ChunkGenerator generator = world.getChunkSource().getGenerator();
        cir.setReturnValue(DeepDarkZone.isOverworld(generator)
                ? DeepDarkZone.locate(world.getSeed(), generator.getBiomeSource(), from, Math.min(radius, 6400)) : null);
    }
}
