package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.entity.monster.RavagerEntity;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RavagerEntity.class)
public abstract class RavagerEntityMixin {
    @Inject(method = "roar", at = @At("TAIL"))
    private void wildupdate$roar(CallbackInfo ci) {
        RavagerEntity self = (RavagerEntity) (Object) this;
        if (self.isAlive() && self.level instanceof ServerWorld) {
            Vibrations.post((ServerWorld) self.level, WildGameEvents.ENTITY_ROAR, self.blockPosition(), self, null);
        }
    }
}
