package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.wildupdate.sculk.WorldVibrations;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public abstract class WorldVibrationMixin {
    /** Added by Forge: every block that changes in the world comes here with its former state. */
    @Inject(method = "markAndNotifyBlock", at = @At("TAIL"), remap = false)
    private void wildupdate$blockChanged(BlockPos pos, Chunk chunk, BlockState before, BlockState after, int flags, int depth, CallbackInfo ci) {
        if ((Object) this instanceof ServerWorld) {
            WorldVibrations.onBlockChanged((ServerWorld) (Object) this, pos, before, after);
        }
    }

    /** After the "air" check. */
    @Inject(method = "destroyBlock(Lnet/minecraft/util/math/BlockPos;ZLnet/minecraft/entity/Entity;I)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getFluidState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/fluid/FluidState;"))
    private void wildupdate$blockDestroyed(BlockPos pos, boolean drop, Entity cause, int depth, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerWorld) {
            ServerWorld level = (ServerWorld) (Object) this;
            Vibrations.post(level, WildGameEvents.BLOCK_DESTROY, pos.immutable(), cause, level.getBlockState(pos));
        }
    }
}
