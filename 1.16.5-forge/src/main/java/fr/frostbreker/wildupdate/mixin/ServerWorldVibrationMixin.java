package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.sculk.WorldVibrations;
import net.minecraft.entity.Entity;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerWorld.class)
public abstract class ServerWorldVibrationMixin {
    @Inject(method = "addFreshEntity", at = @At("RETURN"))
    private void wildupdate$entityAdded(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            WorldVibrations.onEntityAdded((ServerWorld) (Object) this, entity);
        }
    }
}
