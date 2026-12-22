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

public class RenderWarden extends RenderLiving<EntityWarden> {
    private static final ResourceLocation TEX = WildUpdateMod.id("textures/entity/warden/warden.png");
    private static final ResourceLocation BIO = WildUpdateMod.id("textures/entity/warden/warden_bioluminescent_layer.png");

    public RenderWarden(RenderManager manager) {
        super(manager, new ModelWarden(), 0.9F);
        this.addLayer(new LayerRenderer<EntityWarden>() {
            @Override
            public void doRenderLayer(EntityWarden entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
                bindTexture(BIO);
                GlStateManager.enableBlend();
                GlStateManager.disableAlpha();
                GlStateManager.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
                getMainModel().render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
                GlStateManager.disableBlend();
                GlStateManager.enableAlpha();
            }

            @Override
            public boolean shouldCombineTextures() {
                return false;
            }
        });
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityWarden entity) {
        return TEX;
    }
}
