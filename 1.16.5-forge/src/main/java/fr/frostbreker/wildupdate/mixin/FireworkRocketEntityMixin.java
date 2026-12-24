package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketEntityMixin {
    @Inject(method = "explode", at = @At("HEAD"))
    private void wildupdate$explode(CallbackInfo ci) {
        FireworkRocketEntity self = (FireworkRocketEntity) (Object) this;
        if (self.level instanceof ServerWorld) {
            Vibrations.post((ServerWorld) self.level, WildGameEvents.EXPLODE, self.blockPosition(), self.getOwner(), null);
        }
    }
}
