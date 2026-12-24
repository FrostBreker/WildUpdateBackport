package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEntity.class)
public abstract class MobEntityVibrationMixin {
    @Inject(method = "interact", at = @At("RETURN"))
    private void wildupdate$interact(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResultType> cir) {
        MobEntity self = (MobEntity) (Object) this;
        if (cir.getReturnValue().consumesAction() && self.level instanceof ServerWorld) {
            Vibrations.post((ServerWorld) self.level, WildGameEvents.ENTITY_INTERACT, self.blockPosition(), player, null);
        }
    }
}
