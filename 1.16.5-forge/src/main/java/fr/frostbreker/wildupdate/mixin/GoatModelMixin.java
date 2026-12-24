package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.entity.GoatHorns;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.passive.AnimalEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the lost horns of the goats of Caves and Cliffs Backport. The method has another name in the released jars. */
@Pseudo
@Mixin(targets = "fr.frostbreker.cavesandcliffs.client.GoatModel", remap = false)
public abstract class GoatModelMixin {
    @Shadow(remap = false)
    @Final
    private ModelRenderer leftHorn;
    @Shadow(remap = false)
    @Final
    private ModelRenderer rightHorn;

    @Inject(method = {"setupAnim(Lfr/frostbreker/cavesandcliffs/entity/GoatEntity;FFFFF)V", "func_225597_a_(Lfr/frostbreker/cavesandcliffs/entity/GoatEntity;FFFFF)V"},
            at = @At("TAIL"), remap = false)
    private void wildupdate$hideLostHorns(@Coerce AnimalEntity goat, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, CallbackInfo ci) {
        this.leftHorn.visible = GoatHorns.hasLeft(goat);
        this.rightHorn.visible = GoatHorns.hasRight(goat);
    }
}
