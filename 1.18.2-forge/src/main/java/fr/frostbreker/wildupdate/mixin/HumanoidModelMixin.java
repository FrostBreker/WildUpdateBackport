package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.item.GoatHornItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holds a goat horn to the mouth while it is blown. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow
    @Final
    public ModelPart head;
    @Shadow
    @Final
    public ModelPart rightArm;
    @Shadow
    @Final
    public ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void wildupdate$toot(T entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (!entity.isUsingItem() || !(entity.getUseItem().getItem() instanceof GoatHornItem)) {
            return;
        }
        boolean right = (entity.getUsedItemHand() == InteractionHand.MAIN_HAND) == (entity.getMainArm() == HumanoidArm.RIGHT);
        ModelPart arm = right ? this.rightArm : this.leftArm;
        arm.xRot = Mth.clamp(this.head.xRot, -1.2F, 1.2F) - 1.4835298F;
        arm.yRot = this.head.yRot + (right ? -1.0F : 1.0F) * (float) (Math.PI / 6.0D);
    }
}
