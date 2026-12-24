package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.block.DispenserBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DispenserBlock.class)
public abstract class DispenserBlockMixin {
    /** The only sound of this method is the click of an empty dispenser. */
    @Inject(method = "dispenseFrom", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/server/ServerWorld;levelEvent(ILnet/minecraft/util/math/BlockPos;I)V"))
    private void wildupdate$dispenseFail(ServerWorld level, BlockPos pos, CallbackInfo ci) {
        Vibrations.post(level, WildGameEvents.DISPENSE_FAIL, pos, null, null);
    }
}
