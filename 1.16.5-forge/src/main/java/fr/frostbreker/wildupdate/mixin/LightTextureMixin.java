package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.client.DarknessClientHandler;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the vanilla 1.19 Darkness effect pulsation and darkening to the 16x16 lightmap in 1.16.5.
 */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    @Shadow
    @Final
    private NativeImage lightPixels;

    @Inject(
            method = "updateLightTexture",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V")
    )
    private void wildupdate$applyDarknessLightmap(float partialTicks, CallbackInfo ci) {
        if (!DarknessClientHandler.isDarknessActive()) {
            return;
        }
        float pulse = DarknessClientHandler.getDarknessPulse(partialTicks);
        float gammaDrop = DarknessClientHandler.getDarknessGamma(partialTicks) * 0.25F;
        float darken = Math.max(pulse, gammaDrop);
        if (darken <= 0.0F) {
            return;
        }

        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                int abgr = this.lightPixels.getPixelRGBA(j, i);
                float r = (abgr & 0xFF) / 255.0F;
                float g = ((abgr >> 8) & 0xFF) / 255.0F;
                float b = ((abgr >> 16) & 0xFF) / 255.0F;

                r = MathHelper.clamp(r - darken, 0.0F, 1.0F);
                g = MathHelper.clamp(g - darken, 0.0F, 1.0F);
                b = MathHelper.clamp(b - darken, 0.0F, 1.0F);

                int ri = (int) (r * 255.0F);
                int gi = (int) (g * 255.0F);
                int bi = (int) (b * 255.0F);
                this.lightPixels.setPixelRGBA(j, i, 0xFF000000 | (bi << 16) | (gi << 8) | ri);
            }
        }
    }
}
