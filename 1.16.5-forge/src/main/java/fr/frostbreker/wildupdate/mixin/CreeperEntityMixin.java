package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.entity.monster.CreeperEntity;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreeperEntity.class)
public abstract class CreeperEntityMixin {
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/monster/CreeperEntity;playSound(Lnet/minecraft/util/SoundEvent;FF)V"))
    private void wildupdate$primeFuse(CallbackInfo ci) {
        CreeperEntity self = (CreeperEntity) (Object) this;
        if (self.level instanceof ServerWorld) {
            Vibrations.post((ServerWorld) self.level, WildGameEvents.PRIME_FUSE, self.blockPosition(), self, null);
        }
    }
}
