package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.GameEventTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/** Remembers who made the vibration that is on its way: in 1.19 the sensor passes it on to shriekers and wardens. */
@Mixin(VibrationListener.class)
public abstract class VibrationListenerMixin {
    @Unique
    @Nullable
    private Entity wildupdate$cause;

    @Inject(method = "handleGameEvent", at = @At("RETURN"))
    private void wildupdate$rememberCause(Level level, GameEvent event, @Nullable Entity cause, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            this.wildupdate$cause = cause;
        } else if (cause instanceof ServerPlayer player && !player.isSpectator() && player.isSteppingCarefully()
                && event.is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING)) {
            ModCriteriaTriggers.AVOID_VIBRATION.trigger(player);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void wildupdate$beforeSignal(Level level, CallbackInfo ci) {
        Vibrations.setSensorCause(this.wildupdate$cause);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void wildupdate$afterSignal(Level level, CallbackInfo ci) {
        Vibrations.setSensorCause(null);
    }
}
