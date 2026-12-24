package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.entity.GoatHorns;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.passive.AnimalEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/** Hides the lost horns of the goats of Caves and Cliffs Backport. The method has another name in the released jars. */
@Pseudo
@Mixin(targets = "fr.frostbreker.cavesandcliffs.client.GoatModel", remap = false)
public abstract class GoatModelMixin {
    @Unique
    private ModelRenderer[] wildupdate$horns;

    @Inject(method = {"setupAnim(Lfr/frostbreker/cavesandcliffs/entity/GoatEntity;FFFFF)V", "func_225597_a_(Lfr/frostbreker/cavesandcliffs/entity/GoatEntity;FFFFF)V"},
            at = @At("TAIL"), remap = false, require = 0)
    private void wildupdate$hideLostHorns(@Coerce AnimalEntity goat, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (this.wildupdate$horns == null) {
            this.wildupdate$horns = wildupdate$findHorns();
        }
        if (this.wildupdate$horns.length == 2) {
            this.wildupdate$horns[0].visible = GoatHorns.hasLeft(goat);
            this.wildupdate$horns[1].visible = GoatHorns.hasRight(goat);
        }
    }

    /** The goats of the first versions of Caves and Cliffs Backport have their horns in the head: they keep them. */
    @Unique
    private ModelRenderer[] wildupdate$findHorns() {
        try {
            Field left = this.getClass().getDeclaredField("leftHorn");
            Field right = this.getClass().getDeclaredField("rightHorn");
            left.setAccessible(true);
            right.setAccessible(true);
            return new ModelRenderer[]{(ModelRenderer) left.get(this), (ModelRenderer) right.get(this)};
        } catch (ReflectiveOperationException e) {
            return new ModelRenderer[0];
        }
    }
}
