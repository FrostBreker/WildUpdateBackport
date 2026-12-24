package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.sculk.WorldVibrations;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Remembers who is behind the blocks that change and the entities that appear while an item or a block is used. */
@Mixin(PlayerInteractionManager.class)
public abstract class PlayerInteractionManagerMixin {
    @Inject(method = {"useItem", "useItemOn"}, at = @At("HEAD"))
    private void wildupdate$begin(CallbackInfoReturnable<ActionResultType> cir) {
        WorldVibrations.setActor(((PlayerInteractionManager) (Object) this).player);
    }

    @Inject(method = {"useItem", "useItemOn"}, at = @At("RETURN"))
    private void wildupdate$end(CallbackInfoReturnable<ActionResultType> cir) {
        WorldVibrations.setActor(null);
    }
}
