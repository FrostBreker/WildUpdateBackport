package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.ModelWarden;
import fr.frostbreker.wildupdate.entity.EntityWarden;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

public class RenderWarden extends RenderLiving<EntityWarden> {
    private static final ResourceLocation TEXTURE = WildUpdateMod.id("textures/entity/warden/warden.png");

    public RenderWarden(RenderManager manager) {
        super(manager, new ModelWarden(), 0.9F);
        this.addLayer(new GlowingLayer("bioluminescent_layer", (warden, partialTicks, age) -> 1.0F));
        this.addLayer(new GlowingLayer("pulsating_spots_1", (warden, partialTicks, age) -> MathHelper.cos(age * 0.045F) * 0.25F));
        this.addLayer(new GlowingLayer("pulsating_spots_2", (warden, partialTicks, age) -> MathHelper.cos(age * 0.045F + (float) Math.PI) * 0.25F));
        // The tendrils light up when they feel a vibration.
        this.addLayer(new GlowingLayer(null, (warden, partialTicks, age) -> warden.getTendrilAnimation(partialTicks)));
        this.addLayer(new GlowingLayer("heart", (warden, partialTicks, age) -> warden.getHeartAnimation(partialTicks)));
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityWarden entity) {
        return TEXTURE;
    }

    private interface Opacity {
        float get(EntityWarden warden, float partialTicks, float age);
    }

    /** A part of the texture that shines in the dark. */
    private final class GlowingLayer implements LayerRenderer<EntityWarden> {
        private final ResourceLocation texture;
        private final Opacity opacity;

        private GlowingLayer(String name, Opacity opacity) {
            this.texture = name == null ? TEXTURE : WildUpdateMod.id("textures/entity/warden/warden_" + name + ".png");
            this.opacity = opacity;
        }

        @Override
        public void doRenderLayer(EntityWarden warden, float limbSwing, float limbSwingAmount, float partialTicks, float age, float netHeadYaw, float headPitch, float scale) {
            float alpha = this.opacity.get(warden, partialTicks, age);
            if (alpha <= 0.01F || warden.isInvisible()) {
                return;
            }
            RenderWarden.this.bindTexture(this.texture);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            GlStateManager.alphaFunc(516, 0.003F);
            GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
            GlStateManager.disableLighting();
            float lightX = OpenGlHelper.lastBrightnessX;
            float lightY = OpenGlHelper.lastBrightnessY;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
            if (this.texture == TEXTURE) {
                ((ModelWarden) RenderWarden.this.getMainModel()).renderTendrils(scale);
            } else {
                RenderWarden.this.getMainModel().render(warden, limbSwing, limbSwingAmount, age, netHeadYaw, headPitch, scale);
            }
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            GlStateManager.enableLighting();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.alphaFunc(516, 0.1F);
            GlStateManager.disableBlend();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
