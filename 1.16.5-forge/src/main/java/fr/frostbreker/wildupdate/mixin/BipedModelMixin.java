package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.item.GoatHornItem;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.HandSide;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holds a goat horn to the mouth while it is blown. */
@Mixin(BipedModel.class)
public abstract class BipedModelMixin<T extends LivingEntity> {
    @Shadow
    public ModelRenderer head;
    @Shadow
    public ModelRenderer rightArm;
    @Shadow
    public ModelRenderer leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void wildupdate$toot(T entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (!entity.isUsingItem() || !(entity.getUseItem().getItem() instanceof GoatHornItem)) {
            return;
        }
        boolean right = (entity.getUsedItemHand() == Hand.MAIN_HAND) == (entity.getMainArm() == HandSide.RIGHT);
        ModelRenderer arm = right ? this.rightArm : this.leftArm;
        arm.xRot = MathHelper.clamp(this.head.xRot, -1.2F, 1.2F) - 1.4835298F;
        arm.yRot = this.head.yRot + (right ? -1.0F : 1.0F) * (float) (Math.PI / 6.0D);
    }
}
