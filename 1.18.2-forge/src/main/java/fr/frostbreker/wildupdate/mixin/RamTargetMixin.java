package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.entity.GoatHorns;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.init.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.RamTarget;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

/** A goat that rams a block of #minecraft:snaps_goat_horn instead of its target loses a horn, as in 1.19. */
@Mixin(RamTarget.class)
public abstract class RamTargetMixin<E extends PathfinderMob> {
    @Shadow
    @Final
    private Function<E, SoundEvent> getImpactSound;

    @Shadow
    protected abstract void finishRam(ServerLevel level, E mob);

    /** The first memory read of the tick comes when no entity was hit. */
    @Inject(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/PathfinderMob;J)V", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/Brain;getMemory(Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;)Ljava/util/Optional;", ordinal = 0))
    private void wildupdate$checkHornSnap(ServerLevel level, E mob, long gameTime, CallbackInfo ci) {
        if (!(mob instanceof Goat goat)) {
            return;
        }
        BlockPos front = new BlockPos(goat.position().add(goat.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D).normalize()));
        if (!level.getBlockState(front).is(ModTags.Blocks.SNAPS_GOAT_HORN) && !level.getBlockState(front.above()).is(ModTags.Blocks.SNAPS_GOAT_HORN)) {
            return;
        }
        level.playSound(null, goat, this.getImpactSound.apply(mob), SoundSource.HOSTILE, 1.0F, 1.0F);
        if (GoatHorns.drop(goat)) {
            SoundEvent breakSound = goat.isScreamingGoat()
                    ? ModSounds.GOAT_SCREAMING_HORN_BREAK.get()
                    : ModSounds.GOAT_HORN_BREAK.get();
            level.playSound(null, goat, breakSound, SoundSource.HOSTILE, 1.0F, 1.0F);
        }
        this.finishRam(level, mob);
        ci.cancel();
    }
}
