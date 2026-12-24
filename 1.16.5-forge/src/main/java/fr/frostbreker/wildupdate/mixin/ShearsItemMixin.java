package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShearsItem;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShearsItem.class)
public abstract class ShearsItemMixin {
    @Inject(method = "interactLivingEntity", at = @At("RETURN"))
    private void wildupdate$shear(ItemStack stack, PlayerEntity player, LivingEntity entity, Hand hand, CallbackInfoReturnable<ActionResultType> cir) {
        if (cir.getReturnValue().consumesAction() && entity.level instanceof ServerWorld) {
            Vibrations.post((ServerWorld) entity.level, WildGameEvents.SHEAR, entity.blockPosition(), player, null);
        }
    }
}
