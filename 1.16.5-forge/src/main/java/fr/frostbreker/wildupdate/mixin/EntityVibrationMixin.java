package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Steps, strokes, wing beats, landings and splashes: the vibrations of an entity that moves. */
@Mixin(Entity.class)
public abstract class EntityVibrationMixin {
    @Shadow
    public World level;

    @Unique
    private void wildupdate$vibrate(WildGameEvent event, BlockState state) {
        if (this.level instanceof ServerWorld) {
            Entity self = (Entity) (Object) this;
            Vibrations.post((ServerWorld) this.level, event, self.blockPosition(), self, state);
        }
    }

    @Inject(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;playStepSound(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;)V"))
    private void wildupdate$step(MoverType type, Vector3d movement, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        this.wildupdate$vibrate(WildGameEvents.STEP, this.level.getBlockState(self.blockPosition().below()));
    }

    @Inject(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;playSwimSound(F)V"))
    private void wildupdate$swim(MoverType type, Vector3d movement, CallbackInfo ci) {
        this.wildupdate$vibrate(WildGameEvents.SWIM, null);
    }

    @Inject(method = "checkFallDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;fallOn(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/entity/Entity;F)V"))
    private void wildupdate$land(double motionY, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci) {
        this.wildupdate$vibrate(WildGameEvents.HIT_GROUND, state);
    }

    @Inject(method = "doWaterSplashEffect", at = @At("TAIL"))
    private void wildupdate$splash(CallbackInfo ci) {
        this.wildupdate$vibrate(WildGameEvents.SPLASH, null);
    }
}
