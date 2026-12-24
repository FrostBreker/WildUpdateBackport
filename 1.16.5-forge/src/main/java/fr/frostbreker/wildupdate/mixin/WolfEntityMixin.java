package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WolfEntity.class)
public abstract class WolfEntityMixin {
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/passive/WolfEntity;playSound(Lnet/minecraft/util/SoundEvent;FF)V"))
    private void wildupdate$shake(CallbackInfo ci) {
        WolfEntity self = (WolfEntity) (Object) this;
        if (self.level instanceof ServerWorld) {
            Vibrations.post((ServerWorld) self.level, WildGameEvents.ENTITY_SHAKE, self.blockPosition(), self, null);
        }
    }
}
