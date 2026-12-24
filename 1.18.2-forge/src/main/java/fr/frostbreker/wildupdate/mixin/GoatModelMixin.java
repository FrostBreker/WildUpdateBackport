package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.entity.GoatHorns;
import net.minecraft.client.model.GoatModel;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GoatModel.class)
public abstract class GoatModelMixin<T extends Goat> extends QuadrupedModel<T> {
    private GoatModelMixin(ModelPart root) {
        super(root, true, 19.0F, 1.0F, 2.5F, 2.0F, 24);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/goat/Goat;FFFFF)V", at = @At("TAIL"))
    private void wildupdate$hideLostHorns(T goat, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, CallbackInfo ci) {
        this.head.getChild("left_horn").visible = GoatHorns.hasLeft(goat);
        this.head.getChild("right_horn").visible = GoatHorns.hasRight(goat);
    }
}
